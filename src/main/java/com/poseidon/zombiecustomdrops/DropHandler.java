package com.poseidon.zombiecustomdrops;   // package: root mod package

import com.poseidon.zombiecustomdrops.config.ZcdConfig;                    // config: entries(), isTarget(), kill gates, looting/cap, debug()
import net.minecraft.world.damagesource.DamageSource;                        // damage source wrapper - resolves who landed the kill
import net.minecraft.world.entity.Entity;                                    // base entity type for the killer lookup
import net.minecraft.world.entity.OwnableEntity;                             // tamed/pet entities that expose getOwner()
import net.minecraft.world.entity.item.ItemEntity;                          // the in-world item drop entity we add to the drop list
import net.minecraft.world.entity.player.Player;                            // used for the requirePlayerKill check (killer must be a player)
import net.minecraft.world.item.ItemStack;                                  // stack of items carried by an ItemEntity
import net.minecraft.world.item.Items;                                      // vanilla item constants for natural-drop filtering
import net.minecraft.world.level.GameRules;                                 // doMobLoot gamerule check
import net.minecraft.util.RandomSource;                                     // per-entity random source for chance + count rolls
//? if >=1.21 {
/*import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;          // NeoForge: same event, new package
import net.neoforged.bus.api.SubscribeEvent;                                 // NeoForge's relocated eventbus annotation
import net.minecraft.core.component.DataComponents;                          // 1.20.5+: item data lives in typed components
import net.minecraft.world.item.component.CustomData;                        // component wrapper that holds arbitrary item NBT
import net.minecraft.world.item.enchantment.Enchantments;                    // datapacked vanilla enchantment keys (looting)
import net.minecraft.core.registries.Registries;                             // registry key constants (enchantment registry)
import net.minecraft.world.entity.LivingEntity;                              // the killer who may be wielding a Looting weapon
import net.minecraft.commands.arguments.item.ItemParser;                     // vanilla parser for item[components] syntax
import com.mojang.brigadier.StringReader;                                    // text cursor required by ItemParser
import com.mojang.brigadier.exceptions.CommandSyntaxException;               // malformed component syntax error type
*///?} else {
import net.minecraftforge.event.entity.living.LivingDropsEvent;             // Forge event fired when a living entity dies and drops loot
import net.minecraftforge.eventbus.api.SubscribeEvent;                      // annotation that marks a method as an event handler
//?}
import java.util.ArrayList;                                                  // winner list while picking capped drops
import java.util.List;                                                       // list type for the winner pick
import org.apache.logging.log4j.LogManager;                                 // Log4j logger factory
import org.apache.logging.log4j.Logger;                                     // logger interface for console output

public final class DropHandler {                                            // utility class - all static, never instantiated

    private static final Logger LOGGER = LogManager.getLogger(ZombieCustomDrops.MODID);   // console logger tagged with the mod id

    @SubscribeEvent                                                         // Forge calls this for every LivingDropsEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        var entity = event.getEntity();                                     // the entity that just died
        if (entity.level().isClientSide) return;                            // drop logic is server-only; client insertion would ghost items
        if (!entity.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;  // respect the vanilla mob-loot gamerule
        if (!ZcdConfig.isZombieFamily(entity)) return;                      // this mod only changes zombie-family drops
        if (ZcdConfig.DISABLE_VANILLA_ROTTEN_FLESH.get()) {                 // natural-flesh suppression enabled?
            event.getDrops().removeIf(drop -> drop.getItem().getItem() == Items.ROTTEN_FLESH);  // remove existing vanilla flesh before adding custom drops
        }
        if (!ZcdConfig.isTarget(entity)) return;                            // entity type not in the filter list/tags -> no extra drops
        if (ZcdConfig.REQUIRE_PLAYER_KILL.get()                             // kill-gating option enabled?
                && !isPlayerKill(event)) return;                            // ...and no player (or their pet) earned it -> skip (stops mob-farm loot)

        RandomSource rng = entity.getRandom();                              // the dead entity's own random source
        //? if >=1.21 {
        /*int lootingLevel = lootingLevelOf(event.getSource());             // NeoForge: event has no looting field - read it off the weapon
        *///?} else {
        int lootingLevel = event.getLootingLevel();                         // Forge: looting level rides along on the drop event
        //?}
        double lootingBoost = lootingLevel * ZcdConfig.lootingBonus();  // +chance per Looting level on the kill
        int cap = ZcdConfig.maxDropsPerKill();                              // per-kill extra-drop cap (0 = unlimited)

        List<ZcdConfig.DropEntry> winners = new ArrayList<>();              // entries that passed their roll this kill
        for (ZcdConfig.DropEntry drop : ZcdConfig.entries()) {              // each configured rule rolls independently
            if (!drop.appliesTo(entity.getType())) continue;                // per-entity restriction mismatch -> skip entry
            float chance = (float) Math.min(1.0D, drop.chance() + lootingBoost);  // Looting can raise, never above 100%
            if (rng.nextFloat() < chance) winners.add(drop);                // chance passed -> candidate for this kill
        }

        int picks = cap > 0 ? Math.min(cap, winners.size()) : winners.size();  // how many winners actually drop
        while (winners.size() > picks) {                                    // too many winners for the cap?
            winners.remove(rng.nextInt(winners.size()));                    // discard random losers - keeps rare entries fair
        }

        for (ZcdConfig.DropEntry drop : winners) {                          // spawn every surviving winner
            int count = drop.min();                                         // stack size starts at min
            if (drop.max() > drop.min()) {                                  // a range was configured (max > min)?
                count += rng.nextInt(drop.max() - drop.min() + 1);          // ...roll a uniform count inside [min, max]
            }

            ItemStack template = createTemplate(drop, entity);              // count-sized copies come from one parsed template
            if (template.isEmpty()) continue;                               // malformed 1.21 components already warned -> skip this winner
            int maxStackSize = Math.max(1, template.getMaxStackSize());     // vanilla stack cap for this item/components
            int remaining = count;                                          // total rolled count still waiting to spawn
            int spawnedStacks = 0;                                          // number of ItemEntity stacks emitted for this winner
            while (remaining > 0) {                                         // split oversized counts into legal vanilla stacks
                int stackCount = Math.min(remaining, maxStackSize);         // this entity's count never exceeds the item cap
                ItemStack stack = template.copy();                          // copy NBT/components into this stack
                stack.setCount(stackCount);                                 // apply the split count

                ItemEntity dropEntity = new ItemEntity(                     // build the in-world drop entity
                        entity.level(),                                     // same dimension the unit died in
                        entity.getX(),                                      // drop at the corpse position
                        entity.getY() + 0.3,                                // slightly above the ground so it pops visibly
                        entity.getZ(),
                        stack                                               // the rolled (possibly NBT-tagged) stack
                );
                dropEntity.setDefaultPickUpDelay();                         // match vanilla mob drops - no instant vacuum pickup
                event.getDrops().add(dropEntity);                           // append to Forge's drop list - other mods can still veto it
                remaining -= stackCount;                                    // count down what is left to spawn
                spawnedStacks++;                                            // track the split for debug output
            }

            if (ZcdConfig.debug()) {                                        // debugLog config on? -> log the roll result
                LOGGER.info("[zombie_custom_drops] {} dropped {} x{} in {} stack(s) (winners {})",
                        entity.getType().toString(), drop.item(), count, spawnedStacks, winners.size());
            }
        }
    }

    private static ItemStack createTemplate(ZcdConfig.DropEntry drop, Entity entity) {  // build the count=1 item template used by split drops
        //? if >=1.21 {
        /*if (drop.componentSpec() != null) {                                // 1.21+ vanilla item[components] syntax present?
            try {
                ItemParser.ItemResult parsed = new ItemParser(entity.registryAccess()).parse(new StringReader(drop.componentSpec()));  // resolve components against live datapack registries
                return new ItemStack(parsed.item(), 1, parsed.components()); // typed components - potions/enchants/names behave like /give
            } catch (CommandSyntaxException ex) {
                LOGGER.warn("[zombie_custom_drops] bad components in '{}' ({})", drop.componentSpec(), ex.getMessage());
                return ItemStack.EMPTY;                                     // malformed config -> skip this drop instead of crashing the death event
            }
        }
        *///?}

        ItemStack stack = new ItemStack(drop.item());                       // plain count=1 template
        if (drop.tag() != null) {                                           // entry carried an NBT payload?
            //? if >=1.21 {
            /*stack.set(DataComponents.CUSTOM_DATA, CustomData.of(drop.tag().copy()));  // 1.20.5+: custom NBT attaches via CUSTOM_DATA component
            *///?} else {
            stack.setTag(drop.tag().copy());                                // Forge: attach a copy - entries are shared, never mutate them
            //?}
        }
        return stack;                                                       // ready for count-sized copies
    }

    //? if >=1.21 {
    /*private static int lootingLevelOf(DamageSource source) {              // NeoForge 1.21: looting is a datapacked enchant - ask the weapon
        Entity killer = source.getEntity();                                 // the entity credited with the killing damage
        if (!(killer instanceof LivingEntity living)) return 0;             // environment/trap kill -> no wielder, no looting
        var ench = living.level().registryAccess()                          // dynamic registry access (enchantments are datapacked now)
                .lookupOrThrow(Registries.ENCHANTMENT)                      // the enchantment registry lookup - always present
                .getOrThrow(Enchantments.LOOTING);                          // holder for minecraft:looting
        ItemStack weapon = source.getWeaponItem();                          // projectile kills keep the weapon that fired them
        if (weapon == null) weapon = living.getMainHandItem();              // direct melee/environment sources fall back to the held item
        return weapon.getEnchantmentLevel(ench);                            // NeoForge gameplay enchantment level, including modded hooks
    }
    *///?}

    private static boolean isPlayerKill(LivingDropsEvent event) {           // did a player - or a player's pet - earn the kill?
        Entity killer = event.getSource().getEntity();                      // the entity credited with the killing damage
        if (killer instanceof Player) return true;                          // direct player kill (sword, bow shot credited to shooter, etc.)
        if (killer instanceof OwnableEntity pet) {                          // wolf/cat/other tamed animal made the kill
            return pet.getOwner() instanceof Player;                        // ...count it if a player owns the pet
        }
        return event.isRecentlyHit() && event.getEntity().getKillCredit() instanceof Player;  // vanilla player-kill credit covers fire/fall finishers
    }

    private DropHandler() {}                                                // private ctor - utility class, no instances
}
