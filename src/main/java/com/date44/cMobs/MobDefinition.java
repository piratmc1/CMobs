package com.date44.cMobs;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;

import java.util.List;

/**
 * A custom mob definition loaded from config.yml.
 */
public record MobDefinition(
        String id,
        String displayName,
        EntityType type,
        double health,
        double damage,
        double speed,
        double followRange,
        int experience,
        boolean nameVisible,
        List<DropDefinition> drops) {

    private static final LegacyComponentSerializer SERIALIZER =
            LegacyComponentSerializer.legacyAmpersand();

    public MobDefinition {
        drops = List.copyOf(drops);
    }

    /**
     * Applies the full definition to a freshly spawned entity.
     */
    public void apply(LivingEntity entity) {
        AttributeInstance maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(health);
            entity.setHealth(health);
        }

        setAttribute(entity, Attribute.ATTACK_DAMAGE, damage);
        setAttribute(entity, Attribute.MOVEMENT_SPEED, speed);
        setAttribute(entity, Attribute.FOLLOW_RANGE, followRange);

        applyIdentity(entity);
    }

    /**
     * Reapplies configurable attributes to an already existing mob, for
     * example after a chunk load or a configuration reload. The current
     * health is kept unless it exceeds the new maximum.
     */
    public void refresh(LivingEntity entity) {
        AttributeInstance maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(health);
            if (entity.getHealth() > health) {
                entity.setHealth(health);
            }
        }

        setAttribute(entity, Attribute.ATTACK_DAMAGE, damage);
        setAttribute(entity, Attribute.MOVEMENT_SPEED, speed);
        setAttribute(entity, Attribute.FOLLOW_RANGE, followRange);

        applyIdentity(entity);
    }

    private void applyIdentity(LivingEntity entity) {
        if (!displayName.isBlank()) {
            entity.customName(SERIALIZER.deserialize(displayName));
            entity.setCustomNameVisible(nameVisible);
        }
        entity.setPersistent(true);
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired(true);
        }
    }

    private static void setAttribute(LivingEntity entity, Attribute attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }
}
