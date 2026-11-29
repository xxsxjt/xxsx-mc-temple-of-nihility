package com.templenihility.world;

import com.templenihility.TempleNihilityMod;
import com.templenihility.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.HashSet;
import java.util.Set;

public class ModWorldEvents {
    private static final Set<Long> GENERATED_CHUNKS = new HashSet<>();

    public static void onChunkLoad_Disabled(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        long chunkKey = chunk.getPos().pack();
        if (!GENERATED_CHUNKS.add(chunkKey)) return;
        if (level.getRandom().nextInt(1000) >= 5) return;

        TempleType type = TempleVariationPolicy.selectType(
            level.getRandom().nextInt(Integer.MAX_VALUE),
            ModConfig.SHRINE_WEIGHT.get(),
            ModConfig.WAYSTATION_WEIGHT.get(),
            ModConfig.CRYPT_WEIGHT.get(),
            ModConfig.OBSERVATORY_WEIGHT.get(),
            ModConfig.TEMPLE_WEIGHT.get(),
            ModConfig.COMPLEX_WEIGHT.get());

        int cx = chunk.getPos().getMiddleBlockX();
        int cz = chunk.getPos().getMiddleBlockZ();
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        if (y < 63) return;

        try {
            TempleGenerator.generateTemple(level, new BlockPos(cx, y, cz), type);
        } catch (Exception e) {
            TempleNihilityMod.LOGGER.error("圣殿生成失败 at ({},{},{}): {}", cx, y, cz, e.getMessage());
        }
    }
}
