<p align="center">
  <img src="docs/banner.png" alt="Zombie Custom Drops Banner" width="100%">
</p>

<p align="center">
  <img src="https://cdn.jsdelivr.io/npm/@intergrav/devins-badges@3/assets/cozy/supported/forge_vector.svg" alt="Supported on Forge" height="44">
  <img src="https://cdn.jsdelivr.io/npm/@intergrav/devins-badges@3/assets/cozy/supported/neoforge_vector.svg" alt="Supported on NeoForge" height="44">
  <img src="https://img.shields.io/badge/MC-1.20.1%20%7C%201.21.1-22c55e?style=for-the-badge" alt="Minecraft Versions" height="36">
  <img src="https://img.shields.io/badge/License-MIT-f59e0b?style=for-the-badge" alt="MIT License" height="36">
</p>

---

## Overview

**Zombie Custom Drops** is a Minecraft mod for Forge (`1.20.1`) and NeoForge (`1.21.1`) that adds configurable extra item drops to zombie-family mobs. Each entry defines an item, optional mob filter, optional item data, drop chance, and stack size range.

> **Server-side only:** Clients do not need Zombie Custom Drops installed to join a server running it. Config changes apply when you save the file, with no `/reload` needed.

### Quick summary

- Configure per-entry drop rules with independent rolls, stack ranges, and Looting bonuses.
- Restrict individual entries to a specific mob ID or entity-type tag (such as `minecraft:drowned`).
- Use any vanilla or modded item ID, with SNBT on `1.20.1` and vanilla item components on `1.21.1`.
- Cap total extra drops per kill, require player kills, or strip natural vanilla rotten flesh.

---

## Features

### Custom drop tables

- Each entry in `extraDrops` rolls independently on every qualifying kill.
- Oversized rolls split into legal item stacks, and unstackable items (such as potions) drop as separate stacks.
- `maxExtraDropsPerKill` (default `1`) caps how many successful rolls drop per kill. When more entries succeed than the cap allows, the mod picks randomly among the winning rolls. Setting it to `0` removes the cap.

### Item data and Looting

- Forge `1.20.1` supports SNBT item tags (`{Potion:"minecraft:healing"}`).
- NeoForge `1.21.1` supports vanilla item components (`[potion_contents="minecraft:healing"]`) as well as custom SNBT data.
- `lootingChanceBonus` adds a flat chance bonus per Looting level on the kill (`0.01` adds +1% per level), including Looting on projectile weapons when available.

### Mob filtering and player kills

- The `[filter]` section accepts zombie-family mob IDs or entity-type tags, including vanilla zombies, zoglins, and modded `Zombie` subclasses. Non-zombie mobs are rejected.
- `requirePlayerKill` limits extra drops to kills with vanilla player kill credit, which includes tamed pets, Fire Aspect, Flame, knockback, and fall-damage finishers.
- Custom drops respect `/gamerule doMobLoot false` and spawn with normal vanilla pickup delay.

### Rotten flesh control and hot reload

- `disableVanillaRottenFlesh` removes natural vanilla rotten flesh drops from zombie-family kills, even for zombie mobs not listed in `entities`.
- Because the default `extraDrops` list also includes a `minecraft:rotten_flesh` entry, remove that entry too if you want zombies to drop no rotten flesh at all.
- Editing and saving `zombie_custom_drops-common.toml` reloads the drop table automatically.

---

## Configuration

Config file location: `.minecraft/config/zombie_custom_drops-common.toml` (generated on first launch).

### `[drops]`

| Key | Default | Description |
| --- | --- | --- |
| `extraDrops` | 11 entries | Drop rules in `"[entity=]item[itemdata];chance;min;max"` format. |
| `maxExtraDropsPerKill` | `1` | Maximum winning entries dropped per kill (`0` = unlimited). |
| `lootingChanceBonus` | `0.01` | Extra drop chance added per Looting level (`0.01` = +1%). |
| `disableVanillaRottenFlesh` | `false` | Remove natural vanilla rotten flesh drops from zombie-family kills. |

### `[filter]`

| Key | Default | Description |
| --- | --- | --- |
| `entities` | 5 vanilla zombies | Zombie-family mob IDs or `#namespace:entity_type_tag` entries that roll extra drops. |
| `requirePlayerKill` | `false` | Only roll custom drops when a player (or tamed pet) has kill credit. |
| `debugLog` | `false` | Log each rolled drop to the console. |

### Entry format

```text
[entity=]item[itemdata];chance[;min[;max]]
```

| Field | Type | Example | Notes |
| --- | --- | --- | --- |
| `entity` | `mod:mob` or `#tag` | `minecraft:drowned=` | Optional prefix. Restricts the rule to that mob or tag. |
| `item` | `mod:item` | `tacz:ammo` | Any registered vanilla or modded item ID. |
| `itemdata` | SNBT or components | `{Potion:"minecraft:healing"}` | Optional. Use `{...}` on `1.20.1` or `[...]` on `1.21.1`. |
| `chance` | `0.0` to `1.0` | `0.08` | Drop probability per kill (`0.08` = 8%). |
| `min` / `max` | int | `4;12` | Stack size range. Omit both to default to `1`. |

Version-specific item data examples:

```toml
# Forge 1.20.1 (SNBT)
"minecraft:zombie=minecraft:potion{Potion:\"minecraft:healing\"};0.02"

# NeoForge 1.21.1 (vanilla item components)
"minecraft:zombie=minecraft:potion[potion_contents=\"minecraft:healing\"];0.02"
```

Default config:

```toml
[drops]
extraDrops = [
    "minecraft:rotten_flesh;0.35;1;2",
    "minecraft:bone;0.20;1;2",
    "minecraft:coal;0.15;1;2",
    "minecraft:carrot;0.10;1;2",
    "minecraft:potato;0.10;1;2",
    "minecraft:iron_ingot;0.08;1;1",
    "minecraft:phantom_membrane;0.05;1;1",
    "minecraft:ender_pearl;0.04;1;1",
    "minecraft:blaze_rod;0.03;1;1",
    "minecraft:drowned=minecraft:copper_ingot;0.30;1;3",
    "tacz:ammo;0.05;4;12"
]
maxExtraDropsPerKill = 1
lootingChanceBonus = 0.01
disableVanillaRottenFlesh = false

[filter]
entities = [
    "minecraft:zombie",
    "minecraft:husk",
    "minecraft:drowned",
    "minecraft:zombie_villager",
    "minecraft:zombified_piglin"
]
requirePlayerKill = false
debugLog = false
```

---

## Versions

This project uses [Stonecutter](https://stonecutter.kikugie.dev) with one shared `src/` tree and per-version properties under `versions/`.

| Node | Minecraft | Loader | Java | Output jar |
| --- | --- | --- | --- | --- |
| `1.20.1` | 1.20.1 | Forge 47.4.0+ | 17 | `zombie_custom_drops-1.20.1-1.2.0.jar` |
| `1.21.1` | 1.21.1 | NeoForge 21.1+ | 21 | `zombie_custom_drops-1.21.1-1.2.0.jar` |

### Building and testing

```powershell
# Build and test all version nodes
.\gradlew.bat build

# Build a single version node
.\gradlew.bat :1.20.1:build
.\gradlew.bat :1.21.1:build
```

Built jars are written to `versions/<node>/build/libs/`.

---

## License

MIT. See [LICENSE](LICENSE).
