package com.poseidon.zombiecustomdrops.config;   // package: config subtree

import com.poseidon.zombiecustomdrops.ZombieCustomDrops;                    // main class - used for the logger's mod-id tag
import net.minecraft.core.registries.BuiltInRegistries;                     // vanilla registry access (ITEM, ENTITY_TYPE lookup)
import net.minecraft.core.registries.Registries;                            // registry key constants (needed to build TagKeys)
import net.minecraft.resources.ResourceLocation;                            // "namespace:path" id parser
import net.minecraft.nbt.CompoundTag;                                        // parsed NBT payload carried by a drop entry
import net.minecraft.nbt.TagParser;                                          // vanilla SNBT ("{key:value}") text parser
import net.minecraft.tags.TagKey;                                           // a #tag reference for entity types
import net.minecraft.world.entity.Entity;                                   // live entity used for zombie-family class checks
import net.minecraft.world.entity.EntityType;                               // entity types (zombie, husk, ...)
import net.minecraft.world.entity.monster.Zombie;                           // vanilla + most modded zombie classes
import net.minecraft.world.entity.monster.Zoglin;                           // zoglin is in the zombie family but not a Zombie subclass
import net.minecraft.world.item.Item;                                       // item types from the item registry
import net.minecraft.world.item.Items;                                      // vanilla item constants (AIR validation)
import org.apache.logging.log4j.LogManager;                                 // Log4j logger factory
import org.apache.logging.log4j.Logger;                                     // logger interface for console output

import java.util.ArrayList;                                                 // mutable list used while parsing
import java.util.HashSet;                                                   // mutable set used while resolving entity ids
import java.util.List;                                                      // list type for drop entries + tags
import java.util.Set;                                                       // set type for the resolved entity filter
import java.util.function.Supplier;                                         // ConfigValue implements Supplier on both loaders

public final class ZcdConfig {                                              // utility class - static spec + compiled snapshot, no instances

    private static final Logger LOGGER = LogManager.getLogger(ZombieCustomDrops.MODID);   // console logger tagged with the mod id

    // The config spec class differs per loader but shares an API:
    // Forge = ForgeConfigSpec, NeoForge = ModConfigSpec. SPEC keeps its real
    // type via a Stonecutter branch; the value keys are typed Supplier<> -
    // both ConfigValue implementations satisfy it, so no markers needed there.
    //? if >=1.21 {
    /*public static final net.neoforged.neoforge.common.ModConfigSpec SPEC;    // NeoForge: the frozen spec registered on the ModContainer
    *///?} else {
    public static final net.minecraftforge.common.ForgeConfigSpec SPEC;      // Forge: the frozen spec handed to registerConfig()
    //?}

    /**
     * Extra drop rules. Format: "[entity=]item[{nbt}];chance;min;max"
     * chance is 0.0-1.0 (0.15 = 15%), min/max are stack counts (both optional,
     * default 1). Examples:
     * "minecraft:iron_ingot;0.1;1;2"
     * "minecraft:drowned=minecraft:copper_ingot;0.3;1;3"
     */
    public static final Supplier<List<? extends String>> EXTRA_DROPS;        // raw TOML string list - parsed in rebuild()

    /**
     * Entities that roll extra drops. Plain ids or #namespace:tag form.
     */
    public static final Supplier<List<? extends String>> ENTITY_FILTER;      // raw TOML string list - ids or #tags

    /** Only roll drops when the killing entity is a player. */
    public static final Supplier<Boolean> REQUIRE_PLAYER_KILL;               // TOML boolean: gate drops behind player kills

    /** Log every rolled drop to the console. */
    public static final Supplier<Boolean> DEBUG_LOG;                         // TOML boolean: log each successful roll

    /** Chance bonus added per Looting enchant level on the kill weapon. */
    public static final Supplier<Double> LOOTING_BONUS;                      // TOML double: +chance per Looting level

    /** Hard cap on extra drop stacks per single kill (0 = unlimited). */
    public static final Supplier<Integer> MAX_DROPS_PER_KILL;                // TOML int: stop rolling after N successes

    /** Remove vanilla rotten flesh drops before custom drops are added. */
    public static final Supplier<Boolean> DISABLE_VANILLA_ROTTEN_FLESH;      // TOML boolean: suppress natural rotten flesh

    static {                                                                // static block - defines every config key before register()
        //? if >=1.21 {
        /*var b = new net.neoforged.neoforge.common.ModConfigSpec.Builder();   // NeoForge spec builder (same fluent API)
        *///?} else {
        var b = new net.minecraftforge.common.ForgeConfigSpec.Builder();      // Forge spec builder
        //?}

        b.comment("Zombie Custom Drops configuration",                      // header comment written into the TOML file
                "Each entry in extraDrops rolls independently on every matching kill.",
                "Format: \"[entity=]item[{snbt}];chance;min;max\" (1.20.1) or \"[entity=]item[components];chance;min;max\" (1.21.1)",
                "  entity : optional mob id or #tag restricting the entry (\"minecraft:drowned=...\")",
                "  data   : optional SNBT (1.20.1) or vanilla item components (1.21.1)",
                "  chance : 0.0-1.0 (0.15 = 15% chance)",
                "  min/max: optional stack-size range, defaults to 1")
         .push("drops");                                                    // open the [drops] TOML section

        EXTRA_DROPS = b.defineListAllowEmpty("extraDrops",                  // key "extraDrops" inside [drops] - empty list allowed
                List.of(                                                    // default entries shipped with the mod - chances scale with rarity
                        "minecraft:rotten_flesh;0.35;1;2",                  // junk/common: 35% of 1-2 rotten flesh
                        "minecraft:bone;0.20;1;2",                          // common: 20% of 1-2 bones
                        "minecraft:coal;0.15;1;2",                          // common fuel: 15% of 1-2 coal
                        "minecraft:carrot;0.10;1;2",                        // food drop: 10% of 1-2 carrots
                        "minecraft:potato;0.10;1;2",                        // food drop: 10% of 1-2 potatoes
                        "minecraft:iron_ingot;0.08;1;1",                    // useful: 8% of 1 iron ingot
                        "minecraft:phantom_membrane;0.05;1;1",              // uncommon (elytra repair): 5% of 1
                        "minecraft:ender_pearl;0.04;1;1",                   // rare (teleport resource): 4% of 1
                        "minecraft:blaze_rod;0.03;1;1",                     // rarest (nether loot in the overworld): 3% of 1
                        "minecraft:drowned=minecraft:copper_ingot;0.30;1;3" // per-entity example: drowned only, 30% of 1-3 copper
                ),
                o -> o instanceof String);                                  // validator: every element must be a string

        MAX_DROPS_PER_KILL = b.comment("Extra item types per kill are drawn from all successful rolls; this caps how many actually drop (0 = unlimited).")
                .defineInRange("maxExtraDropsPerKill", 1, 0, 64);           // default 1: vanilla drops + at most one extra item type

        DISABLE_VANILLA_ROTTEN_FLESH = b.comment("Remove natural vanilla rotten flesh drops before custom drops are added. Custom rotten_flesh entries can still drop.")
                .define("disableVanillaRottenFlesh", false);                // default false - preserve vanilla loot unless requested

        LOOTING_BONUS = b.comment("Chance bonus per Looting enchant level on the kill (0.01 = +1% per level).")
                .defineInRange("lootingChanceBonus", 0.01D, 0.0D, 1.0D);    // default +1%/level - vanilla rare-drop feel

        b.pop();                                                            // close the [drops] section

        b.comment("Which entities get extra drops.",                        // header comment for the filter section
                "Plain entity ids (\"minecraft:zombie\") or entity-type tags (\"#your_namespace:your_tag\").",
                "Only Zombie subclasses and zoglins can roll drops at runtime.")
         .push("filter");                                                   // open the [filter] TOML section

        ENTITY_FILTER = b.defineListAllowEmpty("entities",                  // key "entities" inside [filter]
                List.of(                                                    // default targets: the whole zombie family
                        "minecraft:zombie",
                        "minecraft:husk",
                        "minecraft:drowned",
                        "minecraft:zombie_villager",
                        "minecraft:zombified_piglin"
                ),
                o -> o instanceof String);                                  // validator: strings only

        REQUIRE_PLAYER_KILL = b.comment("If true, extra drops only roll when a player lands the kill.")
                .define("requirePlayerKill", false);                        // default false - farms work out of the box

        DEBUG_LOG = b.comment("Log every rolled extra drop (item, count, entity).")
                .define("debugLog", false);                                 // default false - silent unless enabled

        b.pop();                                                            // close the [filter] section
        SPEC = b.build();                                                   // freeze the builder into the immutable spec
    }

    /** One compiled drop rule: resolved item + optional NBT + optional entity restriction + roll params. */
    public record DropEntry(Item item, CompoundTag tag, String componentSpec,
                            EntityType<?> onlyEntity, TagKey<EntityType<?>> onlyTag,
                            float chance, int min, int max) {
        public boolean appliesTo(EntityType<?> type) {                      // does this rule fire for the mob that died?
            if (onlyEntity != null) return onlyEntity == type;              // exact mob restriction -> strict type match
            if (onlyTag != null) return type.is(onlyTag);                   // tag restriction -> membership test
            return true;                                                    // no restriction -> any target entity rolls it
        }
    }

    /** Runtime zombie-family scope: vanilla/modded Zombie subclasses plus zoglins may roll drops. */

    private static volatile List<DropEntry> entries = List.of();            // compiled drop rules - volatile so a reload swap is atomic
    private static volatile Set<EntityType<?>> entitySet = Set.of();        // resolved plain entity ids - volatile for the same reason
    private static volatile List<TagKey<EntityType<?>>> entityTags = List.of();  // resolved #tag filters - volatile likewise

    public static void rebuild() {                                          // re-parse the TOML into compiled objects (on load + every save)
        List<DropEntry> parsed = new ArrayList<>();                         // fresh mutable list for this parse pass
        for (String line : EXTRA_DROPS.get()) {                             // walk every raw "item;chance;min;max" string
            DropEntry e = parse(line);                                      // parse one line -> DropEntry or null on bad input
            if (e != null) parsed.add(e);                                   // keep only entries that parsed cleanly
        }
        entries = List.copyOf(parsed);                                      // swap in the immutable snapshot - readers never see a half-built list

        Set<EntityType<?>> set = new HashSet<>();                           // fresh set for resolved entity types
        List<TagKey<EntityType<?>>> tags = new ArrayList<>();               // fresh list for tag filters
        for (String raw : ENTITY_FILTER.get()) {                            // walk every raw filter string
            String s = raw.trim();                                          // strip stray whitespace
            if (s.startsWith("#")) {                                        // "#namespace:path" -> entity-type tag filter
                ResourceLocation rl = ResourceLocation.tryParse(s.substring(1));  // parse the id after the '#'
                if (rl != null) {
                    tags.add(TagKey.create(Registries.ENTITY_TYPE, rl));    // build a TagKey into the ENTITY_TYPE registry
                } else {
                    LOGGER.warn("[zombie_custom_drops] bad entity tag '{}'", s);  // malformed tag id -> warn + skip
                }
                continue;                                                   // tag handled - next entry
            }
            ResourceLocation rl = ResourceLocation.tryParse(s);             // plain "namespace:path" entity id
            EntityType<?> type = rl == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(rl).orElse(null);  // resolve via the entity registry (absent mod ids -> empty)
            if (type == null) {
                LOGGER.warn("[zombie_custom_drops] unknown entity '{}'", s);      // unknown/bad id -> warn + skip
            } else {
                set.add(type);                                              // resolved entity -> filter set; runtime class check keeps non-zombies out
            }
        }
        entitySet = Set.copyOf(set);                                        // swap in the immutable entity set
        entityTags = List.copyOf(tags);                                     // swap in the immutable tag list

        LOGGER.info("[zombie_custom_drops] {} drop rules, {} entity types, {} tags loaded",
                entries.size(), entitySet.size(), entityTags.size());       // summary line - confirms the reload worked
    }

    private static DropEntry parse(String line) {                           // parse one "[entity=]item[{nbt}];chance;min;max" string
        String trimmed = line.trim();                                       // strip stray whitespace once
        int firstSep = DropSyntax.indexOfTopLevel(trimmed, ';');            // head = item spec, tail = roll numbers; ignores separators inside NBT/components
        if (firstSep < 0) {                                                 // no chance field at all -> malformed
            LOGGER.warn("[zombie_custom_drops] bad drop entry '{}' (expected item;chance;min;max)", line);
            return null;
        }
        String head = trimmed.substring(0, firstSep).trim();                // "[entity=]item[{nbt}|components]"
        String tail = trimmed.substring(firstSep + 1);                      // "chance[;min;max]"
        DropSyntax.Roll roll = DropSyntax.parseRoll(tail);                  // numeric roll fields, already clamped
        if (roll == null) {
            LOGGER.warn("[zombie_custom_drops] bad numbers in '{}'", line);
            return null;
        }

        EntityType<?> onlyEntity = null;                                    // optional exact-mob restriction
        TagKey<EntityType<?>> onlyTag = null;                               // optional #tag restriction
        int eq = head.indexOf('=');                                         // "entity=item..." prefix marker
        if (eq >= 0) {                                                      // per-entity table syntax present
            String ent = head.substring(0, eq).trim();                      // left side: id or #tag
            head = head.substring(eq + 1).trim();                           // right side continues as the item spec
            if (ent.startsWith("#")) {                                      // "#namespace:tag=..." form
                ResourceLocation tagRl = ResourceLocation.tryParse(ent.substring(1));  // parse the tag id
                if (tagRl != null) {
                    onlyTag = TagKey.create(Registries.ENTITY_TYPE, tagRl);  // resolve to an entity-type TagKey
                } else {
                    LOGGER.warn("[zombie_custom_drops] bad entity tag in '{}'", line);  // malformed tag -> skip entry
                    return null;
                }
            } else {
                ResourceLocation entRl = ResourceLocation.tryParse(ent);    // plain "namespace:mob=..." form
                onlyEntity = entRl == null ? null
                        : BuiltInRegistries.ENTITY_TYPE.getOptional(entRl).orElse(null);  // resolve via entity registry
                if (onlyEntity == null) {
                    LOGGER.warn("[zombie_custom_drops] unknown entity in '{}'", line);   // unknown mob -> skip entry
                    return null;
                }
                // Runtime class checks keep non-zombie entities from firing even if their id is configured here.
            }
        }

        CompoundTag tag = null;                                             // optional NBT payload for the stack
        String componentSpec = null;                                        // optional 1.21+ item spec including [components]
        int brace = head.indexOf('{');                                      // "item{snbt}" marker
        int bracket = head.indexOf('[');                                    // 1.21+ "item[components]" marker
        if (bracket >= 0 && (brace < 0 || bracket < brace)) {               // component syntax starts before any NBT brace
            String spec = head.trim();                                      // ItemParser expects the item id plus its [components]
            head = head.substring(0, bracket).trim();                       // the bare item id remains
            if (!spec.endsWith("]")) {                                      // unclosed component list -> malformed
                LOGGER.warn("[zombie_custom_drops] unclosed components in '{}'", line);
                return null;
            }
            //? if >=1.21 {
            /*componentSpec = spec;                                          // parsed against the live registry access when the item drops
            *///?} else {
            LOGGER.warn("[zombie_custom_drops] item components in '{}' need Minecraft 1.21+; use NBT on 1.20.1", line);
            return null;
            //?}
        } else if (brace >= 0) {                                            // NBT suffix present
            String snbt = head.substring(brace).trim();                     // everything from '{' is the tag text
            head = head.substring(0, brace).trim();                         // the bare item id remains
            if (!snbt.endsWith("}")) {                                      // unclosed NBT -> malformed
                LOGGER.warn("[zombie_custom_drops] unclosed NBT in '{}'", line);
                return null;
            }
            try {
                tag = TagParser.parseTag(snbt);                             // vanilla SNBT parser -> CompoundTag
            } catch (Exception ex) {                                        // any syntax error -> warn + skip
                LOGGER.warn("[zombie_custom_drops] bad NBT in '{}' ({})", line, ex.getMessage());
                return null;
            }
        }

        ResourceLocation rl = ResourceLocation.tryParse(head);              // parse the item id
        Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);  // resolve it (modded items work too)
        if (item == null) {
            LOGGER.warn("[zombie_custom_drops] unknown item '{}'", head);   // unresolvable item id -> warn + skip
            return null;
        }
        if (item == Items.AIR) {
            LOGGER.warn("[zombie_custom_drops] air cannot be dropped in '{}'", line);
            return null;
        }
        return new DropEntry(item, tag, componentSpec, onlyEntity, onlyTag, roll.chance(), roll.min(), roll.max());  // the compiled rule
    }

    public static List<DropEntry> entries() {                               // accessor: the current compiled drop rules
        return entries;
    }

    public static boolean isZombieFamily(Entity entity) {                   // is this live entity in the supported zombie family?
        return entity instanceof Zombie || entity instanceof Zoglin;        // vanilla/modded zombie classes plus zoglins
    }

    public static boolean isTarget(Entity entity) {                         // does this live entity get extra drops?
        if (!isZombieFamily(entity)) return false;                          // runtime class guard before configured filters
        EntityType<?> type = entity.getType();                              // registry type used by the configured filter
        if (entitySet.contains(type)) return true;                          // O(1) plain-id hit
        for (TagKey<EntityType<?>> tag : entityTags) {                      // otherwise check each configured tag
            if (type.is(tag)) return true;                                  // entity is a member of the tag -> target
        }
        return false;                                                       // not in set or any tag -> skip
    }

    public static boolean debug() {                                         // accessor: is debugLog currently on?
        return DEBUG_LOG.get();
    }

    public static double lootingBonus() {                                   // accessor: chance bonus per Looting level
        return LOOTING_BONUS.get();
    }

    public static int maxDropsPerKill() {                                   // accessor: extra-drop cap per kill (0 = unlimited)
        return MAX_DROPS_PER_KILL.get();
    }

    private ZcdConfig() {}                                                  // private ctor - utility class, no instances
}
