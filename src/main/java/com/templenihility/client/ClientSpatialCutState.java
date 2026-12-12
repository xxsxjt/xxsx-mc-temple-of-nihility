package com.templenihility.client;

import com.templenihility.network.SpatialCutSyncPayload;
import com.templenihility.network.SpatialCutSyncPayload.CutEntry;
import java.util.List;

public final class ClientSpatialCutState {
    private static volatile List<CutEntry> activeCuts = List.of();

    private ClientSpatialCutState() {
    }

    public static void applySync(SpatialCutSyncPayload payload) {
        activeCuts = payload == null ? List.of() : payload.cuts();
    }

    public static List<CutEntry> activeCuts() {
        return activeCuts;
    }

    public static void reset() {
        activeCuts = List.of();
    }
}
