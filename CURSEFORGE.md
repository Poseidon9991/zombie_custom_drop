![Zombie Custom Drops Banner](https://raw.githubusercontent.com/Poseidon9991/zombie_custom_drop/main/docs/banner.jpg)

![Supported on Forge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/forge_vector.svg)
![Supported on NeoForge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/neoforge_vector.svg)

---

## Overview

**Zombie Custom Drops** lets you control extra item drops for zombie-family mobs in `config/zombie_custom_drops-common.toml`. For each entry, you can set the item, an optional mob or tag filter, optional item data, the drop chance, and the stack size range.

> **Server-side only:** Clients do not need Zombie Custom Drops installed to join a server running it. Config edits apply as soon as you save the file, with no `/reload` required.

---

## Features

### Custom Drop Tables

- Each rule in `extraDrops` rolls independently on every qualifying kill.
- Oversized rolls split into legal item stacks, and unstackable items (such as potions) drop as separate stacks.
- `maxExtraDropsPerKill` (default `1`) caps how many winning entries drop per kill. Setting it to `0` removes the cap.

### Item Data and Looting

- Forge `1.20.1` supports SNBT item tags (`{Potion:"minecraft:healing"}`).
- NeoForge `1.21.1` supports vanilla item components (`[potion_contents="minecraft:healing"]`) as well as custom SNBT data.
- `lootingChanceBonus` increases every entry's drop chance per Looting level (`0.01` adds +1% per level), including Looting on projectile weapons when available.

### Mob Filtering and Player Kills

- Restrict the mod to specific zombie-family mob IDs or entity-type tags under `[filter]`, or prefix individual entries (such as `minecraft:drowned=minecraft:copper_ingot;0.30;1;3`) so only that mob drops them.
- `requirePlayerKill` restricts extra drops to kills with vanilla player kill credit, including tamed pets, Fire Aspect, Flame, knockback, and fall-damage finishers.
- Custom drops respect `/gamerule doMobLoot false` and spawn with normal vanilla pickup delay.

### Rotten Flesh Control

- `disableVanillaRottenFlesh` removes natural vanilla rotten flesh drops from zombie-family kills.
- Because the default `extraDrops` list also includes a `minecraft:rotten_flesh` rule, remove that line too if you want zombies to drop no rotten flesh at all.

---

## Configuration

Edit `config/zombie_custom_drops-common.toml` using `[entity=]item[itemdata];chance;min;max`:

```toml
# Forge 1.20.1 (SNBT)
"minecraft:zombie=minecraft:potion{Potion:\"minecraft:healing\"};0.02"

# NeoForge 1.21.1 (vanilla item components)
"minecraft:zombie=minecraft:potion[potion_contents=\"minecraft:healing\"];0.02"
```

Common options:

- `extraDrops`: list of drop rules (supports any vanilla or modded item ID, such as `tacz:ammo;0.05;4;12`).
- `maxExtraDropsPerKill`: max extra items dropped per kill (`0` = unlimited).
- `lootingChanceBonus`: extra drop chance per Looting level (`0.01` = +1%).
- `disableVanillaRottenFlesh`: remove natural vanilla rotten flesh drops from zombie-family mobs.
- `entities`: zombie-family mob IDs or `#namespace:entity_type_tag` entries that roll extra drops.
- `requirePlayerKill`: require player (or tamed pet) kill credit for extra drops.

---

## Versions

- **Forge:** 1.20.1
- **NeoForge:** 1.21.1

---

## FAQ

**Do players need to install Zombie Custom Drops to join my server?**
No. It runs server-side only, so vanilla clients can join without installing anything. Singleplayer works out of the box too.

**Can I add modded items like TaCZ ammo or custom currency?**
Yes. Any registered `namespace:item` ID works in `extraDrops`.

**How do I stop zombies from dropping rotten flesh?**
Set `disableVanillaRottenFlesh = true` in `config/zombie_custom_drops-common.toml`, and remove `"minecraft:rotten_flesh;0.35;1;2"` from `extraDrops`.

**Does it affect creepers, skeletons, or other non-zombie mobs?**
No. Only vanilla zombies, zoglins, and modded `Zombie` subclasses are allowed; non-zombie entries in `entities` are rejected.

**Do I need to restart the server after editing the config?**
No. Saving `config/zombie_custom_drops-common.toml` reloads the config automatically.
