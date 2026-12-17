package com.aetherium.civilizations;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Persistent directory of civilization-owned NPC merchants. */
public final class CivilizationMarketService {
    public record MerchantShop(String shopId, String civilizationId, String merchantNpcId,
                               String worldId, String displayName, Map<String, Long> stock) {
        public MerchantShop { stock = Map.copyOf(stock); }
    }

    private final JavaPlugin plugin;
    private final CivilizationService civilizations;
    private final File file;
    private final Map<String, MerchantShop> shops = new HashMap<>();

    public CivilizationMarketService(JavaPlugin plugin, CivilizationService civilizations) {
        this.plugin = Objects.requireNonNull(plugin);
        this.civilizations = Objects.requireNonNull(civilizations);
        this.file = new File(plugin.getDataFolder(), "civilization-markets.yml");
    }

    public synchronized void load() {
        shops.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("shops");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            try {
                String civilizationId = section.getString("civilization", "");
                if (civilizations.find(civilizationId).isEmpty()) {
                    plugin.getLogger().warning("Tienda ignorada: civilización no registrada: " + id);
                    continue;
                }
                Map<String, Long> stock = new HashMap<>();
                ConfigurationSection items = section.getConfigurationSection("stock");
                if (items != null) for (String material : items.getKeys(false)) {
                    long quantity = items.getLong(material, -1);
                    if (quantity >= 0) stock.put(material, quantity);
                }
                shops.put(id, new MerchantShop(id, civilizationId, section.getString("npc", ""),
                        section.getString("world", ""), section.getString("name", id), stock));
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Tienda de civilización inválida: " + id);
            }
        }
    }

    public synchronized MerchantShop register(String shopId, String civilizationId,
                                                String merchantNpcId, String worldId,
                                                String displayName) {
        validateId(shopId); validateId(civilizationId); validateId(merchantNpcId); validateId(worldId);
        if (civilizations.find(civilizationId).isEmpty())
            throw new IllegalArgumentException("La civilización no está registrada: " + civilizationId);
        if (displayName == null || displayName.isBlank())
            throw new IllegalArgumentException("Nombre visible requerido.");
        if (shops.containsKey(shopId)) throw new IllegalStateException("La tienda ya existe.");
        MerchantShop shop = new MerchantShop(shopId, civilizationId, merchantNpcId,
                worldId, displayName, Map.of());
        shops.put(shopId, shop);
        save();
        return shop;
    }

    public synchronized MerchantShop setStock(String shopId, String material, long quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Stock negativo.");
        if (material == null || !material.matches("[A-Z0-9_]{1,64}"))
            throw new IllegalArgumentException("Material inválido.");
        MerchantShop old = require(shopId);
        Map<String, Long> stock = new HashMap<>(old.stock());
        stock.put(material, quantity);
        MerchantShop updated = new MerchantShop(old.shopId(), old.civilizationId(),
                old.merchantNpcId(), old.worldId(), old.displayName(), stock);
        shops.put(shopId, updated);
        save();
        return updated;
    }

    public synchronized Optional<MerchantShop> find(String shopId) { return Optional.ofNullable(shops.get(shopId)); }
    public synchronized List<MerchantShop> forCivilization(String civilizationId) {
        return shops.values().stream().filter(s -> s.civilizationId().equals(civilizationId))
                .sorted(Comparator.comparing(MerchantShop::shopId)).toList();
    }
    private MerchantShop require(String id) {
        MerchantShop shop = shops.get(id);
        if (shop == null) throw new IllegalArgumentException("Tienda desconocida: " + id);
        return shop;
    }
    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (MerchantShop shop : shops.values()) {
            String path = "shops." + shop.shopId();
            yaml.set(path + ".civilization", shop.civilizationId());
            yaml.set(path + ".npc", shop.merchantNpcId());
            yaml.set(path + ".world", shop.worldId());
            yaml.set(path + ".name", shop.displayName());
            for (var item : shop.stock().entrySet()) yaml.set(path + ".stock." + item.getKey(), item.getValue());
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("No se pudo crear el directorio del plugin.");
            yaml.save(file);
        } catch (IOException ex) { plugin.getLogger().severe("No se pudo guardar el mercado de civilizaciones: " + ex.getMessage()); }
    }
    private static void validateId(String id) {
        if (id == null || !id.matches("[a-z0-9_.:-]{2,96}"))
            throw new IllegalArgumentException("Identificador inválido.");
    }
}
