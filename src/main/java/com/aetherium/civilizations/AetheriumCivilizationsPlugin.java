package com.aetherium.civilizations;

import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumCivilizationsPlugin extends JavaPlugin {
    private CivilizationService civilizations;

    @Override public void onEnable() {
        saveDefaultConfig();
        civilizations = new CivilizationService(this);
        civilizations.load();
        long interval = Math.max(60L, getConfig().getLong("simulation.interval-seconds", 300L));
        getServer().getScheduler().runTaskTimer(this, civilizations::simulateElapsedTime, 20L, interval * 20L);
        getLogger().info("AETHERIUM-CIVILIZATIONS 0.1.0 habilitado. Simulación por ciclos, no por NPC/tick.");
    }

    @Override public void onDisable() { if (civilizations != null) civilizations.save(); }
    public CivilizationService civilizations() { return civilizations; }
}
