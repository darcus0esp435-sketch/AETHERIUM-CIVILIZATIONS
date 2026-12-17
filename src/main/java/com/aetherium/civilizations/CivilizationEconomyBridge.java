package com.aetherium.civilizations;

import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Optional bridge to AETHERIUM Economy through its Bukkit ServicesManager API. */
public final class CivilizationEconomyBridge {
    private final JavaPlugin plugin;
    private volatile Object provider;
    private volatile Class<?> apiType;

    public CivilizationEconomyBridge(JavaPlugin plugin) { this.plugin = plugin; }

    public boolean connect() {
        try {
            Class<?> api = Class.forName("com.aetherium.economy.shop.NpcMarketApi", true,
                    plugin.getClass().getClassLoader());
            RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(api);
            if (registration == null) {
                plugin.getLogger().warning("AETHERIUM Economy no registró NpcMarketApi; mercados NPC quedan en modo catálogo.");
                return false;
            }
            apiType = api;
            provider = registration.getProvider();
            plugin.getLogger().info("Conectado a AETHERIUM Economy mediante NpcMarketApi.");
            return true;
        } catch (ClassNotFoundException ex) {
            plugin.getLogger().warning("AETHERIUM Economy no está instalado; mercados NPC quedan en modo catálogo.");
            return false;
        }
    }

    public void sync(CivilizationMarketService.MerchantShop shop) {
        if (provider == null && !connect()) return;
        try {
            UUID treasury = UUID.nameUUIDFromBytes(("aetherium:civilization:" + shop.civilizationId())
                    .getBytes(StandardCharsets.UTF_8));
            Method register = apiType.getMethod("registerShop", String.class, UUID.class, long.class, long.class);
            Method setStock = apiType.getMethod("setStock", String.class, String.class, long.class);
            register.invoke(provider, shop.shopId(), treasury, shop.basePriceAc(), shop.targetStock());
            for (Map.Entry<String, Long> item : shop.stock().entrySet())
                setStock.invoke(provider, shop.shopId(), item.getKey(), item.getValue());
        } catch (ReflectiveOperationException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            plugin.getLogger().severe("No se pudo sincronizar tienda " + shop.shopId() + " con Economy: " + cause.getMessage());
        }
    }
}
