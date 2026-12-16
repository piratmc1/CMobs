package com.date44.cMobs;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Periodically spawns custom mobs inside configured spawn zones.
 */
public final class MobSpawner {
    private static final long CHECK_INTERVAL_TICKS = 20L;

    private final CMobs plugin;
    private final Random random = new Random();
    private final Map<String, Integer> cooldowns = new HashMap<>();

    private BukkitTask task;

    public MobSpawner(CMobs plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        cooldowns.clear();
        task = Bukkit.getScheduler().runTaskTimer(
                plugin, this::tick, CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        if (!plugin.spawnEnabled()) {
            return;
        }

        ZoneRegistry zones = plugin.zones();
        cooldowns.keySet().removeIf(id -> zones.get(id) == null);
        for (SpawnZone zone : zones.all()) {
            if (!zone.enabled()) {
                continue;
            }

            int cooldown = cooldowns.getOrDefault(
                    zone.id(), zone.spawnIntervalSeconds()) - 1;
            if (cooldown > 0) {
                cooldowns.put(zone.id(), cooldown);
                continue;
            }

            cooldowns.put(zone.id(), zone.spawnIntervalSeconds());
            trySpawn(zone);
        }
    }

    private void trySpawn(SpawnZone zone) {
        World world = Bukkit.getWorld(zone.worldName());
        if (world == null || !zone.hasPlayerNearby(world)) {
            return;
        }

        int room = zone.maxMobs() - countMobs(zone, world);
        if (room <= 0) {
            return;
        }

        int attempts = Math.min(zone.spawnPerCycle(), room);
        for (int attempt = 0; attempt < attempts; attempt++) {
            MobDefinition definition = pickMob(zone);
            if (definition == null) {
                return;
            }

            Location location = zone.findSpawnLocation(world, random);
            if (location == null || isNearPlayer(location, zone.minPlayerDistance())) {
                continue;
            }
            plugin.factory().spawn(definition, location, zone);
        }
    }

    /**
     * Counts living zone mobs currently in the zone.
     */
    public int countMobs(SpawnZone zone) {
        World world = Bukkit.getWorld(zone.worldName());
        if (world == null) {
            return 0;
        }
        return countMobs(zone, world);
    }

    private int countMobs(SpawnZone zone, World world) {
        int count = 0;
        for (Entity entity : world.getNearbyEntities(zone.box())) {
            if (!(entity instanceof LivingEntity living) || living.isDead()) {
                continue;
            }
            String zoneId = living.getPersistentDataContainer().get(
                    plugin.zoneKey(), PersistentDataType.STRING);
            if (zone.id().equals(zoneId)) {
                count++;
            }
        }
        return count;
    }

    private MobDefinition pickMob(SpawnZone zone) {
        int totalWeight = 0;
        for (int weight : zone.mobWeights().values()) {
            totalWeight += weight;
        }
        if (totalWeight <= 0) {
            return null;
        }

        int roll = random.nextInt(totalWeight);
        for (Map.Entry<String, Integer> entry : zone.mobWeights().entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) {
                return plugin.mobs().get(entry.getKey());
            }
        }
        return null;
    }

    private static boolean isNearPlayer(Location location, double distance) {
        if (distance <= 0.0) {
            return false;
        }
        double squaredDistance = distance * distance;
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) < squaredDistance) {
                return true;
            }
        }
        return false;
    }
}
