package com.templenihility.world;

import com.templenihility.init.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public class StasisRemnantPiece extends StructurePiece {
    private static final int HALF_XZ = 5;
    private static final int DEPTH_BELOW = 4;
    private static final int HEIGHT_ABOVE = 11;

    public StasisRemnantPiece(CompoundTag tag) {
        super(ModStructures.STASIS_REMNANT_PIECE.get(), 0, readBox(tag));
    }

    public StasisRemnantPiece(BlockPos origin) {
        super(ModStructures.STASIS_REMNANT_PIECE.get(), 0,
            new BoundingBox(
                origin.getX() - HALF_XZ, origin.getY() - DEPTH_BELOW, origin.getZ() - HALF_XZ,
                origin.getX() + HALF_XZ, origin.getY() + HEIGHT_ABOVE, origin.getZ() + HALF_XZ));
    }

    private static BoundingBox readBox(CompoundTag tag) {
        int x = tag.getInt("BBx").orElse(0);
        int y = tag.getInt("BBy").orElse(60);
        int z = tag.getInt("BBz").orElse(0);
        int w = tag.getInt("BBw").orElse(HALF_XZ * 2 + 1);
        int h = tag.getInt("BBh").orElse(DEPTH_BELOW + HEIGHT_ABOVE + 1);
        int d = tag.getInt("BBd").orElse(HALF_XZ * 2 + 1);
        return new BoundingBox(x, y, z, x + Math.max(1, w) - 1, y + Math.max(1, h) - 1, z + Math.max(1, d) - 1);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("BBx", boundingBox.minX());
        tag.putInt("BBy", boundingBox.minY());
        tag.putInt("BBz", boundingBox.minZ());
        tag.putInt("BBw", boundingBox.getXSpan());
        tag.putInt("BBh", boundingBox.getYSpan());
        tag.putInt("BBd", boundingBox.getZSpan());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator gen,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        int cx = (boundingBox.minX() + boundingBox.maxX()) / 2;
        int cy = boundingBox.minY() + DEPTH_BELOW;
        int cz = (boundingBox.minZ() + boundingBox.maxZ()) / 2;
        StasisRemnantBuilder.build(level, new BlockPos(cx, cy, cz), box);
    }
}
