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
    private final CivilizationService civilizations;
    private volatile Object provider;
    private volatile Class<?> apiType;

    public CivilizationEconomyBridge(JavaPlugin plugin, CivilizationService civilizations) {
        this.plugin = plugin;
        this.civilizations = civilizations;
    }

    public boolean connect() {
        try {
            var economyPlugin = Bukkit.getPluginManager().getPlugin("AetheriumEconomy");
            if (economyPlugin == null || !economyPlugin.isEnabled()) {
                plugin.getLogger().warning("AETHERIUM Economy no está habilitado; mercados NPC quedan en modo catálogo.");
                return false;
            }
            Class<?> api = Class.forName("com.aetherium.economy.shop.NpcMarketApi", true,
                    economyPlugin.getClass().getClassLoader());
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

    /** Refresh metadata only. Never overwrites live stock during server startup. */
    public void syncMetadata(CivilizationMarketService.MerchantShop shop) {
        if (!ready()) return;
        try {
            registerMethod().invoke(provider, shop.shopId(), treasury(shop), constellation(shop),
                    shop.basePriceAc(), shop.targetStock());
        } catch (ReflectiveOperationException ex) { logFailure(shop, ex); }
    }

    /** Called only when a shop is newly created; initializes its first stock snapshot. */
    public void registerNewShop(CivilizationMarketService.MerchantShop shop) {
        if (!ready()) return;
        try {
            registerMethod().invoke(provider, shop.shopId(), treasury(shop), constellation(shop),
                    shop.basePriceAc(), shop.targetStock());
            Method setStock = apiType.getMethod("setStock", String.class, String.class, long.class);
            for (Map.Entry<String, Long> item : shop.stock().entrySet())
                setStock.invoke(provider, shop.shopId(), item.getKey(), item.getValue());
        } catch (ReflectiveOperationException ex) { logFailure(shop, ex); }
    }

    /** Pushes exactly one administrator-edited item; unrelated live stock is preserved. */
    public void syncItem(CivilizationMarketService.MerchantShop shop, String itemKey, long quantity) {
        if (!ready()) return;
        try {
            registerMethod().invoke(provider, shop.shopId(), treasury(shop), constellation(shop),
                    shop.basePriceAc(), shop.targetStock());
            apiType.getMethod("setStock", String.class, String.class, long.class)
                    .invoke(provider, shop.shopId(), itemKey, quantity);
        } catch (ReflectiveOperationException ex) { logFailure(shop, ex); }
    }

    private boolean ready() { return (provider != null || connect()) && provider != null; }
    private Method registerMethod() throws NoSuchMethodException {
        return apiType.getMethod("registerShop", String.class, UUID.class, String.class, long.class, long.class);
    }
    private String constellation(CivilizationMarketService.MerchantShop shop) {
        return civilizations.find(shop.civilizationId())
                .map(CivilizationService.Civilization::constellationId).orElse("");
    }
    private UUID treasury(CivilizationMarketService.MerchantShop shop) {
        return UUID.nameUUIDFromBytes(("aetherium:civilization:" + shop.civilizationId())
                .getBytes(StandardCharsets.UTF_8));
    }
    private void logFailure(CivilizationMarketService.MerchantShop shop, ReflectiveOperationException ex) {
        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
        plugin.getLogger().severe("No se pudo sincronizar tienda " + shop.shopId() + " con Economy: " + cause.getMessage());
    }
}
