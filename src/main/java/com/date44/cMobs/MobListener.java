package com.date44.cMobs;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Applies custom drops, experience and config changes to tagged mobs.
 */
public final class MobListener implements Listener {
    private final CMobs plugin;

    public MobListener(CMobs plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        MobDefinition definition = plugin.mobs().get(readMobId(event.getEntity()));
        if (definition == null) {
            return;
        }
        plugin.count("mobs.killed");
        plugin.count("mobs.killed." + definition.id());

        event.getDrops().clear();
        Random random = ThreadLocalRandom.current();
        for (DropDefinition drop : definition.drops()) {
            ItemStack item = drop.roll(random);
            if (item != null) {
                event.getDrops().add(item);
            }
        }
        event.setDroppedExp(definition.experience());
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            MobDefinition definition = plugin.mobs().get(readMobId(living));
            if (definition != null) {
                definition.refresh(living);
            }
        }
    }

    private String readMobId(Entity entity) {
        return entity.getPersistentDataContainer().get(
                plugin.mobKey(), PersistentDataType.STRING);
    }
}
