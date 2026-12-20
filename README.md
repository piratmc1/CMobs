# CMobs

**CMobs** is a configurable custom mob and spawn zone plugin for Minecraft servers running Paper.

Server administrators can define their own mobs with custom health, damage, speed, detection range, experience and drops, and place them into cuboid spawn zones. Everything is configured in `config.yml`, so mobs and zones can be added, removed or tuned without recompiling the plugin.

## Features

- **Configurable Custom Mobs** — Define any number of mobs with their own entity type, name, health, damage, movement speed, detection range and experience.
- **Configurable Drops** — Every mob uses its own loot table with item amounts, optional drop chances, custom names, lore and custom model data.
- **Spawn Zones** — Cuboid zones in any world automatically spawn a weighted mix of custom mobs.
- **Player-Aware Spawning** — Zones can require a nearby player and avoid spawning mobs too close to players.
- **Zone Limits** — Each zone has its own maximum mob count, spawn interval and spawns per cycle.
- **Natural Spawn Control** — Optionally block vanilla natural mob spawning per world with configurable spawn reasons and entity exceptions.
- **Persistent Custom Mobs** — Spawned mobs do not despawn and keep their drops and stats after a restart.
- **Live Reload** — Reload mobs and zones with `/cmobs reload`.
- **Localized Messages** — Command responses follow each player's language chosen with `/language` and come from the shared MCore language files (`plugins/MCore/lang/<code>.yml`, section `cmobs`).
- **Shared Infrastructure** — CMobs requires MCore for permissions and localization, and does not create its own database or download extra libraries.

## Requirements

- Paper server compatible with plugin API `26.3`.
- Java 25.
- MCore installed and enabled before CMobs.

## Permissions

| Permission | Description |
|---|---|
| `cmobs.use` | Allows listing custom mobs and spawn zones. Enabled for all players by default. |
| `cmobs.admin` | Allows spawning and removing mobs and reloading the configuration. Operators only by default. |

## Commands

| Command | Description |
|---|---|
| `/cmobs list` | Lists all configured custom mobs and their stats. |
| `/cmobs zones` | Lists all spawn zones with the current mob count, limit and interval. |
| `/cmobs spawn <mob> [world x y z]` | Spawns a custom mob at your location or at the given coordinates. |
| `/cmobs kill [zone]` | Removes all custom mobs, or only the mobs of the given zone. |
| `/cmobs reload` | Reloads `config.yml` and restarts the spawn task. |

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
- `natural-spawn.enabled` — blocks natural (vanilla) mob spawning. Custom mobs spawned by CMobs are never blocked.
- `natural-spawn.worlds` — worlds where natural spawning is blocked; an empty list blocks every world.
- `natural-spawn.reasons` — creature spawn reasons treated as natural spawning (defaults to `NATURAL`, `RAID`, `PATROL` and `VILLAGE_INVASION`; chunk generation uses `NATURAL` on current Paper versions).
- `natural-spawn.exceptions` — entity types that are never blocked, for example `[BAT, VILLAGER]`.

Default mobs:

| Mob | Entity type | Health | Damage | Speed | Detection range | Experience | Drops |
|---|---|---|---|---|---|---|---|
| `bandit` | `VINDICATOR` | 25 | 4 | 0.38 | 14 | 15 | Emerald 2-4, Bandit Flag 0-1 |
| `sand_zombie` | `HUSK` | 35 | 4 | 0.3 | 14 | 25 | Rotten Flesh 2-5, Stick 2-3 |
| `spider` | `SPIDER` | 45 | 5 | 0.38 | 14 | 35 | String 1-3, Spider Eye 0-1 |
| `witch` | `WITCH` | 60 | 11 | 0.22 | 14 | 40 | Glowstone Dust 1-4, Glass Bottle 1 |

Example mob definition:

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

- `display-name` — name shown above the mob, supports `&` color codes.
- `type` — Bukkit entity type (`HUSK`, `SPIDER`, `WITCH`, `VINDICATOR`, ...).
- `health` — maximum health in health points (`20` = 10 hearts).
- `damage` — attack damage in health points (`2` = 1 heart).
- `speed` — movement speed attribute; the vanilla zombie value is `0.23`.
- `follow-range` — detection range in blocks.
- `experience` — experience dropped on death.
- `drops` — replaces the vanilla loot table; each drop supports `material`, `min`, `max`, optional `chance`, `name`, `lore` and `custom-model-data`.
- `corner1` / `corner2` — opposite cuboid corners with `x`, `y` and `z`.
- `max-mobs` — maximum number of zone mobs alive at once (`0` disables spawning in the zone).
- `spawn-interval-seconds` — delay between spawn cycles.
- `spawn-per-cycle` — maximum mobs spawned per cycle.
- `require-player-nearby` — spawn only while a player is within this distance of the zone (`0` = no player required).
- `min-player-distance` — do not spawn closer than this to a player.
- `mobs` — mob id to spawn weight map.

Player-facing messages are loaded from the shared MCore language files (`plugins/MCore/lang/<code>.yml`, section `cmobs`); optional per-plugin overrides can still be added under a `messages` section in `config.yml`. Players choose their language with `/language`.

## Storage

CMobs does not create its own database, configuration cache or player data files. Custom mobs are identified through their own persistent data container, so drops, zone limits and population counts keep working after a restart without any external storage. MCore is used for shared permissions and localization and is required at startup.

## Compatibility

- Minecraft server software: Paper
- Platform: Bukkit / Paper plugin API
- Dependencies: MCore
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

The CMobs JAR is created in `build/libs/`. Install both the MCore JAR and the CMobs JAR on your server.

## License

See the repository's license file for usage and distribution terms.

Created and maintained by Date44.

Copyright (c) 2026 Date44.

Licensed under the GNU General Public License v3.0.
See [LICENSE](LICENSE) for details.
