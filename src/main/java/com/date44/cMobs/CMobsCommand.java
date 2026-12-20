package com.date44.cMobs;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Handles /cmobs commands.
 */
public final class CMobsCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = List.of("list", "zones");

    private final CMobs plugin;

    public CMobsCommand(CMobs plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args) {
        if (args.length == 0) {
            plugin.messages().send(sender, "usage");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> list(sender);
            case "zones" -> zones(sender);
            case "spawn" -> spawn(sender, args);
            case "kill" -> kill(sender, args);
            case "reload" -> reload(sender);
            default -> plugin.messages().send(sender, "usage");
        }
        return true;
    }

    private void list(CommandSender sender) {
        if (!hasUsePermission(sender)) {
            return;
        }
        if (plugin.mobs().isEmpty()) {
            plugin.messages().send(sender, "mob-list-empty");
            return;
        }

        plugin.messages().send(sender, "mob-list-header");
        for (MobDefinition definition : plugin.mobs().all()) {
            plugin.messages().send(
                    sender,
                    "mob-list-entry",
                    "%mob%", definition.displayName(),
                    "%id%", definition.id(),
                    "%health%", format(definition.health()),
                    "%damage%", format(definition.damage()),
                    "%speed%", format(definition.speed()),
                    "%range%", format(definition.followRange()),
                    "%experience%", String.valueOf(definition.experience()));
        }
    }

    private void zones(CommandSender sender) {
        if (!hasUsePermission(sender)) {
            return;
        }
        if (plugin.zones().isEmpty()) {
            plugin.messages().send(sender, "zone-list-empty");
            return;
        }

        plugin.messages().send(sender, "zone-list-header");
        for (SpawnZone zone : plugin.zones().all()) {
            int alive = plugin.spawner().countMobs(zone);
            plugin.messages().send(
                    sender,
                    "zone-list-entry",
                    "%zone%", zone.id(),
                    "%world%", zone.worldName(),
                    "%mobs%", String.valueOf(alive),
                    "%max%", String.valueOf(zone.maxMobs()),
                    "%interval%", String.valueOf(zone.spawnIntervalSeconds()),
                    "%enabled%", plugin.messages().text(
                            sender,
                            zone.enabled() ? "yes" : "no"));
        }
    }

    private void spawn(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(sender, "usage");
            return;
        }

        MobDefinition definition = plugin.mobs().get(args[1]);
        if (definition == null) {
            plugin.messages().send(sender, "unknown-mob", "%mob%", args[1]);
            return;
        }

        Location location;
        if (args.length >= 6) {
            World world = Bukkit.getWorld(args[2]);
            if (world == null) {
                plugin.messages().send(sender, "unknown-world", "%world%", args[2]);
                return;
            }
            try {
                double x = Double.parseDouble(args[3]);
                double y = Double.parseDouble(args[4]);
                double z = Double.parseDouble(args[5]);
                location = new Location(world, x, y, z);
            } catch (NumberFormatException exception) {
                plugin.messages().send(sender, "invalid-coordinates");
                return;
            }
        } else if (sender instanceof Player player) {
            location = player.getLocation();
        } else {
            plugin.messages().send(sender, "usage");
            return;
        }

        if (plugin.factory().spawn(definition, location, null) == null) {
            plugin.messages().send(sender, "spawn-failed", "%mob%", definition.displayName());
            return;
        }
        plugin.messages().send(
                sender,
                "spawned",
                "%mob%", definition.displayName(),
                "%location%", formatLocation(location));
    }

    private void kill(CommandSender sender, String[] args) {
        if (!hasAdminPermission(sender)) {
            return;
        }

        String zoneId = null;
        if (args.length >= 2) {
            SpawnZone zone = plugin.zones().get(args[1]);
            if (zone == null) {
                plugin.messages().send(sender, "unknown-zone", "%zone%", args[1]);
                return;
            }
            zoneId = zone.id();
        }

        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!isCustomMob(entity)) {
                    continue;
                }
                if (zoneId != null && !zoneId.equals(entityZoneId(entity))) {
                    continue;
                }
                entity.remove();
                removed++;
            }
        }
        plugin.messages().send(sender, "killed", "%amount%", String.valueOf(removed));
    }

    private boolean isCustomMob(Entity entity) {
        return entity.getPersistentDataContainer().has(
                plugin.mobKey(), PersistentDataType.STRING);
    }

    private String entityZoneId(Entity entity) {
        return entity.getPersistentDataContainer().get(
                plugin.zoneKey(), PersistentDataType.STRING);
    }

    private void reload(CommandSender sender) {
        if (!hasAdminPermission(sender)) {
            return;
        }
        plugin.reloadPlugin();
        plugin.messages().send(sender, "reloaded");
    }

    private boolean hasUsePermission(CommandSender sender) {
        if (sender.hasPermission(CMobs.PERMISSION_USE)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    private boolean hasAdminPermission(CommandSender sender) {
        if (sender.hasPermission(CMobs.PERMISSION_ADMIN)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    private static String formatLocation(Location location) {
        return location.getWorld().getName() + " "
                + format(location.getX()) + " "
                + format(location.getY()) + " "
                + format(location.getZ());
    }

    private static String format(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args) {
        if (args.length == 1) {
            List<String> available = new ArrayList<>();
            if (sender.hasPermission(CMobs.PERMISSION_USE)) {
                available.addAll(SUBCOMMANDS);
            }
            if (sender.hasPermission(CMobs.PERMISSION_ADMIN)) {
                available.add("spawn");
                available.add("kill");
                available.add("reload");
            }
            return filter(available, args[0]);
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (subcommand.equals("spawn") && sender.hasPermission(CMobs.PERMISSION_ADMIN)) {
                return filter(plugin.mobs().ids(), args[1]);
            }
            if (subcommand.equals("kill") && sender.hasPermission(CMobs.PERMISSION_ADMIN)) {
                return filter(plugin.zones().ids(), args[1]);
            }
        }
        if (args.length == 3 && subcommand.equals("spawn")) {
            List<String> worlds = new ArrayList<>();
            for (World world : Bukkit.getWorlds()) {
                worlds.add(world.getName());
            }
            return filter(worlds, args[2]);
        }
        return List.of();
    }

    private static List<String> filter(Collection<String> options, String prefix) {
        String lowerPrefix = prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lowerPrefix)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
