package com.date44.cMobs;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;

/**
 * Sends configurable messages with legacy ampersand color codes.
 */
public final class Messages {
    private static final LegacyComponentSerializer SERIALIZER =
            LegacyComponentSerializer.legacyAmpersand();
    private static final String DEFAULT_PREFIX = "&7>>>>> &r";

    private static final Map<String, String> DEFAULT_MESSAGES = createDefaultMessages();

    private final FileConfiguration config;
    private final Component prefix;

    public Messages(FileConfiguration config) {
        this.config = config;
        this.prefix = color(config.getString("messages.prefix", DEFAULT_PREFIX));
    }

    public void send(Audience audience, String key, String... placeholders) {
        audience.sendMessage(prefix.append(get(key, placeholders)));
    }

    public Component get(String key, String... placeholders) {
        String message = config.getString(
                "messages." + key,
                DEFAULT_MESSAGES.getOrDefault(key, ""));
        return color(applyPlaceholders(message, placeholders));
    }

    private static Component color(String message) {
        return SERIALIZER.deserialize(message);
    }

    private static String applyPlaceholders(String message, String... placeholders) {
        String result = message;
        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            result = result.replace(placeholders[index], placeholders[index + 1]);
        }
        return result;
    }

    private static Map<String, String> createDefaultMessages() {
        Map<String, String> messages = new HashMap<>();
        messages.put("no-permission", "&cYou do not have permission to do that.");
        messages.put("player-only", "&cOnly players can use this command.");
        messages.put("usage", "&7Usage: &f/cmobs <list|zones|spawn|kill|reload>");
        messages.put("unknown-mob", "&cUnknown mob: &f%mob%");
        messages.put("unknown-zone", "&cUnknown zone: &f%zone%");
        messages.put("unknown-world", "&cUnknown world: &f%world%");
        messages.put("invalid-coordinates", "&cCoordinates must be numbers.");
        messages.put("mob-list-header", "&7Custom mobs:");
        messages.put("mob-list-entry",
                "&8- &f%mob% &7(%id%) &8| &7health: &f%health%"
                        + " &8| &7damage: &f%damage% &8| &7speed: &f%speed%"
                        + " &8| &7range: &f%range% &8| &7exp: &f%experience%");
        messages.put("mob-list-empty", "&7No custom mobs are defined.");
        messages.put("zone-list-header", "&7Spawn zones:");
        messages.put("zone-list-entry",
                "&8- &f%zone% &7(%world%) &8| &7mobs: &f%mobs%&7/&f%max%"
                        + " &8| &7interval: &f%interval%&7s &8| &7enabled: &f%enabled%");
        messages.put("zone-list-empty", "&7No spawn zones are defined.");
        messages.put("spawned", "&aMob &f%mob% &aspawned at &f%location%&a.");
        messages.put("spawn-failed", "&cCould not spawn mob &f%mob%&c.");
        messages.put("killed", "&aRemoved &f%amount% &acustom mob(s).");
        messages.put("reloaded", "&aConfiguration reloaded.");
        return messages;
    }
}
