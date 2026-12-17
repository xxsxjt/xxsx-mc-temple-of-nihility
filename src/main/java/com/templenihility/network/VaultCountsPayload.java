package com.templenihility.network;

import com.templenihility.TempleNihilityMod;
import com.templenihility.menu.NihilityTerminalMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Syncs true aggregate per-slot item counts (>64) and full 32-bit total item count
 * from server to the open NihilityTerminalMenu client.
 */
public record VaultCountsPayload(int containerId, int[] visibleCounts, int storedItemCount)
    implements CustomPacketPayload {

    public static final Type<VaultCountsPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "vault_counts"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VaultCountsPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.containerId);
            buf.writeVarInt(Math.max(0, payload.storedItemCount));
            int len = payload.visibleCounts == null
                ? 0
                : Math.min(payload.visibleCounts.length, NihilityTerminalMenu.VISIBLE_SLOTS);
            buf.writeVarInt(len);
            for (int i = 0; i < len; i++) {
                buf.writeVarInt(Math.max(0, payload.visibleCounts[i]));
            }
        },
        buf -> {
            int containerId = buf.readVarInt();
            int storedItemCount = Math.max(0, buf.readVarInt());
            int len = Math.max(0, Math.min(buf.readVarInt(), NihilityTerminalMenu.VISIBLE_SLOTS));
            int[] counts = new int[len];
            for (int i = 0; i < len; i++) {
                counts[i] = Math.max(0, buf.readVarInt());
            }
            return new VaultCountsPayload(containerId, counts, storedItemCount);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
