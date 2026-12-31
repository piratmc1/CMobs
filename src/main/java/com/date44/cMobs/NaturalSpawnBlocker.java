package com.date44.cMobs;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Cancels natural (vanilla) creature spawning so that only custom mobs spawned
 * by CMobs or other plugins appear in the world. Everything is driven by the
 * "settings.natural-spawn" section of config.yml; the plugin does not need a
 * database or extra libraries for this feature.
 */
public final class NaturalSpawnBlocker implements Listener {
    private static final List<CreatureSpawnEvent.SpawnReason> DEFAULT_REASONS = List.of(
            CreatureSpawnEvent.SpawnReason.NATURAL,
            CreatureSpawnEvent.SpawnReason.RAID,
            CreatureSpawnEvent.SpawnReason.PATROL,
            CreatureSpawnEvent.SpawnReason.VILLAGE_INVASION);

    private final CMobs plugin;

    private boolean enabled;
    private Set<String> worlds = Set.of();
    private Set<CreatureSpawnEvent.SpawnReason> reasons =
            EnumSet.noneOf(CreatureSpawnEvent.SpawnReason.class);
    private Set<EntityType> exceptions = EnumSet.noneOf(EntityType.class);

    public NaturalSpawnBlocker(CMobs plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads the natural spawn settings from config.yml.
     */
    public void load(FileConfiguration config, Logger logger) {
        enabled = config.getBoolean("settings.natural-spawn.enabled", false);
        worlds = readWorlds(config);
        reasons = readReasons(config, logger);
        exceptions = readExceptions(config, logger);

        if (enabled) {
            logger.info("Natural spawn blocking is enabled for "
                    + (worlds.isEmpty() ? "all worlds" : String.join(", ", worlds))
                    + " (reasons: " + reasons + ").");
        }
    }

    private static Set<String> readWorlds(FileConfiguration config) {
        Set<String> names = new HashSet<>();
        for (String world : config.getStringList("settings.natural-spawn.worlds")) {
            if (world != null && !world.isBlank()) {
                names.add(world.trim().toLowerCase(Locale.ROOT));
            }
        }
        return Set.copyOf(names);
    }

    private static Set<CreatureSpawnEvent.SpawnReason> readReasons(
            FileConfiguration config,
            Logger logger) {
        EnumSet<CreatureSpawnEvent.SpawnReason> parsed =
                EnumSet.noneOf(CreatureSpawnEvent.SpawnReason.class);
        List<String> configured = config.getStringList("settings.natural-spawn.reasons");
        if (configured.isEmpty()) {
            parsed.addAll(DEFAULT_REASONS);
            return parsed;
        }

        for (String name : configured) {
            if (name == null || name.isBlank()) {
                continue;
            }
            try {
                parsed.add(CreatureSpawnEvent.SpawnReason.valueOf(
                        name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                logger.warning("Natural spawn: unknown spawn reason '" + name
                        + "' was skipped.");
            }
        }
        return parsed;
    }

    private static Set<EntityType> readExceptions(FileConfiguration config, Logger logger) {
        EnumSet<EntityType> parsed = EnumSet.noneOf(EntityType.class);
        for (String name : config.getStringList("settings.natural-spawn.exceptions")) {
            if (name == null || name.isBlank()) {
                continue;
            }
            try {
                parsed.add(EntityType.valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                logger.warning("Natural spawn: unknown entity type '" + name
                        + "' was skipped.");
            }
        }
        return parsed;
    }

    public boolean enabled() {
        return enabled;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (enabled && isBlocked(event)) {
            event.setCancelled(true);
            plugin.count("natural_spawn.blocked");
        }
    }

    private boolean isBlocked(CreatureSpawnEvent event) {
        if (!reasons.contains(event.getSpawnReason())) {
            return false;
        }
        if (!worlds.isEmpty() && !worlds.contains(
                event.getLocation().getWorld().getName().toLowerCase(Locale.ROOT))) {
            return false;
        }
        if (exceptions.contains(event.getEntityType())) {
            return false;
        }
        // Custom mobs spawned by CMobs must always survive, even if a reason
        // such as CHUNK_GEN is used while restoring them.
        return !event.getEntity().getPersistentDataContainer().has(
                plugin.mobKey(), PersistentDataType.STRING);
    }
}
