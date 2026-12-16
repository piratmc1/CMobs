package com.date44.cMobs;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Random;

/**
 * A single configurable item drop of a custom mob.
 *
 * <p>Drop amounts are rolled between {@code minAmount} and {@code maxAmount}
 * (inclusive). A drop with {@code chance} below 1.0 is only rolled with that
 * probability, which makes optional drops such as a 0-1 flag possible.</p>
 */
public record DropDefinition(
        Material material,
        int minAmount,
        int maxAmount,
        double chance,
        String displayName,
        List<String> lore,
        Integer customModelData) {
    private static final LegacyComponentSerializer SERIALIZER =
            LegacyComponentSerializer.legacyAmpersand();

    public DropDefinition {
        lore = List.copyOf(lore);
    }

    /**
     * Rolls the drop.
     *
     * @return the rolled item stack, or {@code null} when the chance check
     *         fails or the rolled amount is zero
     */
    public ItemStack roll(Random random) {
        if (chance < 1.0 && random.nextDouble() >= chance) {
            return null;
        }

        int amount = minAmount >= maxAmount
                ? minAmount
                : minAmount + random.nextInt(maxAmount - minAmount + 1);
        if (amount <= 0) {
            return null;
        }

        ItemStack item = new ItemStack(material, amount);
        boolean hasName = displayName != null && !displayName.isBlank();
        if (!hasName && lore.isEmpty() && customModelData == null) {
            return item;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        if (hasName) {
            meta.displayName(SERIALIZER.deserialize(displayName));
        }
        if (!lore.isEmpty()) {
            meta.lore(lore.stream().map(SERIALIZER::deserialize).toList());
        }
        if (customModelData != null) {
            meta.setCustomModelData(customModelData);
        }
        item.setItemMeta(meta);
        return item;
    }
}
