package com.date44.cMobs;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Loads and stores spawn zones defined in the "zones" section of config.yml.
 */
public final class ZoneRegistry {
    private static final int DEFAULT_MAX_MOBS = 10;
    private static final int DEFAULT_SPAWN_INTERVAL_SECONDS = 30;
    private static final int DEFAULT_SPAWN_PER_CYCLE = 1;
    private static final int DEFAULT_REQUIRE_PLAYER_NEARBY = 32;
    private static final double DEFAULT_MIN_PLAYER_DISTANCE = 8.0;

    private final Map<String, SpawnZone> zones;

    private ZoneRegistry(Map<String, SpawnZone> zones) {
        this.zones = Collections.unmodifiableMap(zones);
    }

    public static ZoneRegistry load(
            FileConfiguration config,
            MobRegistry mobs,
            Logger logger) {
        Map<String, SpawnZone> zones = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("zones");
        if (section == null) {
            logger.warning("No spawn zones are defined in config.yml.");
            return new ZoneRegistry(zones);
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection zoneSection = section.getConfigurationSection(key);
            if (zoneSection == null) {
                logger.warning("Zone '" + key + "' is not a configuration section and was skipped.");
                continue;
            }

            String id = key.toLowerCase(Locale.ROOT);
            if (zones.containsKey(id)) {
                logger.warning("Duplicate zone id '" + id + "' was skipped.");
                continue;
            }

            SpawnZone zone = readZone(zoneSection, id, mobs, logger);
            if (zone != null) {
                zones.put(id, zone);
            }
        }

        return new ZoneRegistry(zones);
    }

    private static SpawnZone readZone(
            ConfigurationSection section,
            String zoneId,
            MobRegistry mobs,
            Logger logger) {
        String worldName = section.getString("world", "").trim();
        if (worldName.isBlank()) {
            logger.warning("Zone '" + zoneId + "': 'world' is required, zone skipped.");
            return null;
        }

        if (!hasCorner(section, "corner1") || !hasCorner(section, "corner2")) {
            logger.warning("Zone '" + zoneId + "': 'corner1' and 'corner2' need x, y and z, "
                    + "zone skipped.");
            return null;
        }

        int x1 = section.getInt("corner1.x");
        int y1 = section.getInt("corner1.y");
        int z1 = section.getInt("corner1.z");
        int x2 = section.getInt("corner2.x");
        int y2 = section.getInt("corner2.y");
        int z2 = section.getInt("corner2.z");

        ConfigurationSection mobsSection = section.getConfigurationSection("mobs");
        if (mobsSection == null || mobsSection.getKeys(false).isEmpty()) {
            logger.warning("Zone '" + zoneId + "': no mobs are configured, zone skipped.");
            return null;
        }

        Map<String, Integer> weights = readMobWeights(mobsSection, zoneId, mobs, logger);
        if (weights.isEmpty()) {
            logger.warning("Zone '" + zoneId + "': no valid mobs are configured, zone skipped.");
            return null;
        }

        if (Bukkit.getWorld(worldName) == null) {
            logger.warning("Zone '" + zoneId + "': world '" + worldName
                    + "' is not loaded yet, the zone stays idle until it is available.");
        }

        return new SpawnZone(
                zoneId,
                section.getBoolean("enabled", true),
                worldName,
                Math.min(x1, x2),
                Math.min(y1, y2),
                Math.min(z1, z2),
                Math.max(x1, x2),
                Math.max(y1, y2),
                Math.max(z1, z2),
                Math.max(0, section.getInt("max-mobs", DEFAULT_MAX_MOBS)),
                Math.max(1, section.getInt(
                        "spawn-interval-seconds", DEFAULT_SPAWN_INTERVAL_SECONDS)),
                Math.max(1, section.getInt("spawn-per-cycle", DEFAULT_SPAWN_PER_CYCLE)),
                Math.max(0, section.getInt(
                        "require-player-nearby", DEFAULT_REQUIRE_PLAYER_NEARBY)),
                Math.max(0.0, section.getDouble(
                        "min-player-distance", DEFAULT_MIN_PLAYER_DISTANCE)),
                weights);
    }

    private static Map<String, Integer> readMobWeights(
            ConfigurationSection mobsSection,
            String zoneId,
            MobRegistry mobs,
            Logger logger) {
        Map<String, Integer> weights = new LinkedHashMap<>();
        for (String mobId : mobsSection.getKeys(false)) {
            MobDefinition definition = mobs.get(mobId);
            if (definition == null) {
                logger.warning("Zone '" + zoneId + "': unknown mob '" + mobId + "', entry skipped.");
                continue;
            }
            weights.put(definition.id(), Math.max(1, mobsSection.getInt(mobId, 1)));
        }
        return weights;
    }

    private static boolean hasCorner(ConfigurationSection section, String corner) {
        return section.isSet(corner + ".x")
                && section.isSet(corner + ".y")
                && section.isSet(corner + ".z");
    }

    public SpawnZone get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return zones.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<SpawnZone> all() {
        return zones.values();
    }

    public Set<String> ids() {
        return zones.keySet();
    }

    public boolean isEmpty() {
        return zones.isEmpty();
    }
}
