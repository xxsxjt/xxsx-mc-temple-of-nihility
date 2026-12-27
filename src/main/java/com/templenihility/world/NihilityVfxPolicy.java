package com.templenihility.world;

import java.util.Map;

/**
 * Pure-JDK policy for Temple of Nihility VFX cadence, spatial rift tremor envelopes,
 * and high-frequency shared sound pitch/cooldown throttling.
 */
public final class NihilityVfxPolicy {
    public static final int FIELD_PULSE_INTERVAL_TICKS = 12;
    public static final int FIELD_PULSE_DURATION_TICKS = 10;

    public static final float SHARED_SFX_MIN_PITCH = 0.75F;
    public static final float SHARED_SFX_MAX_PITCH = 1.30F;
    public static final int SHARED_SFX_COOLDOWN_TICKS = 3;
    private static final int MAX_THROTTLE_ENTRIES = 256;

    private NihilityVfxPolicy() {
    }

    public static boolean shouldEmitFieldPulse(int age) {
        return age >= 0 && age % FIELD_PULSE_INTERVAL_TICKS == 0;
    }

    public static float clampSharedSfxPitch(float pitch) {
        if (!Float.isFinite(pitch)) {
            return 1.0F;
        }
        return Math.max(SHARED_SFX_MIN_PITCH, Math.min(SHARED_SFX_MAX_PITCH, pitch));
    }

    /**
     * Enforces a short tick-window throttle so repeated high-frequency SFX do not stack in the same tick.
     */
    public static boolean shouldEmitSharedSfx(Map<String, Long> lastEmitTicks, String key,
                                              long currentTick, int cooldownTicks) {
        if (lastEmitTicks == null || key == null || cooldownTicks <= 0) {
            return true;
        }
        Long previous = lastEmitTicks.get(key);
        if (previous != null) {
            long delta = currentTick - previous;
            if (delta >= 0L && delta < cooldownTicks) {
                return false;
            }
        }
        if (lastEmitTicks.size() >= MAX_THROTTLE_ENTRIES) {
            lastEmitTicks.clear();
        }
        lastEmitTicks.put(key, currentTick);
        return true;
    }

    /**
     * Smooth low-frequency eased tremor envelope for persistent spatial cuts, replacing stiff high-frequency jitter.
     */
    public static double computeSpatialCutTremor(double currentTick, float ageRatio, boolean hostile, boolean frozen) {
        if (frozen || !Double.isFinite(currentTick) || !Float.isFinite(ageRatio)) {
            return 0.0;
        }
        float age = Math.max(0.0F, Math.min(1.0F, ageRatio));
        double easeIn = smoothstep01(age / 0.18F);
        double easeOut = 1.0 - 0.55 * smoothstep01((age - 0.78F) / 0.22F);
        double lateSwell = 0.70 + 0.30 * smoothstep01((age - 0.62F) / 0.26F);
        double freq = hostile ? 0.56 : 0.34;
        double maxAmp = hostile ? 0.026 : 0.014;
        double wave = Math.sin(currentTick * freq) * (0.76 + 0.24 * Math.cos(currentTick * freq * 0.5));
        return wave * maxAmp * easeIn * easeOut * lateSwell;
    }

    private static double smoothstep01(float x) {
        float c = Math.max(0.0F, Math.min(1.0F, x));
        return c * c * (3.0 - 2.0 * c);
    }
}
