package com.templenihility.client;

import com.templenihility.network.SpatialCutSyncPayload;
import com.templenihility.network.SpatialCutSyncPayload.CutEntry;
import java.util.List;

/** Client-side cache of live 3D Spatial Cut planes with automatic stale-sync expiry. */
public final class ClientSpatialCutState {
    private static volatile List<CutEntry> activeCuts = List.of();
    private static volatile long lastSyncMillis = 0L;

    private ClientSpatialCutState() {
    }

    public static void applySync(SpatialCutSyncPayload payload) {
        activeCuts = payload == null ? List.of() : payload.cuts();
        lastSyncMillis = System.currentTimeMillis();
    }

    public static List<CutEntry> activeCuts() {
        if (!activeCuts.isEmpty() && System.currentTimeMillis() - lastSyncMillis > 3500L) {
            activeCuts = List.of();
        }
        return activeCuts;
    }

    public static void reset() {
        activeCuts = List.of();
        lastSyncMillis = 0L;
    }
}
