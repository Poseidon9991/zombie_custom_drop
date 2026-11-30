<div align="center">

![Zombie Custom Drops](docs/banner.png)

# Zombie Custom Drops

**Configurable extra item drops for zombie-family mobs — item, chance, and stack size per entry.**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1%20%7C%201.21.1-62b47a?style=flat-square&logo=minecraft)](https://www.minecraft.net)
[![Forge](https://img.shields.io/badge/Forge%20%2B%20NeoForge-supported-DFA86A?style=flat-square)](https://files.minecraftforge.net)
[![Java](https://img.shields.io/badge/Java-17%20%7C%2021-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

</div>

---

Stock "zombies drop more loot" mods give you whatever the author hardcoded.
**Zombie Custom Drops** hands you the config: pick **which items**, set the
**drop chance**, choose the **stack range** — per entry, hot-reloaded, works
with vanilla and modded items alike.

## Features

- **Per-entry drop rules** — `item;chance;min;max`, each entry rolls independently
- **Per-entity tables** — prefix an entry with a mob id or tag (`drowned=...`) so only that mob drops it
- **Item data support** — 1.20.1 uses SNBT; 1.21.1 uses vanilla item components plus custom SNBT
- **Looting scaling** — optional `lootingChanceBonus` raises every roll per Looting level on the kill
- **Per-kill cap** — all entries roll; the winners are drawn from a hat, `maxExtraDropsPerKill` (default `1`) decides how many actually drop
- **Rotten-flesh control** — optional `disableVanillaRottenFlesh` removes natural vanilla flesh drops
- **Zombie family only** — vanilla zombies, zoglins, and modded `Zombie` subclasses; other mobs never roll drops
- **Modded items welcome** — any `namespace:item` id, including TaCZ ammo, mod currency, quest items
- **Entity-type tags** — any entity-type tag present in your Minecraft/loader version
- **Player-kill option** — gate drops behind player kills to keep mob farms honest (pet kills count too)
- **Hot reload** — `/reload`-free: config changes apply on file save
- **Zero dependencies** — one jar per loader (Forge 1.20.1 + NeoForge 1.21.1)

## Configuration

`config/zombie_custom_drops-common.toml` (created on first launch):

```toml
[drops]
# Each entry rolls independently: "[entity=]item[itemdata];chance;min;max"
#   entity   = optional mob id or #tag restricting this entry
#   itemdata = optional {snbt} (1.20.1) or [components] (1.21.1)
#   chance   = 0.0-1.0   (0.15 = 15% chance)
#   min/max  = optional stack-size range, defaults to 1
extraDrops = [
    "minecraft:rotten_flesh;0.35;1;2",    # common junk
    "minecraft:bone;0.20;1;2",
    "minecraft:coal;0.15;1;2",
    "minecraft:carrot;0.10;1;2",
    "minecraft:potato;0.10;1;2",
    "minecraft:iron_ingot;0.08;1;1",
    "minecraft:phantom_membrane;0.05;1;1",# uncommon
    "minecraft:ender_pearl;0.04;1;1",     # rare
    "minecraft:blaze_rod;0.03;1;1",       # rarest
    "minecraft:drowned=minecraft:copper_ingot;0.30;1;3",  # drowned-only drop
    "tacz:ammo;0.05;4;12"                                    # modded items work too
]
# Winners are drawn from all successful rolls; this caps how many drop (0 = unlimited)
maxExtraDropsPerKill = 1
# Extra chance per Looting level on the kill (0.01 = +1% per level)
lootingChanceBonus = 0.01
# true = remove natural vanilla rotten flesh before custom drops are added
disableVanillaRottenFlesh = false

[filter]
# Entities that roll extra drops. Plain ids or #namespace:entity_type_tag.
# Locked to the zombie family — creeper/skeleton/etc. entries are refused.
entities = [
    "minecraft:zombie",
    "minecraft:husk",
    "minecraft:drowned",
    "minecraft:zombie_villager",
    "minecraft:zombified_piglin"
]
# true = drops only when a player (or their pet) lands the kill
requirePlayerKill = false
# true = log each rolled drop to console
debugLog = false
```

`disableVanillaRottenFlesh` only removes natural vanilla drops and applies to
zombie-family mobs even when they are not in the custom-drop entity filter. The
default `extraDrops` table also contains a custom rotten-flesh rule; remove that
rule too if zombies should never drop flesh.

### Entry format

| Field   | Type          | Example                                        | Notes                                    |
|---------|---------------|------------------------------------------------|------------------------------------------|
| entity  | `mod:mob` or `#tag` | `minecraft:drowned=`                       | Optional prefix — entry only fires for that mob |
| item    | `mod:item`    | `tacz:ammo`                                    | Any registered item — modded included    |
| itemdata | SNBT/components | `{Potion:"minecraft:healing"}` or `[potion_contents="minecraft:healing"]` | Optional item data |
| chance  | `0.0`–`1.0`   | `0.08` (8%)                                    | Rolled independently per kill            |
| min/max | int           | `4;12`                                         | Stack range; omit both to default to 1   |

Version-specific item data examples:

```toml
# Forge 1.20.1 — SNBT
"minecraft:zombie=minecraft:potion{Potion:\"minecraft:healing\"};0.02"

# NeoForge 1.21.1 — vanilla item components
"minecraft:zombie=minecraft:potion[potion_contents=\"minecraft:healing\"];0.02"
```

## Build

Multi-version via [Stonecutter](https://stonecutter.kikugie.dev) — one shared
source tree, per-loader jars generated through `//?` comment markers:

```
gradlew build            # builds every version node
gradlew :1.20.1:build    # Forge 1.20.1 only
gradlew :1.21.1:build    # NeoForge 1.21.1 only
```

Jars land in `versions/<node>/build/libs/`:

| Node       | Jar                                     | Loader   |
|------------|------------------------------------------|----------|
| `1.20.1`   | `zombie_custom_drops-1.20.1-1.1.1.jar`   | Forge    |
| `1.21.1`   | `zombie_custom_drops-1.21.1-1.0.0.jar`   | NeoForge |

`src/` holds the shared code; `versions/<node>/gradle.properties` pins each
target's Minecraft/loader versions. Loader-specific lines use Stonecutter
`//? if >=1.21` markers — the generated variant lives under
`versions/<node>/build/generated/stonecutter/`.

## Requirements

|           | Forge node   | NeoForge node |
|-----------|--------------|---------------|
| Minecraft | 1.20.1       | 1.21.1        |
| Loader    | Forge 47.4.0+| NeoForge 21.1+|
| Java      | 17           | 21            |

## License

MIT — see [LICENSE](LICENSE).
