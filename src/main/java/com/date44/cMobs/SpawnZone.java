package com.date44.cMobs;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * A configurable cuboid spawn zone for custom mobs.
 */
public record SpawnZone(
        String id,
        boolean enabled,
        String worldName,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        int maxMobs,
        int spawnIntervalSeconds,
        int spawnPerCycle,
        int requirePlayerNearby,
        double minPlayerDistance,
        Map<String, Integer> mobWeights) {
    private static final int COLUMN_ATTEMPTS = 8;

    public SpawnZone {
        mobWeights = Collections.unmodifiableMap(new LinkedHashMap<>(mobWeights));
    }

    /**
     * Returns the zone volume as a bounding box.
     */
    public BoundingBox box() {
        return new BoundingBox(minX, minY, minZ, maxX + 1.0, maxY + 1.0, maxZ + 1.0);
    }

    /**
     * Checks whether a player is close enough to the zone to allow spawning.
     */
    public boolean hasPlayerNearby(World world) {
        if (requirePlayerNearby <= 0) {
            return true;
        }
        for (Entity entity : world.getNearbyEntities(box().expand(requirePlayerNearby))) {
            if (entity instanceof Player) {
                return true;
            }
        }
        return false;
    }

    /**
     * Picks a random safe location inside the zone. Only loaded chunks are
     * used, and a location must have a solid block below and two passable
     * blocks for the mob to stand in.
     *
     * @return a spawn location, or {@code null} when no safe spot was found
     */
    public Location findSpawnLocation(World world, Random random) {
        int width = maxX - minX + 1;
        int depth = maxZ - minZ + 1;

        for (int attempt = 0; attempt < COLUMN_ATTEMPTS; attempt++) {
            int x = minX + random.nextInt(width);
            int z = minZ + random.nextInt(depth);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            Location location = findSafeLocation(world, x, z);
            if (location != null) {
                return location;
            }
        }
        return null;
    }

    private Location findSafeLocation(World world, int x, int z) {
        for (int y = maxY; y >= minY; y--) {
            Block block = world.getBlockAt(x, y, z);
            if (!block.isPassable() || block.isLiquid()) {
                continue;
            }
            Block below = world.getBlockAt(x, y - 1, z);
            if (!below.isSolid() || below.isLiquid()) {
                continue;
            }
            if (!world.getBlockAt(x, y + 1, z).isPassable()) {
                continue;
            }
            return new Location(world, x + 0.5, y, z + 0.5);
        }
        return null;
    }
}
