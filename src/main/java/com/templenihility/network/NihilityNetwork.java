package com.templenihility.network;

import com.templenihility.action.NihilityActionService;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.NihilityRelicEffects;
import com.templenihility.energy.VoidPower;
import com.templenihility.item.NihilityArmorEvents;
import com.templenihility.menu.NihilityTerminalMenu;
import com.templenihility.rewind.EventRewindManager;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.stasis.SpatialSeveringManager;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class NihilityNetwork {
    private static volatile Consumer<NihilityHudPayload> clientHudHandler = p -> {};
    private static volatile Consumer<CombatFeedbackPayload> clientFeedbackHandler = p -> {};
    private static volatile Consumer<StasisZoneSyncPayload> clientStasisZonesHandler = p -> {};
    private static volatile Consumer<LineVfxPayload> clientLineVfxHandler = p -> {};
    private static volatile Consumer<SpatialCutSyncPayload> clientSpatialCutsHandler = p -> {};
    private static volatile Consumer<VaultCountsPayload> clientVaultCountsHandler = p -> {};

    public static void setClientHudHandler(Consumer<NihilityHudPayload> handler) {
        clientHudHandler = handler != null ? handler : p -> {};
    }

    public static void setClientFeedbackHandler(Consumer<CombatFeedbackPayload> handler) {
        clientFeedbackHandler = handler != null ? handler : p -> {};
    }

    public static void setClientStasisZonesHandler(Consumer<StasisZoneSyncPayload> handler) {
        clientStasisZonesHandler = handler != null ? handler : p -> {};
    }

    public static void setClientLineVfxHandler(Consumer<LineVfxPayload> handler) {
        clientLineVfxHandler = handler != null ? handler : p -> {};
    }

    public static void setClientSpatialCutsHandler(Consumer<SpatialCutSyncPayload> handler) {
        clientSpatialCutsHandler = handler != null ? handler : p -> {};
    }

    public static void setClientVaultCountsHandler(Consumer<VaultCountsPayload> handler) {
        clientVaultCountsHandler = handler != null ? handler : p -> {};
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
            .playToServer(VaultSearchPayload.TYPE, VaultSearchPayload.CODEC, NihilityNetwork::handleVaultSearch)
            .playToServer(OpenTerminalPayload.TYPE, OpenTerminalPayload.CODEC, NihilityNetwork::handleOpenTerminal)
            .playToClient(NihilityHudPayload.TYPE, NihilityHudPayload.CODEC, NihilityNetwork::handleHudSync)
            .playToClient(CombatFeedbackPayload.TYPE, CombatFeedbackPayload.CODEC, NihilityNetwork::handleCombatFeedback)
            .playToClient(StasisZoneSyncPayload.TYPE, StasisZoneSyncPayload.CODEC, NihilityNetwork::handleStasisZones)
            .playToClient(LineVfxPayload.TYPE, LineVfxPayload.CODEC, NihilityNetwork::handleLineVfx)
            .playToClient(SpatialCutSyncPayload.TYPE, SpatialCutSyncPayload.CODEC, NihilityNetwork::handleSpatialCuts)
            .playToClient(VaultCountsPayload.TYPE, VaultCountsPayload.CODEC, NihilityNetwork::handleVaultCounts);
    }

    public static void syncStasisZones(ServerPlayer player, java.util.List<StasisZoneSyncPayload.ZoneEntry> zones) {
        PacketDistributor.sendToPlayer(player, new StasisZoneSyncPayload(zones));
    }

    public static void syncSpatialCuts(ServerPlayer player, java.util.List<SpatialCutSyncPayload.CutEntry> cuts) {
        PacketDistributor.sendToPlayer(player, new SpatialCutSyncPayload(cuts));
    }

    public static void syncVaultCounts(ServerPlayer player, int containerId, int[] visibleCounts, int storedItemCount) {
        PacketDistributor.sendToPlayer(player, new VaultCountsPayload(containerId, visibleCounts, storedItemCount));
    }

    public static void syncHud(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        long now = serverPlayer.level().getGameTime();
        int power = VoidPower.get(serverPlayer);
        int maxPower = VoidPower.getMax(serverPlayer);
        int pieces = NihilityArmorEvents.countEquippedPieces(serverPlayer);
        int counterTicks = NihilityArmorEvents.getZeroCounterRemainingTicks(serverPlayer, now);
        int gauntletStacks = CuriosCompat.getGauntletStacks(serverPlayer, now);
        int wardCooldownTicks = CuriosCompat.getWardCooldownTicks(serverPlayer, now);
        int overdriveTicks = CuriosCompat.getOverdriveTicks(serverPlayer, now);
        int soulShieldTenths = Math.round(NihilityRelicEffects.getActiveSoulShield(serverPlayer) * 10.0F);
        int rewindTicks = EventRewindManager.remainingTicks(serverPlayer);
        int activeCuts = (serverPlayer.level() instanceof ServerLevel sl)
            ? SpatialSeveringManager.countActiveOwnerCuts(sl, serverPlayer.getUUID()) : 0;
        boolean hasCross = (serverPlayer.level() instanceof ServerLevel sl)
            && SpatialSeveringManager.hasOwnerCrossCut(sl, serverPlayer.getUUID());
        int targetStacks = PlayerWeaponActions.getFocusedTargetExistenceStacks(serverPlayer);
        PacketDistributor.sendToPlayer(serverPlayer, new NihilityHudPayload(
            power, maxPower, pieces, counterTicks, gauntletStacks,
            wardCooldownTicks, overdriveTicks, soulShieldTenths, rewindTicks,
            activeCuts, hasCross, targetStacks
        ));
    }

    public static void sendCombatFeedback(Player player, CombatFeedbackPolicy.Kind kind,
                                          int energyDelta, String detail) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        PacketDistributor.sendToPlayer(serverPlayer,
            new CombatFeedbackPayload(kind.id, energyDelta, detail == null ? "" : detail));
        syncHud(serverPlayer);
    }

    private static void handleHudSync(NihilityHudPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientHudHandler.accept(payload));
    }

    private static void handleCombatFeedback(CombatFeedbackPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientFeedbackHandler.accept(payload));
    }

    private static void handleStasisZones(StasisZoneSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientStasisZonesHandler.accept(payload));
    }

    private static void handleLineVfx(LineVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientLineVfxHandler.accept(payload));
    }

    private static void handleSpatialCuts(SpatialCutSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientSpatialCutsHandler.accept(payload));
    }

    private static void handleVaultCounts(VaultCountsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> clientVaultCountsHandler.accept(payload));
    }

    public static void broadcastLineVfx(ServerLevel level, byte kind,
                                        double x0, double y0, double z0,
                                        double x1, double y1, double z1,
                                        float radius, int durationTicks, byte variant) {
        double cx = (x0 + x1) * 0.5;
        double cy = (y0 + y1) * 0.5;
        double cz = (z0 + z1) * 0.5;
        LineVfxPayload payload = new LineVfxPayload(kind, x0, y0, z0, x1, y1, z1, radius, durationTicks, variant);
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - cx;
            double dy = player.getY() - cy;
            double dz = player.getZ() - cz;
            if (dx * dx + dy * dy + dz * dz <= 78.0 * 78.0) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private static void handleVaultSearch(VaultSearchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof NihilityTerminalMenu menu
                && menu.containerId == payload.containerId()
                && menu.stillValid(player)) {
                menu.setSearchQuery(payload.query());
            }
        });
    }

    private static void handleOpenTerminal(OpenTerminalPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            NihilityActionService.openPortableTerminal(player);
        });
    }

    private NihilityNetwork() {
    }
}
