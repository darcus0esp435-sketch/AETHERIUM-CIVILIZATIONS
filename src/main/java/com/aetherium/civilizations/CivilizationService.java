package com.aetherium.civilizations;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class CivilizationService {
    public enum Government { TRIBAL, REPUBLIC, KINGDOM, EMPIRE, THEOCRACY, COUNCIL, VASSAL }
    public record Civilization(String id, String name, String constellationId, Government government,
                               long population, long treasury, long food, double stability,
                               long lastSimulationAt, long historyEvents) {}

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Civilization> civilizations = new HashMap<>();

    public CivilizationService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "civilizations.yml");
    }

    public synchronized void load() {
        civilizations.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("civilizations");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                civilizations.put(id, new Civilization(id, s.getString("name", id),
                        s.getString("constellation", ""), Government.valueOf(s.getString("government", "TRIBAL")),
                        Math.max(0, s.getLong("population")), Math.max(0, s.getLong("treasury")),
                        Math.max(0, s.getLong("food")), clamp(s.getDouble("stability", 50), 0, 100),
                        s.getLong("last-simulation-at", System.currentTimeMillis()), s.getLong("history-events")));
            } catch (RuntimeException ex) { plugin.getLogger().warning("Civilización inválida ignorada: " + id); }
        }
        simulateElapsedTime();
    }

    public synchronized Civilization found(String id, String name, String constellationId, long initialPopulation) {
        if (id == null || !id.matches("[a-z0-9_.:-]{2,96}") || name == null || name.isBlank())
            throw new IllegalArgumentException("Identificador y nombre válidos son obligatorios.");
        if (civilizations.containsKey(id)) throw new IllegalStateException("La civilización ya existe.");
        long now = System.currentTimeMillis();
        Civilization c = new Civilization(id, name, constellationId == null ? "" : constellationId,
                Government.TRIBAL, Math.max(1, initialPopulation), 0, 100, 50, now, 1);
        civilizations.put(id, c);
        save();
        return c;
    }

    /** Ciclo agregado y limitado: el coste no crece linealmente con cada NPC. */
    public synchronized void simulateElapsedTime() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Civilization c : new ArrayList<>(civilizations.values())) {
            long elapsedHours = Math.max(0, (now - c.lastSimulationAt()) / 3_600_000L);
            if (elapsedHours == 0) continue;
            long cappedHours = Math.min(elapsedHours, 24L * 30L);
            double growthRate = plugin.getConfig().getDouble("simulation.natural-growth-per-hour", 0.00008);
            long births = Math.max(0, Math.round(c.population() * growthRate * cappedHours));
            long consumption = Math.min(c.food(), Math.round(c.population() * 0.02 * cappedHours));
            long food = c.food() - consumption;
            long treasury = c.treasury() + Math.max(0, Math.round(c.population() * 0.01 * cappedHours));
            double stability = c.stability();
            if (food == 0 && c.population() > 0) stability = Math.max(0, stability - 0.15 * cappedHours);
            else stability = Math.min(100, stability + 0.02 * cappedHours);
            civilizations.put(c.id(), new Civilization(c.id(), c.name(), c.constellationId(), c.government(),
                    c.population() + births, treasury, food, stability, now, c.historyEvents() + (births > 0 ? 1 : 0)));
            changed = true;
        }
        if (changed) save();
    }

    /** Intervención directa: la constelación aporta población/recursos, pero no anula la autonomía local. */
    public synchronized Civilization constellationIntervention(String id, long population, long food, long treasury) {
        Civilization c = require(id);
        if (population < 0 || food < 0 || treasury < 0) throw new IllegalArgumentException("Las aportaciones no pueden ser negativas.");
        Civilization updated = new Civilization(c.id(), c.name(), c.constellationId(), c.government(),
                c.population() + population, c.treasury() + treasury, c.food() + food,
                Math.min(100, c.stability() + 2), System.currentTimeMillis(), c.historyEvents() + 1);
        civilizations.put(id, updated);
        save();
        return updated;
    }

    public synchronized Optional<Civilization> find(String id) { return Optional.ofNullable(civilizations.get(id)); }
    public synchronized Collection<Civilization> all() { return List.copyOf(civilizations.values()); }

    private Civilization require(String id) {
        Civilization c = civilizations.get(id);
        if (c == null) throw new IllegalArgumentException("Civilización desconocida: " + id);
        return c;
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Civilization c : civilizations.values()) {
            String p = "civilizations." + c.id();
            y.set(p + ".name", c.name()); y.set(p + ".constellation", c.constellationId());
            y.set(p + ".government", c.government().name()); y.set(p + ".population", c.population());
            y.set(p + ".treasury", c.treasury()); y.set(p + ".food", c.food());
            y.set(p + ".stability", c.stability()); y.set(p + ".last-simulation-at", c.lastSimulationAt());
            y.set(p + ".history-events", c.historyEvents());
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) { plugin.getLogger().severe("No se pudo guardar civilizations.yml: " + ex.getMessage()); }
    }

    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
