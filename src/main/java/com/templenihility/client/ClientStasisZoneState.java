package com.templenihility.client;

import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import com.templenihility.network.StasisZoneSyncPayload;
import com.templenihility.stasis.VoidStasisPolicy;
import java.util.ArrayList;
import java.util.List;

/**
 * Client-side cache of active nearby Void Stasis & Spatial Collapse zones.
 */
public final class ClientStasisZoneState {
    private static volatile List<ZoneView> activeZones = List.of();
    private static volatile long lastSyncMillis = 0L;

    private ClientStasisZoneState() {
    }

    public static void applySync(StasisZoneSyncPayload payload) {
        if (payload == null || payload.zones().isEmpty()) {
            activeZones = List.of();
            lastSyncMillis = System.currentTimeMillis();
            return;
        }
        List<ZoneView> views = new ArrayList<>(payload.zones().size());
        for (StasisZoneSyncPayload.ZoneEntry entry : payload.zones()) {
            views.add(new ZoneView(entry.x(), entry.y(), entry.z(), entry.radius(), entry.kind()));
        }
        activeZones = List.copyOf(views);
        lastSyncMillis = System.currentTimeMillis();
    }

    public static List<ZoneView> activeZones() {
        // Expire stale zones automatically if server stops syncing for > 3 seconds
        if (!activeZones.isEmpty() && System.currentTimeMillis() - lastSyncMillis > 3500L) {
            activeZones = List.of();
        }
        return activeZones;
    }

    public static boolean isPointInStasis(double x, double y, double z) {
        List<ZoneView> zones = activeZones();
        for (int i = 0; i < zones.size(); i++) {
            ZoneView zone = zones.get(i);
            if (!SpatialDistortionPolicy.doesKindApplyStasis(zone.kind())) {
                continue;
            }
            if (VoidStasisPolicy.isInsideSphere(zone.x(), zone.y(), zone.z(), x, y, z, zone.radius())) {
                return true;
            }
        }
        return false;
    }

    public static void reset() {
        activeZones = List.of();
        lastSyncMillis = 0L;
    }
}
