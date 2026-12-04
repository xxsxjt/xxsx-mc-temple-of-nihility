package com.templenihility.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.templenihility.init.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Natural Overworld Wilderness Stasis Remnant structure ("野外静滞残柱").
 * Small, eerie cleaved cold-stone monoliths scattered across dry/highland/cold biomes
 * that serve as early survival encounters with Void Stasis anomalies.
 */
public class StasisRemnantStructure extends Structure {
    public static final MapCodec<StasisRemnantStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(Structure.settingsCodec(instance))
            .apply(instance, StasisRemnantStructure::new));

    public StasisRemnantStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        int surfaceY = ctx.chunkGenerator().getFirstFreeHeight(
            x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (surfaceY < 62) {
            return Optional.empty();
        }
        // Place foundation flush with surface ground block (surfaceY - 1)
        BlockPos origin = new BlockPos(x, surfaceY - 1, z);
        return Optional.of(new GenerationStub(origin, builder ->
            builder.addPiece(new StasisRemnantPiece(origin))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.STASIS_REMNANT.get();
    }
}
