package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TempleNihilityMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NIHILITY_TAB = TABS.register("nihility",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.templenihility"))
            .icon(() -> new ItemStack(ModItems.NIHILITY_SHARD.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.NIHILITY_GUIDE.get());
                output.accept(ModItems.NIHILITY_SHARD.get());
                output.accept(ModItems.NIHILITY_CRYSTAL.get());
                output.accept(ModItems.NIHILITY_DUST.get());
                output.accept(ModItems.NIHILITY_RUNE.get());
                output.accept(ModItems.TEMPLE_SEAL.get());
                output.accept(ModItems.NIHILITY_CORE.get());
                output.accept(ModItems.NIHILITY_RELIC_FRAGMENT.get());
                output.accept(ModItems.NIHILITY_RESONANCE_CORE.get());
                output.accept(ModItems.SAINT_HEART.get());
                output.accept(ModItems.VOID_FORGED_ALLOY.get());
                output.accept(ModItems.COMPRESSED_MATTER_MATRIX.get());
                output.accept(ModItems.NIHILITY_SINGULARITY.get());
                output.accept(ModItems.ABYSSAL_CATALYST.get());
                output.accept(ModItems.NIHILITY_ZEROING_SEAL.get());
                output.accept(ModItems.NIHILITY_NEGATIVE_MASS_CHARM.get());
                output.accept(ModItems.NIHILITY_VAULT_EXPANSION.get());
                output.accept(ModItems.ASHEN_SWORD.get());
                output.accept(ModItems.ASHEN_AXE.get());
                output.accept(ModItems.ASHEN_PICKAXE.get());
                output.accept(ModItems.STILLSTONE_HELMET.get());
                output.accept(ModItems.STILLSTONE_CHESTPLATE.get());
                output.accept(ModItems.STILLSTONE_LEGGINGS.get());
                output.accept(ModItems.STILLSTONE_BOOTS.get());
                output.accept(ModItems.RIFT_BLADE.get());
                output.accept(ModItems.RIFT_AXE.get());
                output.accept(ModItems.RIFT_PICKAXE.get());
                output.accept(ModItems.SHADE_HELMET.get());
                output.accept(ModItems.SHADE_CHESTPLATE.get());
                output.accept(ModItems.SHADE_LEGGINGS.get());
                output.accept(ModItems.SHADE_BOOTS.get());
                output.accept(ModItems.NIHILITY_SWORD.get());
                output.accept(ModItems.NIHILITY_DAGGER.get());
                output.accept(ModItems.NIHILITY_GREATSWORD.get());
                output.accept(ModItems.NIHILITY_PICKAXE.get());
                output.accept(ModItems.NIHILITY_AXE.get());
                output.accept(ModItems.NIHILITY_SHOVEL.get());
                output.accept(ModItems.NIHILITY_HOE.get());
                output.accept(ModItems.NIHILITY_HELMET.get());
                output.accept(ModItems.NIHILITY_CHESTPLATE.get());
                output.accept(ModItems.NIHILITY_LEGGINGS.get());
                output.accept(ModItems.NIHILITY_BOOTS.get());
                output.accept(ModBlocks.NIHILITY_VAULT.get());
                output.accept(ModItems.NIHILITY_LANTERN.get());
                output.accept(ModItems.NIHILITY_RECOVERY_ORB.get());
                output.accept(ModItems.NIHILITY_SHADOW_SIGIL.get());
                output.accept(ModItems.NIHILITY_PURIFYING_BELL.get());
                output.accept(ModItems.NIHILITY_ECHO_LENS.get());
                output.accept(ModItems.NIHILITY_BARRIER_CORE.get());
                output.accept(ModItems.NIHILITY_PHASE_FEATHER.get());
                output.accept(ModItems.NIHILITY_GRAVITY_SIGIL.get());
                output.accept(ModItems.NIHILITY_WAR_HORN.get());
                output.accept(ModItems.NIHILITY_SOUL_FLASK.get());
                output.accept(ModItems.NIHILITY_NULL_SCROLL.get());
                output.accept(ModItems.NIHILITY_STASIS_WATCH.get());
                output.accept(ModItems.NIHILITY_RIFT_SNARE.get());
                output.accept(ModItems.NIHILITY_ABYSSAL_DRUM.get());
                output.accept(ModItems.NIHILITY_VOID_BEACON.get());
                output.accept(ModItems.NIHILITY_TERMINAL.get());
                output.accept(ModItems.NIHILITY_RING.get());
                output.accept(ModItems.NIHILITY_AMULET.get());
                output.accept(ModItems.NIHILITY_BELT.get());
                output.accept(ModItems.NIHILITY_CLOAK.get());
                output.accept(ModItems.NIHILITY_CHARM.get());
                output.accept(ModItems.NIHILITY_MAGNET.get());
                output.accept(ModItems.NIHILITY_REGENERATOR.get());
                output.accept(ModItems.NIHILITY_MINER_CHARM.get());
                output.accept(ModItems.NIHILITY_WARD.get());
                output.accept(ModItems.NIHILITY_GAUNTLET.get());
                output.accept(ModItems.NIHILITY_HOURGLASS.get());
                output.accept(ModItems.NIHILITY_SOUL_ANCHOR.get());
                output.accept(ModItems.NIHILITY_RIFT_RING.get());
                output.accept(ModItems.NIHILITY_ECLIPSE_AMULET.get());
                output.accept(ModItems.NIHILITY_AEGIS_CHARM.get());
                output.accept(ModItems.NIHILITY_WAYFINDER.get());
                output.accept(ModItems.NIHILITY_STAR_COMPASS.get());
                output.accept(ModItems.NIHILITY_CROWN.get());
                output.accept(ModItems.NIHILITY_ABYSS_MANTLE.get());
                output.accept(ModItems.NIHILITY_SIPHON_RING.get());
                output.accept(ModItems.NIHILITY_PEARL_BELT.get());
                output.accept(ModItems.NIHILITY_SENTINEL_EYE.get());
                output.accept(ModItems.NIHILITY_TRADER_SEAL.get());
                output.accept(ModItems.NIHILITY_WAYSTONE.get());
                output.accept(ModItems.NIHILITY_POWER_CHARM.get());
                output.accept(ModItems.NIHILITY_CONDUIT_CHARM.get());
                output.accept(ModItems.NIHILITY_BELIEVER_SPAWN_EGG.get());
                output.accept(ModItems.NIHILITY_FOLLOWER_SPAWN_EGG.get());
                output.accept(ModItems.NIHILITY_ENVOY_SPAWN_EGG.get());
                output.accept(ModItems.NIHILITY_GRAND_ENVOY_SPAWN_EGG.get());
                output.accept(ModItems.NIHILITY_SAINT_SPAWN_EGG.get());
                output.accept(ModBlocks.STILLNESS_OBSIDIAN.get());
                output.accept(ModBlocks.VOID_RIFT_STONE.get());
                output.accept(ModBlocks.ABYSSAL_BASALT.get());
                output.accept(ModBlocks.CHAOS_PRISM_BLOCK.get());
                output.accept(ModBlocks.NIHILITY_BRICK_STAIRS.get());
                output.accept(ModBlocks.NIHILITY_BRICK_SLAB.get());
                output.accept(ModBlocks.NIHILITY_BRICK_WALL.get());
                output.accept(ModBlocks.STILLNESS_LANTERN.get());
                output.accept(ModItems.STASIS_LENS.get());
                output.accept(ModItems.ZERO_PENDULUM.get());
                output.accept(ModBlocks.STILLNESS_OBELISK.get());
                output.accept(ModBlocks.STASIS_ANCHOR.get());
                output.accept(ModItems.ENVOY_EDICT.get());
                output.accept(ModItems.ORDER_ASTROLABE_CORE.get());
                output.accept(ModItems.SAINT_COVENANT.get());
                output.accept(ModItems.TERMINUS_HALO_SHARD.get());
                output.accept(ModItems.COLLAPSE_SIGIL.get());
                output.accept(ModBlocks.SAINT_HALO_TROPHY.get());
                output.accept(ModBlocks.NIHILITY_STONE.get());
                output.accept(ModBlocks.NIHILITY_CRYSTAL_BLOCK.get());
                output.accept(ModBlocks.NIHILITY_BRICKS.get());
                output.accept(ModBlocks.NIHILITY_RUNE_BRICKS.get());
                output.accept(ModBlocks.CRACKED_NIHILITY_BRICKS.get());
                output.accept(ModBlocks.CHISELED_NIHILITY_STONE.get());
                output.accept(ModBlocks.NIHILITY_PILLAR.get());
                output.accept(ModBlocks.NIHILITY_TILES.get());
                output.accept(ModBlocks.NIHILITY_LAMP.get());
                output.accept(ModBlocks.NIHILITY_GLASS.get());
                output.accept(ModBlocks.NIHILITY_ALTAR.get());
                output.accept(ModBlocks.NIHILITY_ENERGY_PRISM.get());
                output.accept(ModBlocks.NIHILITY_ENERGY_CELL.get());
                output.accept(ModBlocks.NIHILITY_TRANSPORT_CORE.get());
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
