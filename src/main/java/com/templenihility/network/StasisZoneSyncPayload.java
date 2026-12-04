package com.templenihility.network;

import com.templenihility.TempleNihilityMod;
import com.templenihility.client.SpatialDistortionPolicy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Syncs nearby active Void Stasis / Spatial Collapse zones to clients so the
 * 3D world-space SpatialDistortionRenderer and subtle screen-edge refraction HUD
 * render exact geometric lensing shells around active zones.
 */
public record StasisZoneSyncPayload(List<ZoneEntry> zones) implements CustomPacketPayload {
    public record ZoneEntry(double x, double y, double z, float radius, byte kind) {
    }

    public static final Type<StasisZoneSyncPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "stasis_zones"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StasisZoneSyncPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            int count = Math.min(payload.zones.size(), SpatialDistortionPolicy.MAX_SYNCED_ZONES);
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                ZoneEntry z = payload.zones.get(i);
                buf.writeDouble(z.x);
                buf.writeDouble(z.y);
                buf.writeDouble(z.z);
                buf.writeFloat(z.radius);
                buf.writeByte(z.kind);
            }
        },
        buf -> {
            int count = Math.max(0, Math.min(buf.readVarInt(), SpatialDistortionPolicy.MAX_SYNCED_ZONES));
            List<ZoneEntry> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                double x = buf.readDouble();
                double y = buf.readDouble();
                double z = buf.readDouble();
                float radius = buf.readFloat();
                byte kind = buf.readByte();
                list.add(new ZoneEntry(x, y, z, radius, kind));
            }
            return new StasisZoneSyncPayload(List.copyOf(list));
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
