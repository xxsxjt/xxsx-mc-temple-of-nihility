package com.templenihility.network;

import com.templenihility.TempleNihilityMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Lightweight world-space 3D geometric Nihility line burst synced from server to nearby clients.
 * Replaces legacy flat "feather" billboard particles with crisp achromatic erasure geometry.
 */
public record LineVfxPayload(
    byte kind,
    double x0, double y0, double z0,
    double x1, double y1, double z1,
    float radius,
    int durationTicks,
    byte variant
) implements CustomPacketPayload {
    public static final byte KIND_DAGGER_BACKSTAB = 1;
    public static final byte KIND_DAGGER_DASH = 2;
    public static final byte KIND_SWORD_THRUST = 3;
    public static final byte KIND_SWORD_CRESCENT = 4;
    public static final byte KIND_GREATSWORD_CLEAVE = 5;
    public static final byte KIND_RIFT_SLASH = 6;
    public static final byte KIND_STASIS_CUT = 7;
    public static final byte KIND_STASIS_RELEASE = 8;
    public static final byte KIND_SUMMON_RITUAL = 9;

    public static final Type<LineVfxPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "line_vfx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LineVfxPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeByte(p.kind);
            buf.writeDouble(p.x0);
            buf.writeDouble(p.y0);
            buf.writeDouble(p.z0);
            buf.writeDouble(p.x1);
            buf.writeDouble(p.y1);
            buf.writeDouble(p.z1);
            buf.writeFloat(p.radius);
            buf.writeVarInt(p.durationTicks);
            buf.writeByte(p.variant);
        },
        buf -> new LineVfxPayload(
            buf.readByte(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(),
            Math.max(2, Math.min(80, buf.readVarInt())),
            buf.readByte()
        )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
