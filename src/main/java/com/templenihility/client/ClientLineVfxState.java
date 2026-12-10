package com.templenihility.client;

import com.templenihility.network.LineVfxPayload;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Client-side ring buffer of active 3D Nihility line-geometry effects.
 */
public final class ClientLineVfxState {
    private static final int MAX_ACTIVE = 96;

    public record ActiveBurst(
        byte kind,
        double x0, double y0, double z0,
        double x1, double y1, double z1,
        float radius,
        long startTick,
        int durationTicks,
        byte variant
    ) {
        public float progress(double currentTick) {
            return (float) Math.max(0.0, Math.min(1.0, (currentTick - startTick) / Math.max(1.0, durationTicks)));
        }
    }

    private static final List<ActiveBurst> BURSTS = new ArrayList<>();

    private ClientLineVfxState() {
    }

    public static void add(LineVfxPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        synchronized (BURSTS) {
            if (BURSTS.size() >= MAX_ACTIVE) {
                BURSTS.remove(0);
            }
            BURSTS.add(new ActiveBurst(
                payload.kind(),
                payload.x0(), payload.y0(), payload.z0(),
                payload.x1(), payload.y1(), payload.z1(),
                Math.max(0.25F, payload.radius()),
                now,
                Math.max(3, payload.durationTicks()),
                payload.variant()
            ));
        }
    }

    public static List<ActiveBurst> snapshotAndPrune(double currentTick) {
        synchronized (BURSTS) {
            if (BURSTS.isEmpty()) {
                return List.of();
            }
            Iterator<ActiveBurst> it = BURSTS.iterator();
            while (it.hasNext()) {
                ActiveBurst b = it.next();
                if (currentTick - b.startTick > b.durationTicks() + 1.0) {
                    it.remove();
                }
            }
            return List.copyOf(BURSTS);
        }
    }

    public static void reset() {
        synchronized (BURSTS) {
            BURSTS.clear();
        }
    }
}
