package com.templenihility.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.templenihility.config.ModConfig;
import com.templenihility.init.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** 虚无圣殿多形态随机结构 — 地表与地下六类遗迹 */
public class NihilityStructure extends Structure {
    public static final MapCodec<NihilityStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(Structure.settingsCodec(instance))
            .apply(instance, NihilityStructure::new));

    public NihilityStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        BlockPos pos = new BlockPos(
            chunk.getMiddleBlockX(),
            ctx.chunkGenerator().getFirstFreeHeight(
                chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(),
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()),
            chunk.getMiddleBlockZ());

        if (pos.getY() < 60) return Optional.empty();

        TempleType type = TempleVariationPolicy.selectType(
            ctx.random().nextInt(Integer.MAX_VALUE),
            ModConfig.SHRINE_WEIGHT.get(),
            ModConfig.WAYSTATION_WEIGHT.get(),
            ModConfig.CRYPT_WEIGHT.get(),
            ModConfig.OBSERVATORY_WEIGHT.get(),
            ModConfig.TEMPLE_WEIGHT.get(),
            ModConfig.COMPLEX_WEIGHT.get());

        return Optional.of(new GenerationStub(pos, builder ->
            builder.addPiece(new TemplePiece(type, pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.NIHILITY_TEMPLE.get();
    }
}
