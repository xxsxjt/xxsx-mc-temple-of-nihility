package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import com.templenihility.block.NihilityAltarBlock;
import com.templenihility.block.NihilityEnergyCellBlock;
import com.templenihility.energy.VoidEnergyUiPolicy;
import com.templenihility.block.NihilityEnergyPrismBlock;
import com.templenihility.block.NihilityTransportCoreBlock;
import com.templenihility.block.NihilityVaultBlock;
import com.templenihility.block.SaintHaloTrophyBlock;
import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.block.StillnessObeliskBlock;
import com.templenihility.item.NihilityAspect;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.function.Function;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TempleNihilityMod.MOD_ID);

    // 空寂石
    public static final DeferredBlock<Block> NIHILITY_STONE = registerBlock("nihility_stone",
        id -> new Block(blockProperties(id)
            .strength(3.0f, 6.0f)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops()));

    // 虚空水晶块
    public static final DeferredBlock<Block> NIHILITY_CRYSTAL_BLOCK = registerBlock("nihility_crystal_block",
        id -> new Block(blockProperties(id)
            .strength(2.0f, 3.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 10)
            .isRedstoneConductor((state, level, pos) -> false)
            .requiresCorrectToolForDrops()));

    // 圣殿砖
    public static final DeferredBlock<Block> NIHILITY_BRICKS = registerBlock("nihility_bricks",
        id -> new Block(blockProperties(id)
            .strength(3.5f, 7.0f)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops()));

    // 圣殿符文砖
    public static final DeferredBlock<Block> NIHILITY_RUNE_BRICKS = registerBlock("nihility_rune_bricks",
        id -> new Block(blockProperties(id)
            .strength(3.5f, 7.0f)
            .sound(SoundType.STONE)
            .lightLevel(state -> 4)
            .requiresCorrectToolForDrops()));

    // 裂纹圣殿砖
    public static final DeferredBlock<Block> CRACKED_NIHILITY_BRICKS = registerBlock("cracked_nihility_bricks",
        id -> new Block(blockProperties(id)
            .strength(3.0f, 6.0f)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops()));

    // 錾制空寂石
    public static final DeferredBlock<Block> CHISELED_NIHILITY_STONE = registerBlock("chiseled_nihility_stone",
        id -> new Block(blockProperties(id)
            .strength(3.5f, 7.0f)
            .sound(SoundType.STONE)
            .lightLevel(state -> 2)
            .requiresCorrectToolForDrops()));

    // 圣殿柱
    public static final DeferredBlock<Block> NIHILITY_PILLAR = registerBlock("nihility_pillar",
        id -> new Block(blockProperties(id)
            .strength(3.5f, 7.0f)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops()));

    // 圣殿瓦
    public static final DeferredBlock<Block> NIHILITY_TILES = registerBlock("nihility_tiles",
        id -> new Block(blockProperties(id)
            .strength(3.5f, 7.0f)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops()));

    // 虚空灯
    public static final DeferredBlock<Block> NIHILITY_LAMP = registerBlock("nihility_lamp",
        id -> new Block(blockProperties(id)
            .strength(1.5f, 3.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 15)
            .requiresCorrectToolForDrops()));

    // 虚空玻璃
    public static final DeferredBlock<Block> NIHILITY_GLASS = registerBlock("nihility_glass",
        id -> new TransparentBlock(blockProperties(id)
            .strength(0.4f, 0.6f)
            .sound(SoundType.GLASS)
            .noOcclusion()
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)));

    // 归零祭坛
    public static final DeferredBlock<Block> NIHILITY_ALTAR = registerBlock("nihility_altar",
        id -> new NihilityAltarBlock(blockProperties(id)
            .strength(5.0f, 1200.0f)
            .sound(SoundType.STONE)
            .lightLevel(state -> 15)));

    // 虚空宝库 - 多方块网络仓储核心
    public static final DeferredBlock<Block> NIHILITY_VAULT = registerBlock("nihility_vault",
        id -> new NihilityVaultBlock(blockProperties(id)
            .strength(6.0f, 1200.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 8)
            .noOcclusion()
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)
            .isRedstoneConductor((state, level, pos) -> false)
            .requiresCorrectToolForDrops()));

    // 虚无汲能棱柱 - 虚无能量产出核心
    public static final DeferredBlock<Block> NIHILITY_ENERGY_PRISM = registerBlock("nihility_energy_prism",
        id -> new NihilityEnergyPrismBlock(blockProperties(id)
            .strength(4.0f, 12.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> VoidEnergyUiPolicy.lightLevelFor(true, state.getValue(NihilityEnergyPrismBlock.CHARGE_LEVEL)))
            .requiresCorrectToolForDrops()));

    // 虚无能量容器 - 世界内虚无能量缓冲
    public static final DeferredBlock<Block> NIHILITY_ENERGY_CELL = registerBlock("nihility_energy_cell",
        id -> new NihilityEnergyCellBlock(blockProperties(id)
            .strength(4.5f, 18.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> VoidEnergyUiPolicy.lightLevelFor(false, state.getValue(NihilityEnergyCellBlock.CHARGE_LEVEL)))
            .requiresCorrectToolForDrops()));

    // 虚空传输核心 - 相邻物品/流体/能量自动中继
    public static final DeferredBlock<Block> NIHILITY_TRANSPORT_CORE = registerBlock("nihility_transport_core",
        id -> new NihilityTransportCoreBlock(blockProperties(id)
            .strength(4.5f, 18.0f)
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 7)
            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> STILLNESS_OBSIDIAN = registerBlock("stillness_obsidian",
        id -> new Block(blockProperties(id).strength(12.0f, 1200.0f).sound(SoundType.STONE)
            .lightLevel(state -> 2).requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> VOID_RIFT_STONE = registerBlock("void_rift_stone",
        id -> new Block(blockProperties(id).strength(4.5f, 12.0f).sound(SoundType.AMETHYST)
            .lightLevel(state -> 7).requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> ABYSSAL_BASALT = registerBlock("abyssal_basalt",
        id -> new Block(blockProperties(id).strength(4.5f, 12.0f).sound(SoundType.BASALT)
            .lightLevel(state -> 4).requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> CHAOS_PRISM_BLOCK = registerBlock("chaos_prism_block",
        id -> new Block(blockProperties(id).strength(3.0f, 9.0f).sound(SoundType.AMETHYST)
            .lightLevel(state -> 11).requiresCorrectToolForDrops()));

    public static final DeferredBlock<StairBlock> NIHILITY_BRICK_STAIRS = registerBlock("nihility_brick_stairs",
        id -> new StairBlock(NIHILITY_BRICKS.get().defaultBlockState(), blockProperties(id).strength(3.5f, 7.0f)
            .sound(SoundType.STONE).requiresCorrectToolForDrops()));

    public static final DeferredBlock<SlabBlock> NIHILITY_BRICK_SLAB = registerBlock("nihility_brick_slab",
        id -> new SlabBlock(blockProperties(id).strength(3.5f, 7.0f)
            .sound(SoundType.STONE).requiresCorrectToolForDrops()));

    public static final DeferredBlock<WallBlock> NIHILITY_BRICK_WALL = registerBlock("nihility_brick_wall",
        id -> new WallBlock(blockProperties(id).strength(3.5f, 7.0f)
            .sound(SoundType.STONE).requiresCorrectToolForDrops()));

    public static final DeferredBlock<LanternBlock> STILLNESS_LANTERN = registerBlock("stillness_lantern",
        id -> new LanternBlock(blockProperties(id).strength(3.5f, 7.0f).sound(SoundType.LANTERN)
            .lightLevel(state -> 14).noOcclusion().requiresCorrectToolForDrops()));

    public static final DeferredBlock<StillnessObeliskBlock> STILLNESS_OBELISK = registerBlock("stillness_obelisk",
        id -> new StillnessObeliskBlock(blockProperties(id).strength(6.0f, 1200.0f).sound(SoundType.STONE)
            .lightLevel(state -> state.getValue(StillnessObeliskBlock.ACTIVE) ? 10 : 2)
            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<StasisAnchorBlock> STASIS_ANCHOR = registerBlock("stasis_anchor_block",
        id -> new StasisAnchorBlock(blockProperties(id).strength(6.0f, 1200.0f).sound(SoundType.DEEPSLATE)
            .lightLevel(state -> state.getValue(StasisAnchorBlock.ACTIVE) ? 7 : 1)
            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<SaintHaloTrophyBlock> SAINT_HALO_TROPHY = registerBlock("saint_halo_trophy",
        id -> new SaintHaloTrophyBlock(blockProperties(id).strength(8.0f, 1200.0f).sound(SoundType.DEEPSLATE)
            .lightLevel(state -> state.getValue(SaintHaloTrophyBlock.ACTIVE) ? 10 : 2)
            .requiresCorrectToolForDrops()));

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<Identifier, T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        NihilityAspect aspect = switch (name) {
            case "stillness_obsidian", "stillness_obelisk" -> NihilityAspect.NIHILITY;
            case "void_rift_stone" -> NihilityAspect.VOID;
            case "abyssal_basalt" -> NihilityAspect.ABYSS;
            case "chaos_prism_block" -> NihilityAspect.CHAOS;
            default -> null;
        };
        if (aspect != null) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(aspect.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility." + name).withStyle(aspect.detailStyle()));
                }
            });
            return;
        }
        if ("nihility_altar".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.NIHILITY.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_altar_1").withStyle(ChatFormatting.DARK_AQUA));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_altar_2").withStyle(ChatFormatting.GRAY));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_altar_3").withStyle(ChatFormatting.GRAY));
                }
            });
            return;
        }
        if ("nihility_vault".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.VOID.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_vault_1").withStyle(ChatFormatting.DARK_AQUA));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_vault_2").withStyle(ChatFormatting.GRAY));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_vault_3").withStyle(ChatFormatting.GRAY));
                }
            });
            return;
        }
        if ("nihility_energy_prism".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.NIHILITY.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_prism_1").withStyle(ChatFormatting.DARK_AQUA));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_prism_2").withStyle(ChatFormatting.GRAY));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_prism_3").withStyle(ChatFormatting.GRAY));
                }
            });
            return;
        }
        if ("nihility_energy_cell".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.NIHILITY.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_cell_1").withStyle(ChatFormatting.DARK_AQUA));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_cell_2").withStyle(ChatFormatting.GRAY));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_energy_cell_3").withStyle(ChatFormatting.GRAY));
                }
            });
            return;
        }
        if ("nihility_transport_core".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.VOID.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_transport_core_1").withStyle(ChatFormatting.DARK_AQUA));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_transport_core_2").withStyle(ChatFormatting.GRAY));
                    tooltip.accept(Component.translatable("tooltip.templenihility.nihility_transport_core_3").withStyle(ChatFormatting.GRAY));
                }
            });
            return;
        }
        if ("stasis_anchor_block".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.VOID.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.stasis_anchor_block")
                        .withStyle(NihilityAspect.VOID.detailStyle()));
                }
            });
            return;
        }
        if ("saint_halo_trophy".equals(name)) {
            ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                            Consumer<Component> tooltip, TooltipFlag flag) {
                    tooltip.accept(NihilityAspect.NIHILITY.line());
                    tooltip.accept(Component.translatable("tooltip.templenihility.saint_halo_trophy")
                        .withStyle(NihilityAspect.NIHILITY.detailStyle()));
                }
            });
            return;
        }
        ModItems.ITEMS.register(name, id -> new BlockItem(block.get(), ModItems.itemProperties(id).useBlockDescriptionPrefix()));
    }

    private static BlockBehaviour.Properties blockProperties(Identifier id) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
