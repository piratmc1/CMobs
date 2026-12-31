package com.date44.cMobs;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Creates custom mobs and tags them so drops and zone limits keep working.
 */
public final class MobFactory {
    private final CMobs plugin;

    public MobFactory(CMobs plugin) {
        this.plugin = plugin;
    }

    /**
     * Spawns a custom mob at the given location.
     *
     * @param definition mob definition to apply
     * @param location   spawn location
     * @param zone       spawn zone the mob belongs to, or {@code null} for
     *                   manually spawned mobs
     * @return the spawned living entity, or {@code null} when spawning failed
     */
    public LivingEntity spawn(MobDefinition definition, Location location, SpawnZone zone) {
        if (location == null || location.getWorld() == null) {
            plugin.count("mobs.spawn_failed");
            return null;
        }

        Entity entity = location.getWorld().spawnEntity(
                location, definition.type(), CreatureSpawnEvent.SpawnReason.CUSTOM);
        if (!(entity instanceof LivingEntity living)) {
            if (entity != null) {
                entity.remove();
            }
            plugin.count("mobs.spawn_failed");
            return null;
        }

        definition.apply(living);
        PersistentDataContainer data = living.getPersistentDataContainer();
        data.set(plugin.mobKey(), PersistentDataType.STRING, definition.id());
        if (zone != null) {
            data.set(plugin.zoneKey(), PersistentDataType.STRING, zone.id());
        }
        plugin.count("mobs.spawned");
        plugin.count("mobs.spawned." + definition.id());
        return living;
    }
}
