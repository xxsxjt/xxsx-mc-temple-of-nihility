package com.templenihility.network;

import com.templenihility.TempleNihilityMod;
import com.templenihility.stasis.SpatialSeveringPolicy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Syncs persistent 3D Spatial Severing cut planes to clients so they render as
 * tangible volumetric obsidian-ink & bleached-white shear fissures in world space.
 */
public record SpatialCutSyncPayload(List<CutEntry> cuts) implements CustomPacketPayload {

    public record CutEntry(
        double x0, double y0, double z0,
        double x1, double y1, double z1,
        float nx, float ny, float nz,
        float halfWidth,
        float ageRatio,
        boolean frozenInStasis,
        boolean hostile,
        byte tier
    ) {
    }

    public static final Type<SpatialCutSyncPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "spatial_cuts"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpatialCutSyncPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            int count = Math.min(payload.cuts.size(), SpatialSeveringPolicy.MAX_SYNCED_CUTS);
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                CutEntry e = payload.cuts.get(i);
                buf.writeDouble(e.x0);
                buf.writeDouble(e.y0);
                buf.writeDouble(e.z0);
                buf.writeDouble(e.x1);
                buf.writeDouble(e.y1);
                buf.writeDouble(e.z1);
                buf.writeFloat(e.nx);
                buf.writeFloat(e.ny);
                buf.writeFloat(e.nz);
                buf.writeFloat(e.halfWidth);
                buf.writeFloat(e.ageRatio);
                buf.writeBoolean(e.frozenInStasis);
                buf.writeBoolean(e.hostile);
                buf.writeByte(e.tier);
            }
        },
        buf -> {
            int count = Math.max(0, Math.min(buf.readVarInt(), SpatialSeveringPolicy.MAX_SYNCED_CUTS));
            List<CutEntry> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(new CutEntry(
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readBoolean(),
                    buf.readBoolean(), buf.readByte()
                ));
            }
            return new SpatialCutSyncPayload(List.copyOf(list));
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
