# CMobs

**CMobs** is a configurable custom mob and spawn zone plugin for Minecraft servers running Paper.

Server administrators can define their own mobs with custom health, damage, speed, detection range, experience and drops, and place them into cuboid spawn zones. Everything is configured in `config.yml`, so mobs and zones can be added, removed or tuned without recompiling the plugin. Custom mobs use the vanilla AI of their configured entity type; CMobs changes their statistics, name, drops, persistence and spawning.

## Features

- **Configurable Custom Mobs** — Define any number of mobs with their own entity type, name, health, damage, movement speed, detection range and experience.
- **Configurable Drops** — Every mob uses its own loot table with item amounts, optional drop chances, custom names, lore and custom model data.
- **Spawn Zones** — Cuboid zones in any world automatically spawn a weighted mix of custom mobs.
- **Player-Aware Spawning** — Zones can require a nearby player and avoid spawning mobs too close to players.
- **Zone Limits** — Each zone has its own maximum mob count, spawn interval and spawns per cycle.
- **Natural Spawn Control** — Optionally block vanilla natural mob spawning per world with configurable spawn reasons and entity exceptions.
- **Persistent Custom Mobs** — Spawned mobs do not despawn and keep their drops and stats after a restart.
- **Live Reload** — Reload mobs, zones, settings and spawn cycle intervals with `/cmobs reload`.
- **Localized Messages** — Command responses follow each player's language chosen with `/language` and come from the shared MCore language files (`plugins/MCore/lang/<code>.yml`, section `cmobs`).
- **Shared Infrastructure** — CMobs requires MCore for permissions and localization, and does not create its own database or download extra libraries.
- **Metrics** — Reports counters (`mobs.spawned`, `mobs.spawned.<id>`, `mobs.killed`, `mobs.spawn_failed`, `natural_spawn.blocked`) and gauges (`mobs.definitions`, `zones`, `zones.enabled`, `spawn_enabled`) to MCore's metrics endpoint (`GET /metrics`).

## Requirements

- Paper server compatible with plugin API `26.3`.
- Java 25.
- MCore installed and enabled before CMobs.

## Permissions

| Permission | Description | Default |
|---|---|---|
| `cmobs.use` | Allows listing custom mobs and spawn zones. | All players (`true`) |
| `cmobs.admin` | Allows spawning and removing mobs and reloading the configuration. | Operators (`op`) |

## Commands

| Command | Description |
|---|---|
| `/cmobs list` | Lists all configured custom mobs and their stats. |
| `/cmobs zones` | Lists all spawn zones with the current mob count, limit, interval and enabled state. |
| `/cmobs spawn <mob> [world x y z]` | Spawns a custom mob at your location or at the given coordinates. |
| `/cmobs kill [zone]` | Removes all custom mobs, or only the mobs of the given zone, directly without drops or experience. |
| `/cmobs reload` | Reloads `config.yml` and restarts the spawn task. |

Notes:

- `/cmobs list` and `/cmobs zones` require `cmobs.use`; `/cmobs spawn`, `/cmobs kill` and `/cmobs reload` require `cmobs.admin`. An unknown subcommand or `/cmobs` without arguments prints the command usage.
- Mob and zone ids are case-insensitive. World names are matched exactly against the server world name.
- The coordinate form of `/cmobs spawn` is used only when all four values (`world`, `x`, `y`, `z`) are given (six arguments including `spawn` and `<mob>`). A player who provides fewer arguments spawns the mob at their own location; the console must provide the full coordinate form.
- `/cmobs reload` replaces the loaded mob, zone and message registries and restarts the spawn task (zone cooldowns are reset). Mobs that are already loaded are not refreshed immediately; their attributes are reapplied when their chunk's entities are loaded again.
- Tab completion suggests subcommands, mob ids, zone ids and world names according to the sender's permissions.

## Configuration

Global settings:

```yaml
settings:
  spawn-enabled: true
  natural-spawn:
    enabled: false
    worlds: []
    reasons:
      - NATURAL
      - RAID
      - PATROL
      - VILLAGE_INVASION
    exceptions: []
```

- `spawn-enabled` — enables automatic spawning inside spawn zones.
- `natural-spawn.enabled` — blocks natural (vanilla) mob spawning. Custom mobs spawned by CMobs are never blocked by the default reason list.
- `natural-spawn.worlds` — worlds where natural spawning is blocked; an empty list blocks every world.
- `natural-spawn.reasons` — creature spawn reasons treated as natural spawning (defaults to `NATURAL`, `RAID`, `PATROL` and `VILLAGE_INVASION`; chunk generation uses `NATURAL` on current Paper versions). If the list is omitted or empty, the default reasons are used.
- `natural-spawn.exceptions` — entity types that are never blocked, for example `[BAT, VILLAGER]`.

Default mobs:

| Mob | Entity type | Health | Damage | Speed | Detection range | Experience | Drops |
|---|---|---|---|---|---|---|---|
| `bandit` | `VINDICATOR` | 25 | 4 | 0.38 | 14 | 15 | Emerald 2-4, Bandit Flag 0-1 |
| `sand_zombie` | `HUSK` | 35 | 4 | 0.3 | 14 | 25 | Rotten Flesh 2-5, Stick 2-3 |
| `spider` | `SPIDER` | 45 | 5 | 0.38 | 14 | 35 | String 1-3, Spider Eye 0-1 |
| `witch` | `WITCH` | 60 | 11 | 0.22 | 14 | 40 | Glowstone Dust 1-4, Glass Bottle 1 |

Example mob definition (from the default configuration):

```yaml
mobs:
  bandit:
    display-name: "&cBandit"
    type: VINDICATOR
    health: 25.0
    damage: 4.0
    speed: 0.38
    follow-range: 14.0
    experience: 15
    name-visible: true
    drops:
      emerald:
        material: EMERALD
        min: 2
        max: 4
      bandit-flag:
        material: WHITE_BANNER
        min: 0
        max: 1
        name: "&cBandit Flag"
        lore:
          - "&7A torn flag carried by the bandits."
```

Example spawn zone:

```yaml
zones:
  bandit_camp:
    enabled: true
    world: world
    corner1:
      x: 100
      y: 60
      z: 100
    corner2:
      x: 150
      y: 90
      z: 150
    max-mobs: 8
    spawn-interval-seconds: 30
    spawn-per-cycle: 2
    require-player-nearby: 32
    min-player-distance: 8
    mobs:
      bandit: 3
      sand_zombie: 1
```

The default `config.yml` ships two example zones, `bandit_camp` and `desert_ruins`, both with `enabled: false`. Set `enabled: true` and adjust the coordinates and world name to activate them.

Mob options:

- `display-name` — name shown above the mob, supports `&` color codes. If omitted, the mob id is used; if empty, no custom name is applied.
- `type` — Bukkit entity type (`HUSK`, `SPIDER`, `WITCH`, `VINDICATOR`, ...). The type must be alive and spawnable, otherwise the mob is skipped.
- `health` — maximum health in health points (`20` = 10 hearts), must be greater than `0`. Default `20.0`.
- `damage` — attack damage in health points (`2` = 1 heart), must be `0` or greater. Default `2.0`.
- `speed` — movement speed attribute, must be greater than `0`; the vanilla zombie value is `0.23`. Default `0.23`.
- `follow-range` — detection range in blocks, must be greater than `0`. Default `16.0`.
- `experience` — experience dropped on death, must be `0` or greater (negative values become `0`). Default `0`.
- `name-visible` — whether the custom name is always visible. Default `true`.
- `drops` — replaces the vanilla loot table; each drop supports `material`, `min` (default `1`), `max` (default `min`, never lower than `min`), optional `chance` (`0.0`–`1.0`, default `1.0`), optional `name`, `lore` (list of lines) and `custom-model-data`.

Zone options:

- `enabled` — whether the zone spawns mobs. Default `true`.
- `world` — world name (required, matched exactly); the zone stays idle while the world is not loaded.
- `corner1` / `corner2` — opposite cuboid corners with `x`, `y` and `z`.
- `max-mobs` — maximum number of zone mobs alive at once (`0` disables spawning in the zone). Default `10`.
- `spawn-interval-seconds` — delay between spawn cycles, at least `1`. Default `30`.
- `spawn-per-cycle` — maximum spawn attempts per cycle, at least `1`. Default `1`.
- `require-player-nearby` — spawn only while a player is within this distance of the zone (`0` = no player required). Default `32`.
- `min-player-distance` — do not spawn closer than this to a player (`0` = no distance check). Default `8.0`.
- `mobs` — mob id to spawn weight map; unknown mob ids are skipped and weights are at least `1`. A zone without valid mobs is skipped.

Player-facing messages are loaded from the shared MCore language files (`plugins/MCore/lang/<code>.yml`, section `cmobs`). Optional per-plugin overrides can still be added under a `messages` section in `config.yml` (for example `messages.usage` or `messages.prefix`). Players choose their language with `/language`.

## Storage

CMobs does not create its own database, configuration cache or player data files. Custom mobs are identified through their own persistent data container (`cmobs:mob` and `cmobs:zone`), so drops, zone limits and population counts keep working after a restart without any external storage. MCore is used for shared permissions and localization and is required at startup.

## Documentation

Detailed documentation has not been published yet. It is planned to be published on the PiratMC website later.

## Compatibility

- Minecraft server software: Paper
- Platform: Bukkit / Paper plugin API `26.3`
- Java: 25
- Dependencies: MCore (`depend: [MCore]`)
- Developed primarily for the Minecraft and Paper version used by the PiratMC server. Compatibility with other versions is not guaranteed, but contributions and community testing are welcome.

## Purpose

CMobs is designed for servers that need custom enemies without writing a new plugin for every mob. It can be used for bandit camps, desert ruins, dungeons, event areas and other places where administrators want full control over mob stats, loot and spawn density.

## Build

Java 25 and Gradle are required. MCore is a separate repository; clone both projects side by side and build MCore first, then CMobs:

```bash
git clone https://github.com/piratmc1/MCore.git
git clone <CMobs-repository-URL>

cd MCore
gradle build

cd ../CMobs
gradle build
```

The CMobs JAR is created in `build/libs/CMobs-1.0.0.jar`. Install both the MCore JAR and the CMobs JAR on your server.

## License

See the repository's license file for usage and distribution terms.

Created and maintained by Date44.

Copyright (c) 2026 Date44.

Licensed under the GNU General Public License v3.0.
See [LICENSE](LICENSE) for details.
