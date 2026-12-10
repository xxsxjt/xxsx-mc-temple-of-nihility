package com.templenihility.world;

import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.TempleNihilityMod;
import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModParticles;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Places a terrain-blended Wilderness Stasis Remnant ("野外静滞残柱"):
 * a cold-stone monolith cleaved cleanly along an oblique spatial plane with an
 * embedded active Stasis Anchor, permanently frozen stone debris hovering above,
 * and a sealed relic cache barrel flush with the stone skirt.
 *
 * <p>Works identically for chunk-clipped natural Overworld worldgen and `/temple remnant`.
 */
public final class StasisRemnantBuilder {
    public static final ResourceKey<LootTable> REMNANT_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE,
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/stasis_remnant"));

    private StasisRemnantBuilder() {
    }

    public static BlockPos build(ServerLevel level, BlockPos origin) {
        return build(level, origin, null);
    }

    public static BlockPos build(WorldGenLevel level, BlockPos origin, @Nullable BoundingBox clip) {
        BlockState stone = ModBlocks.NIHILITY_STONE.get().defaultBlockState();
        BlockState bricks = ModBlocks.NIHILITY_BRICKS.get().defaultBlockState();
        BlockState cracked = ModBlocks.CRACKED_NIHILITY_BRICKS.get().defaultBlockState();
        BlockState basalt = ModBlocks.ABYSSAL_BASALT.get().defaultBlockState();
        BlockState pillar = ModBlocks.NIHILITY_PILLAR.get().defaultBlockState();
        BlockState deepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState tuff = Blocks.TUFF.defaultBlockState();

        // 1. Organic terrain-blended cold-stone foundation skirt (no boxy floating slabs)
        for (int depth = 0; depth <= 3; depth++) {
            for (int dx = -StasisRemnantPolicy.BASE_RADIUS; dx <= StasisRemnantPolicy.BASE_RADIUS; dx++) {
                for (int dz = -StasisRemnantPolicy.BASE_RADIUS; dz <= StasisRemnantPolicy.BASE_RADIUS; dz++) {
                    if (!StasisRemnantPolicy.isWithinFoundationSkirt(dx, dz, depth)) {
                        continue;
                    }
                    BlockPos pos = origin.offset(dx, -depth, dz);
                    int distSq = dx * dx + dz * dz;
                    BlockState fill = depth == 0
                        ? (distSq <= 2 ? deepslate : (distSq <= 5 ? stone : tuff))
                        : (distSq <= 4 ? basalt : Blocks.DEEPSLATE.defaultBlockState());
                    setBlockSafe(level, pos, fill, clip, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Clear air volume above foundation up to height 10
        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz <= 11) {
                        setBlockSafe(level, origin.offset(dx, dy, dz),
                            Blocks.AIR.defaultBlockState(), clip, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Central sheared monolith cleaved cleanly along oblique spatial cut
        for (int dy = 1; dy <= StasisRemnantPolicy.MAX_PILLAR_HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && dy > 2) {
                        continue; // Sleek chamfered cross-section
                    }
                    if (StasisRemnantPolicy.isShearedAway(dx, dy, dz)) {
                        continue;
                    }
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState mat;
                    if (StasisRemnantPolicy.isOnCleavageLip(dx, dy, dz)) {
                        mat = (dx == 0 && dz == 0)
                            ? ModBlocks.NIHILITY_RUNE_BRICKS.get().defaultBlockState()
                            : Blocks.SMOOTH_QUARTZ.defaultBlockState();
                    } else if (dx == 0 && dz == 0) {
                        mat = pillar;
                    } else {
                        mat = (dy + dx + dz) % 3 == 0 ? cracked : bricks;
                    }
                    setBlockSafe(level, pos, mat, clip, Block.UPDATE_CLIENTS);
                }
            }
        }

        // 3. Exposed active Void Stasis Anchor embedded right on the focal shear face
        BlockPos anchorPos = origin.offset(0, 4, 0);
        setBlockSafe(level, origin.offset(0, 4, -1), Blocks.AIR.defaultBlockState(), clip, Block.UPDATE_CLIENTS);
        setBlockSafe(level, origin.offset(0, 3, -1), Blocks.AIR.defaultBlockState(), clip, Block.UPDATE_CLIENTS);
        BlockState activeAnchor = ModBlocks.STASIS_ANCHOR.get()
            .defaultBlockState()
            .setValue(StasisAnchorBlock.ACTIVE, true);
        setBlockSafe(level, anchorPos, activeAnchor, clip, Block.UPDATE_ALL);

        // 4. Sealed remnant supply cache framed by polished deepslate plinth slabs
        BlockPos cachePos = origin.offset(0, 0, -2);
        if (clip == null || clip.isInside(cachePos)) {
            BlockState barrelState = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
            level.setBlock(cachePos, barrelState, Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(cachePos) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(REMNANT_LOOT);
                container.setLootTableSeed(origin.asLong() ^ 0x5EEDBEEFL);
            }
        }
        BlockState plinthSlab = Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState();
        setBlockSafe(level, origin.offset(-1, 1, -2), plinthSlab, clip, Block.UPDATE_CLIENTS);
        setBlockSafe(level, origin.offset(1, 1, -2), plinthSlab, clip, Block.UPDATE_CLIENTS);

        // 5. Permanently frozen stone debris & cleaved slab shards suspended above the diagonal cut
        BlockState tileSlab = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
        BlockState quartzSlab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        int idx = 0;
        for (StasisRemnantPolicy.DebrisOffset off : StasisRemnantPolicy.floatingDebrisOffsets()) {
            BlockPos pos = origin.offset(off.dx(), off.dy(), off.dz());
            BlockState shard;
            if (idx % 3 == 1) {
                shard = tileSlab;
            } else if (idx == 4) {
                shard = quartzSlab;
            } else {
                shard = off.cracked() ? cracked : basalt;
            }
            setBlockSafe(level, pos, shard, clip, Block.UPDATE_CLIENTS);
            idx++;
        }

        if (level instanceof ServerLevel serverLevel) {
            VoidStasisManager.registerAnchor(serverLevel, anchorPos, VoidStasisPolicy.ANCHOR_RADIUS);
            NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_STASIS_LOCK_BOX,
                anchorPos.getX() + 0.5, anchorPos.getY() + 0.5, anchorPos.getZ() + 0.5,
                anchorPos.getX() + 0.5, anchorPos.getY() + 0.5, anchorPos.getZ() + 0.5, 2.2F, 24, (byte) 0);
        }

        return anchorPos;
    }

    private static void setBlockSafe(WorldGenLevel level, BlockPos pos, BlockState state,
                                     @Nullable BoundingBox clip, int flags) {
        if (clip == null || clip.isInside(pos)) {
            level.setBlock(pos, state, flags);
        }
    }
}
