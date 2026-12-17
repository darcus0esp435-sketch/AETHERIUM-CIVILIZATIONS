package com.aetherium.civilizations;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumCivilizationsPlugin extends JavaPlugin {
    private CivilizationService civilizations;
    private DiplomacyService diplomacy;
    private CivilizationMarketService markets;
    private CivilizationEconomyBridge economyBridge;

    @Override public void onEnable() {
        saveDefaultConfig();
        civilizations = new CivilizationService(this); civilizations.load();
        diplomacy = new DiplomacyService(this); diplomacy.load();
        markets = new CivilizationMarketService(this, civilizations); markets.load();
        economyBridge = new CivilizationEconomyBridge(this, civilizations);
        markets.setEconomyBridge(economyBridge);
        getServer().getScheduler().runTaskAsynchronously(this, markets::syncAll);
        long interval = Math.max(60L, getConfig().getLong("simulation.interval-seconds", 300L));
        getServer().getScheduler().runTaskTimer(this, civilizations::simulateElapsedTime, 20L, interval * 20L);
        getCommand("aeciv").setExecutor(this::onCivilizationCommand);
        getLogger().info("AETHERIUM-CIVILIZATIONS 0.3.3 habilitado. Mercados conectables a Economy.");
    }

    @Override public void onDisable() { if (civilizations != null) civilizations.save(); if (diplomacy != null) diplomacy.save(); if (markets != null) markets.save(); }
    public CivilizationService civilizations() { return civilizations; }
    public DiplomacyService diplomacy() { return diplomacy; }
    public CivilizationMarketService markets() { return markets; }

    private boolean onCivilizationCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aetherium.civilizations.admin")) { sender.sendMessage("§cNo tienes permiso."); return true; }
        if (args.length >= 2 && args[0].equalsIgnoreCase("market")) {
            try {
                if (args[1].equalsIgnoreCase("create") && (args.length == 7 || args.length == 9)) {
                    long basePrice = args.length == 9 ? Long.parseLong(args[7]) : 10L;
                    long targetStock = args.length == 9 ? Long.parseLong(args[8]) : 64L;
                    var shop = markets.register(args[2], args[3], args[4], args[5], args[6], basePrice, targetStock);
                    sender.sendMessage("§aMercado creado: §e" + shop.shopId() + " §7· civilización " + shop.civilizationId());
                    return true;
                }
                if (args.length == 5 && args[1].equalsIgnoreCase("stock")) {
                    long quantity = Long.parseLong(args[4]);
                    var shop = markets.setStock(args[2], args[3].toUpperCase(java.util.Locale.ROOT), quantity);
                    sender.sendMessage("§aStock de §e" + args[3] + " §aactualizado en §e" + shop.shopId());
                    return true;
                }
                if (args.length == 3 && args[1].equalsIgnoreCase("list")) {
                    var shops = markets.forCivilization(args[2]);
                    sender.sendMessage("§6Mercados de §e" + args[2] + "§6:");
                    for (var shop : shops) sender.sendMessage("§e" + shop.shopId() + " §7· " + shop.displayName() + " §8(" + shop.stock().size() + " artículos)");
                    return true;
                }
                if (args.length == 3 && args[1].equalsIgnoreCase("info")) {
                    var found = markets.find(args[2]);
                    if (found.isEmpty()) sender.sendMessage("§cMercado no encontrado.");
                    else {
                        var shop = found.get();
                        sender.sendMessage("§6" + shop.displayName() + " §7[" + shop.shopId() + "]");
                        sender.sendMessage("§7Civilización: §f" + shop.civilizationId() + " §7· Mundo: §f" + shop.worldId());
                        sender.sendMessage("§7NPC: §f" + shop.merchantNpcId() + " §7· Precio base: §f" + shop.basePriceAc() + " AC");
                        sender.sendMessage("§7Stock objetivo: §f" + shop.targetStock() + " §7· Artículos iniciales: §f" + shop.stock().size());
                    }
                    return true;
                }
            } catch (RuntimeException ex) { sender.sendMessage("§cNo se pudo administrar el mercado: " + ex.getMessage()); return true; }
            sender.sendMessage("§eUso: /aeciv market create <shopId> <civId> <npcId> <worldId> <nombre> [precioBase] [stockObjetivo] | market stock <shopId> <MATERIAL> <cantidad> | market list <civId> | market info <shopId>");
            return true;
        }
        if (args.length >= 4 && args[0].equalsIgnoreCase("treaty")) {
            try {
                DiplomacyService.TreatyType type = DiplomacyService.TreatyType.valueOf(args[1].toUpperCase(java.util.Locale.ROOT));
                long hours = args.length >= 5 ? Long.parseLong(args[4]) : 0L;
                if (hours < 0 || hours > 87600) throw new IllegalArgumentException("Duración fuera de rango (0-87600 horas).");
                if (civilizations.find(args[2]).isEmpty() || civilizations.find(args[3]).isEmpty())
                    throw new IllegalArgumentException("Ambas civilizaciones deben estar registradas.");
                String id = "treaty-" + java.util.UUID.randomUUID();
                var treaty = diplomacy.sign(id, args[2], args[3], type, System.currentTimeMillis(), Math.multiplyExact(hours, 3_600_000L));
                sender.sendMessage("§aTratado firmado: §e" + treaty.type() + " §7entre " + treaty.firstCivilization() + " y " + treaty.secondCivilization());
            } catch (RuntimeException ex) { sender.sendMessage("§cNo se pudo firmar el tratado: " + ex.getMessage()); }
            return true;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("relation")) {
            try { sender.sendMessage("§6Relación §e" + args[1] + " ↔ " + args[2] + "§7: " + diplomacy.relation(args[1], args[2])); }
            catch (RuntimeException ex) { sender.sendMessage("§c" + ex.getMessage()); }
            return true;
        }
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
                var c = civilizations.constellationIntervention(args[1], Long.parseLong(args[2]), Long.parseLong(args[3]), Long.parseLong(args[4]));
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
        sender.sendMessage("§eUso: /aeciv treaty <tipo> <civ1> <civ2> [horas] | relation <civ1> <civ2> | list | create <id> <nombre> <constelación> <población> | intervene <id> <población> <alimentos> <tesoro> | status <id> | market ...");
        return true;
    }
}
