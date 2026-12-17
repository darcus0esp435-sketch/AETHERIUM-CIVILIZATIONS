package com.aetherium.civilizations;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Persistent diplomacy shared by autonomous rulers and player-led governments. */
public final class DiplomacyService {
    public enum Relation { ALLIED, FRIENDLY, NEUTRAL, TENSE, HOSTILE, AT_WAR, VASSAL }
    public enum TreatyType { TRADE, NON_AGGRESSION, MILITARY_ALLIANCE, OPEN_BORDERS, VASSALAGE, PEACE }
    public record Treaty(String id, String firstCivilization, String secondCivilization,
                         TreatyType type, long signedAt, long expiresAt, boolean active) {}
    public record Pair(String first, String second) {
        public Pair {
            if (first == null || second == null || first.isBlank() || second.isBlank() || first.equals(second))
                throw new IllegalArgumentException("Se requieren dos civilizaciones distintas.");
            if (first.compareTo(second) > 0) { String swap = first; first = second; second = swap; }
        }
    }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<Pair, Relation> relations = new HashMap<>();
    private final Map<String, Treaty> treaties = new HashMap<>();

    public DiplomacyService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
        this.file = new File(plugin.getDataFolder(), "diplomacy.yml");
    }

    public synchronized void load() {
        relations.clear(); treaties.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection relationRoot = y.getConfigurationSection("relations");
        if (relationRoot != null) for (String id : relationRoot.getKeys(false)) {
            ConfigurationSection s = relationRoot.getConfigurationSection(id);
            if (s == null) continue;
            try { relations.put(new Pair(s.getString("first"), s.getString("second")),
                    Relation.valueOf(s.getString("state", "NEUTRAL"))); }
            catch (RuntimeException ex) { plugin.getLogger().warning("Relación diplomática inválida: " + id); }
        }
        ConfigurationSection treatyRoot = y.getConfigurationSection("treaties");
        if (treatyRoot != null) for (String id : treatyRoot.getKeys(false)) {
            ConfigurationSection s = treatyRoot.getConfigurationSection(id);
            if (s == null) continue;
            try { treaties.put(id, new Treaty(id, s.getString("first"), s.getString("second"),
                    TreatyType.valueOf(s.getString("type")), s.getLong("signed-at"),
                    s.getLong("expires-at"), s.getBoolean("active", true))); }
            catch (RuntimeException ex) { plugin.getLogger().warning("Tratado inválido: " + id); }
        }
        expire(System.currentTimeMillis());
    }

    public synchronized Relation relation(String first, String second) {
        return relations.getOrDefault(new Pair(first, second), Relation.NEUTRAL);
    }

    public synchronized void setRelation(String first, String second, Relation relation) {
        relations.put(new Pair(first, second), Objects.requireNonNull(relation));
        save();
    }

    public synchronized Treaty sign(String id, String first, String second, TreatyType type,
                                    long now, long durationMillis) {
        if (id == null || id.isBlank() || type == null || durationMillis < 0)
            throw new IllegalArgumentException("Tratado inválido.");
        Pair pair = new Pair(first, second);
        long expiry = durationMillis == 0 ? 0 : Math.addExact(now, durationMillis);
        Treaty treaty = new Treaty(id, pair.first(), pair.second(), type, now, expiry, true);
        treaties.put(id, treaty);
        if (type == TreatyType.MILITARY_ALLIANCE) relations.put(pair, Relation.ALLIED);
        else if (type == TreatyType.PEACE) relations.put(pair, Relation.NEUTRAL);
        else if (type == TreatyType.VASSALAGE) relations.put(pair, Relation.VASSAL);
        save();
        return treaty;
    }

    public synchronized List<Treaty> activeTreaties(String civilizationId, long now) {
        expire(now);
        return treaties.values().stream().filter(t -> t.active()
                && (t.firstCivilization().equals(civilizationId) || t.secondCivilization().equals(civilizationId)))
                .sorted(Comparator.comparingLong(Treaty::signedAt)).toList();
    }

    public synchronized void expire(long now) {
        boolean changed = false;
        for (var entry : new ArrayList<>(treaties.entrySet())) {
            Treaty t = entry.getValue();
            if (t.active() && t.expiresAt() > 0 && now >= t.expiresAt()) {
                treaties.put(entry.getKey(), new Treaty(t.id(), t.firstCivilization(), t.secondCivilization(),
                        t.type(), t.signedAt(), t.expiresAt(), false));
                changed = true;
            }
        }
        if (changed) save();
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        int index = 0;
        for (var entry : relations.entrySet()) {
            String p = "relations.r" + index++;
            y.set(p + ".first", entry.getKey().first()); y.set(p + ".second", entry.getKey().second());
            y.set(p + ".state", entry.getValue().name());
        }
        for (Treaty t : treaties.values()) {
            String p = "treaties." + t.id();
            y.set(p + ".first", t.firstCivilization()); y.set(p + ".second", t.secondCivilization());
            y.set(p + ".type", t.type().name()); y.set(p + ".signed-at", t.signedAt());
            y.set(p + ".expires-at", t.expiresAt()); y.set(p + ".active", t.active());
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("No se pudo crear el directorio del plugin.");
            y.save(file);
        } catch (IOException ex) { plugin.getLogger().severe("No se pudo guardar diplomacia: " + ex.getMessage()); }
    }
}
