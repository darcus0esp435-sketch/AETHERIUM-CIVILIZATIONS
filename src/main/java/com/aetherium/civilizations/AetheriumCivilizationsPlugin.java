package com.aetherium.civilizations;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumCivilizationsPlugin extends JavaPlugin {
    private CivilizationService civilizations;

    @Override public void onEnable() {
        saveDefaultConfig();
        civilizations = new CivilizationService(this);
        civilizations.load();
        long interval = Math.max(60L, getConfig().getLong("simulation.interval-seconds", 300L));
        getServer().getScheduler().runTaskTimer(this, civilizations::simulateElapsedTime, 20L, interval * 20L);
        getCommand("aeciv").setExecutor(this::onCivilizationCommand);
        getLogger().info("AETHERIUM-CIVILIZATIONS 0.1.0 habilitado. Simulación por ciclos, no por NPC/tick.");
    }

    @Override public void onDisable() { if (civilizations != null) civilizations.save(); }
    public CivilizationService civilizations() { return civilizations; }

    private boolean onCivilizationCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aetherium.civilizations.admin")) { sender.sendMessage("§cNo tienes permiso."); return true; }
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            sender.sendMessage("§6Civilizaciones registradas:");
            for (var c : civilizations.all()) sender.sendMessage("§e" + c.id() + " §7" + c.name() + " §8Población: " + c.population() + " · " + c.government());
            return true;
        }
        if (args.length == 5 && args[0].equalsIgnoreCase("create")) {
            try {
                long population = Long.parseLong(args[4]);
                var c = civilizations.found(args[1], args[2], args[3], population);
                sender.sendMessage("§aCivilización fundada: §e" + c.name() + " §7(" + c.id() + ")");
            } catch (RuntimeException ex) { sender.sendMessage("§cNo se pudo fundar: " + ex.getMessage()); }
            return true;
        }
        if (args.length == 5 && args[0].equalsIgnoreCase("intervene")) {
            try {
                var c = civilizations.constellationIntervention(args[1], Long.parseLong(args[2]),
                        Long.parseLong(args[3]), Long.parseLong(args[4]));
                sender.sendMessage("§dIntervención aplicada §7a §e" + c.name() + "§7. Población: " + c.population());
            } catch (RuntimeException ex) { sender.sendMessage("§cNo se pudo aplicar la intervención: " + ex.getMessage()); }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("status")) {
            var found = civilizations.find(args[1]);
            if (found.isEmpty()) sender.sendMessage("§cCivilización no encontrada.");
            else {
                var c = found.get();
                sender.sendMessage("§6" + c.name() + " §7Gobierno: " + c.government() + " §7Población: " + c.population());
                sender.sendMessage("§7Tesoro: " + c.treasury() + " · Alimentos: " + c.food() + " · Estabilidad: " + String.format(java.util.Locale.ROOT, "%.1f", c.stability()));
            }
            return true;
        }
        sender.sendMessage("§eUso: /aeciv list | create <id> <nombre> <constelación> <población> | intervene <id> <población> <alimentos> <tesoro> | status <id>");
        return true;
    }
}
