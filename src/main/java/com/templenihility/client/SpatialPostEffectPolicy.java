package com.templenihility.client;

import com.templenihility.config.SpatialPostMode;

/**
 * Pure-JDK policy for spatial-shear post-processing backend selection, intensity scaling,
 * HUD fallback boost, and post-effect preset selection.
 */
public final class SpatialPostEffectPolicy {
    public static final float ACTIVATION_THRESHOLD = 0.02F;
    public static final float INTENSE_THRESHOLD = 0.55F;

    public enum Backend {
        DISABLED,
        POST_PROCESS,
        GEOMETRY_FALLBACK
    }

    public enum Preset {
        NONE,
        MILD,
        INTENSE,
        COLLAPSE
    }

    public static Backend resolveBackend(SpatialPostMode mode, boolean shaderModActive, boolean runtimeFailed) {
        SpatialPostMode effectiveMode = mode == null ? SpatialPostMode.AUTO : mode;
        if (effectiveMode == SpatialPostMode.OFF) {
            return Backend.DISABLED;
        }
        if (runtimeFailed || (effectiveMode == SpatialPostMode.AUTO && shaderModActive)) {
            return Backend.GEOMETRY_FALLBACK;
        }
        return Backend.POST_PROCESS;
    }

    public static float effectiveIntensity(float raw, float strength) {
        if (!Float.isFinite(raw) || !Float.isFinite(strength) || raw <= ACTIVATION_THRESHOLD || strength <= 0.0F) {
            return 0.0F;
        }
        float clampedStrength = Math.max(0.0F, Math.min(1.5F, strength));
        return Math.max(0.0F, Math.min(1.0F, raw * clampedStrength));
    }

    public static float effectiveHudIntensity(float raw, float strength, boolean fallback) {
        float intensity = effectiveIntensity(raw, strength);
        if (intensity <= 0.0F) {
            return 0.0F;
        }
        return fallback ? Math.min(1.0F, intensity * 1.15F) : intensity;
    }

    public static Preset selectPreset(float effective, boolean nearCollapse) {
        if (!Float.isFinite(effective) || effective <= ACTIVATION_THRESHOLD) {
            return Preset.NONE;
        }
        if (nearCollapse) {
            return Preset.COLLAPSE;
        }
        return effective >= INTENSE_THRESHOLD ? Preset.INTENSE : Preset.MILD;
    }

    private SpatialPostEffectPolicy() {
    }
}
