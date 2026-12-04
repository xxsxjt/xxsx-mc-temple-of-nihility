package com.templenihility.world;

import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModParticles;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places a terrain-blended Wilderness Stasis Remnant ("野外静滞残柱"):
 * a cold-stone monolith cleaved cleanly along an oblique spatial plane with an
 * embedded active Stasis Anchor and permanently frozen stone debris hovering above.
 */
public final class StasisRemnantBuilder {

    private StasisRemnantBuilder() {
    }

    public static BlockPos build(ServerLevel level, BlockPos origin) {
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
                    level.setBlock(pos, fill, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Clear air volume above foundation up to height 10
        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz <= 11) {
                        level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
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
                    BlockState mat = (dx == 0 && dz == 0)
                        ? pillar
                        : ((dy + dx + dz) % 3 == 0 ? cracked : bricks);
                    level.setBlock(pos, mat, Block.UPDATE_CLIENTS);
                }
            }
        }

        // 3. Exposed active Void Stasis Anchor embedded right on the focal shear face
        BlockPos anchorPos = origin.offset(0, 4, 0);
        level.setBlock(origin.offset(0, 4, -1), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, 3, -1), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockState activeAnchor = ModBlocks.STASIS_ANCHOR.get()
            .defaultBlockState()
            .setValue(StasisAnchorBlock.ACTIVE, true);
        level.setBlock(anchorPos, activeAnchor, Block.UPDATE_ALL);
        VoidStasisManager.registerAnchor(level, anchorPos, VoidStasisPolicy.ANCHOR_RADIUS);

        // 4. Permanently frozen stone debris suspended mid-air above the diagonal cut
        for (StasisRemnantPolicy.DebrisOffset off : StasisRemnantPolicy.floatingDebrisOffsets()) {
            BlockPos pos = origin.offset(off.dx(), off.dy(), off.dz());
            level.setBlock(pos, off.cracked() ? cracked : basalt, Block.UPDATE_CLIENTS);
        }

        // Subtle colorless refraction burst on generation
        level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            anchorPos.getX() + 0.5, anchorPos.getY() + 0.5, anchorPos.getZ() + 0.5,
            6, 1.4, 1.2, 1.4, 0.01);

        return anchorPos;
    }
}
