package com.date44.cMobs;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Loads and stores custom mobs defined in the "mobs" section of config.yml.
 */
public final class MobRegistry {
    private static final double DEFAULT_HEALTH = 20.0;
    private static final double DEFAULT_DAMAGE = 2.0;
    private static final double DEFAULT_SPEED = 0.23;
    private static final double DEFAULT_FOLLOW_RANGE = 16.0;
    private static final int DEFAULT_EXPERIENCE = 0;

    private final Map<String, MobDefinition> mobs;

    private MobRegistry(Map<String, MobDefinition> mobs) {
        this.mobs = Collections.unmodifiableMap(mobs);
    }

    public static MobRegistry load(FileConfiguration config, Logger logger) {
        Map<String, MobDefinition> mobs = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("mobs");
        if (section == null) {
            logger.warning("No custom mobs are defined in config.yml.");
            return new MobRegistry(mobs);
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection mobSection = section.getConfigurationSection(key);
            if (mobSection == null) {
                logger.warning("Mob '" + key + "' is not a configuration section and was skipped.");
                continue;
            }

            String id = key.toLowerCase(Locale.ROOT);
            if (mobs.containsKey(id)) {
                logger.warning("Duplicate mob id '" + id + "' was skipped.");
                continue;
            }

            EntityType type = readType(mobSection, id, logger);
            if (type == null) {
                continue;
            }

            mobs.put(id, new MobDefinition(
                    id,
                    mobSection.getString("display-name", key),
                    type,
                    readNumber(mobSection, id, "health", DEFAULT_HEALTH, false, logger),
                    readNumber(mobSection, id, "damage", DEFAULT_DAMAGE, true, logger),
                    readNumber(mobSection, id, "speed", DEFAULT_SPEED, false, logger),
                    readNumber(mobSection, id, "follow-range", DEFAULT_FOLLOW_RANGE, false, logger),
                    Math.max(0, mobSection.getInt("experience", DEFAULT_EXPERIENCE)),
                    mobSection.getBoolean("name-visible", true),
                    readDrops(mobSection, id, logger)));
        }

        return new MobRegistry(mobs);
    }

    private static EntityType readType(ConfigurationSection section, String mobId, Logger logger) {
        String typeName = section.getString("type", "").trim();
        EntityType type = null;
        if (!typeName.isBlank()) {
            try {
                type = EntityType.valueOf(typeName.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Reported below with the configured value.
            }
        }

        if (type == null || !type.isSpawnable() || !type.isAlive()) {
            logger.warning("Mob '" + mobId + "': unknown or unsupported entity type '"
                    + typeName + "', mob skipped.");
            return null;
        }
        return type;
    }

    private static double readNumber(
            ConfigurationSection section,
            String mobId,
            String path,
            double fallback,
            boolean allowZero,
            Logger logger) {
        double value = section.getDouble(path, fallback);
        boolean valid = allowZero ? value >= 0.0 : value > 0.0;
        if (!valid) {
            logger.warning("Mob '" + mobId + "': '" + path + "' must be "
                    + (allowZero ? "zero or greater" : "greater than zero")
                    + ", using " + fallback + ".");
            return fallback;
        }
        return value;
    }

    private static List<DropDefinition> readDrops(
            ConfigurationSection section,
            String mobId,
            Logger logger) {
        ConfigurationSection dropsSection = section.getConfigurationSection("drops");
        if (dropsSection == null) {
            return List.of();
        }

        List<DropDefinition> drops = new ArrayList<>();
        for (String key : dropsSection.getKeys(false)) {
            ConfigurationSection dropSection = dropsSection.getConfigurationSection(key);
            if (dropSection == null) {
                logger.warning("Mob '" + mobId + "': drop '" + key
                        + "' is not a configuration section and was skipped.");
                continue;
            }

            Material material = Material.matchMaterial(dropSection.getString("material", ""));
            if (material == null || material.isAir()) {
                logger.warning("Mob '" + mobId + "': drop '" + key
                        + "' has an unknown material and was skipped.");
                continue;
            }

            int min = Math.max(0, dropSection.getInt("min", 1));
            int max = Math.max(min, dropSection.getInt("max", min));
            double chance = Math.max(0.0, Math.min(1.0, dropSection.getDouble("chance", 1.0)));
            Integer customModelData = dropSection.isSet("custom-model-data")
                    ? dropSection.getInt("custom-model-data")
                    : null;

            drops.add(new DropDefinition(
                    material,
                    min,
                    max,
                    chance,
                    dropSection.getString("name"),
                    dropSection.getStringList("lore"),
                    customModelData));
        }
        return drops;
    }

    public MobDefinition get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return mobs.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<MobDefinition> all() {
        return mobs.values();
    }

    public Set<String> ids() {
        return mobs.keySet();
    }

    public boolean isEmpty() {
        return mobs.isEmpty();
    }
}
