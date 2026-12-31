package com.date44.cMobs;

import com.date44.mCore.MCore;
import com.date44.mCore.PluginMessages;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * CMobs spawns configurable custom mobs and keeps them inside configurable
 * spawn zones. The plugin does not create its own database: custom mobs are
 * tagged through their persistent data container and all statistics come from
 * config.yml.
 */
public final class CMobs extends JavaPlugin {
    public static final String PERMISSION_USE = "cmobs.use";
    public static final String PERMISSION_ADMIN = "cmobs.admin";

    private MCore core;
    private NamespacedKey mobKey;
    private NamespacedKey zoneKey;
    private MobRegistry mobs;
    private ZoneRegistry zones;
    private PluginMessages messages;
    private MobFactory factory;
    private MobSpawner spawner;
    private NaturalSpawnBlocker naturalSpawnBlocker;
    private boolean spawnEnabled = true;

    @Override
    public void onEnable() {
        if (!(Bukkit.getPluginManager().getPlugin("MCore") instanceof MCore mCore)) {
            getLogger().severe("MCore is required for CMobs.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        mCore.permissions().register(this, PERMISSION_USE, PERMISSION_ADMIN);
        core = mCore;
        mobKey = new NamespacedKey(this, "mob");
        zoneKey = new NamespacedKey(this, "zone");
        factory = new MobFactory(this);
        naturalSpawnBlocker = new NaturalSpawnBlocker(this);

        saveDefaultConfig();
        reloadPlugin();

        CMobsCommand command = new CMobsCommand(this);
        PluginCommand pluginCommand = getCommand("cmobs");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }
        Bukkit.getPluginManager().registerEvents(new MobListener(this), this);
        Bukkit.getPluginManager().registerEvents(naturalSpawnBlocker, this);

        spawner = new MobSpawner(this);
        spawner.start();
    }

    @Override
    public void onDisable() {
        if (spawner != null) {
            spawner.stop();
            spawner = null;
        }
        if (core != null) {
            core.metrics().clear(this);
        }
    }

    /**
     * Reloads config.yml, rebuilds the mob and zone registries and restarts
     * the spawn task with the new intervals.
     */
    public void reloadPlugin() {
        reloadConfig();
        messages = core.localization().forPlugin("cmobs", getConfig());
        mobs = MobRegistry.load(getConfig(), getLogger());
        zones = ZoneRegistry.load(getConfig(), mobs, getLogger());
        spawnEnabled = getConfig().getBoolean("settings.spawn-enabled", true);
        naturalSpawnBlocker.load(getConfig(), getLogger());
        registerMetricsGauges();
        if (spawner != null) {
            spawner.start();
        }
    }

    private void registerMetricsGauges() {
        core.metrics().clearGauges(this);
        core.metrics().registerGauge(
                this,
                "mobs.definitions",
                () -> mobs == null ? 0 : mobs.all().size());
        core.metrics().registerGauge(
                this,
                "zones",
                () -> zones == null ? 0 : zones.all().size());
        core.metrics().registerGauge(
                this,
                "zones.enabled",
                () -> zones == null
                        ? 0
                        : zones.all().stream().filter(SpawnZone::enabled).count());
        core.metrics().registerGauge(this, "spawn_enabled", () -> spawnEnabled ? 1 : 0);
    }

    void count(String metric) {
        if (core != null) {
            core.metrics().increment(this, metric);
        }
    }

    void count(String metric, long delta) {
        if (core != null && delta != 0) {
            core.metrics().add(this, metric, delta);
        }
    }

    public NamespacedKey mobKey() {
        return mobKey;
    }

    public NamespacedKey zoneKey() {
        return zoneKey;
    }

    public MobRegistry mobs() {
        return mobs;
    }

    public ZoneRegistry zones() {
        return zones;
    }

    public PluginMessages messages() {
        return messages;
    }

    public MobFactory factory() {
        return factory;
    }

    public MobSpawner spawner() {
        return spawner;
    }

    public NaturalSpawnBlocker naturalSpawnBlocker() {
        return naturalSpawnBlocker;
    }

    public boolean spawnEnabled() {
        return spawnEnabled;
    }
}
