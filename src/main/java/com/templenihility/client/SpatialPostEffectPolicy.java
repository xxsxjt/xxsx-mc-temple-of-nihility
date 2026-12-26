package com.templenihility.client;

import com.templenihility.config.SpatialPostMode;

/**
 * Pure-JDK policy for spatial-shear post-processing backend selection, hysteresis,
 * continuous uniform targeting, per-frame exponential damping, and HUD polish curves.
 */
public final class SpatialPostEffectPolicy {
    public static final float ACTIVATION_THRESHOLD = 0.02F;
    public static final float ACTIVATION_EXIT_THRESHOLD = 0.012F;
    public static final float INTENSE_THRESHOLD = 0.55F;
    public static final float INTENSE_EXIT_THRESHOLD = 0.46F;

    public static final float ATTACK_DAMPING_RATE = 7.5F;
    public static final float RELEASE_DAMPING_RATE = 4.5F;
    public static final float RENDER_EPSILON = 0.002F;

    public static final float MAX_DESATURATE = 0.62F;
    public static final float MAX_VIGNETTE_DARKEN = 0.26F;

    public static final float VACUUM_TAG_FADE_START = 0.22F;
    public static final float VACUUM_TAG_FADE_FULL = 0.68F;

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

    public record UniformState(float lensStrength, float shearPixels, float desaturate, float collapseFactor) {
        public static final UniformState ZERO = new UniformState(0.0F, 0.0F, 0.0F, 0.0F);
        public static final UniformState MILD_ANCHOR = new UniformState(0.12F, 0.5F, 0.18F, 0.0F);
        public static final UniformState INTENSE_ANCHOR = new UniformState(0.26F, 1.1F, 0.38F, 0.35F);
        public static final UniformState COLLAPSE_ANCHOR = new UniformState(0.42F, 1.8F, 0.62F, 1.0F);

        public boolean isActive() {
            return lensStrength > RENDER_EPSILON
                || shearPixels > RENDER_EPSILON * 2.5F
                || desaturate > RENDER_EPSILON
                || collapseFactor > RENDER_EPSILON;
        }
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

    /**
     * Hysteresis-stabilized preset selector preventing rapid flickering across threshold boundaries.
     */
    public static Preset selectPresetWithHysteresis(Preset current, float effective, boolean nearCollapse) {
        Preset prev = current == null ? Preset.NONE : current;
        if (!Float.isFinite(effective)) {
            return Preset.NONE;
        }
        boolean active = prev == Preset.NONE
            ? effective > ACTIVATION_THRESHOLD
            : effective > ACTIVATION_EXIT_THRESHOLD;
        if (!active) {
            return Preset.NONE;
        }
        if (nearCollapse) {
            return Preset.COLLAPSE;
        }
        if (prev == Preset.INTENSE || prev == Preset.COLLAPSE) {
            return effective >= INTENSE_EXIT_THRESHOLD ? Preset.INTENSE : Preset.MILD;
        }
        return effective >= INTENSE_THRESHOLD ? Preset.INTENSE : Preset.MILD;
    }

    public static UniformState anchorForPreset(Preset preset) {
        if (preset == null) {
            return UniformState.ZERO;
        }
        return switch (preset) {
            case MILD -> UniformState.MILD_ANCHOR;
            case INTENSE -> UniformState.INTENSE_ANCHOR;
            case COLLAPSE -> UniformState.COLLAPSE_ANCHOR;
            case NONE -> UniformState.ZERO;
        };
    }

    /**
     * Computes continuous target shader uniforms interpolated smoothly across anchor points
     * (ZERO -> MILD -> INTENSE -> COLLAPSE) with no 3-tier hard jumps.
     */
    public static UniformState computeTargetUniforms(float effective, boolean nearCollapse) {
        if (!Float.isFinite(effective) || effective <= 0.0F) {
            return UniformState.ZERO;
        }
        float t = Math.max(0.0F, Math.min(1.0F, effective));
        if (nearCollapse) {
            if (t <= 0.30F) {
                float local = smoothstep01(t / 0.30F);
                UniformState base = lerpUniforms(UniformState.ZERO, UniformState.MILD_ANCHOR, local);
                return new UniformState(
                    base.lensStrength(),
                    base.shearPixels(),
                    base.desaturate(),
                    lerp(0.0F, UniformState.INTENSE_ANCHOR.collapseFactor(), local));
            }
            float local = smoothstep01((t - 0.30F) / 0.70F);
            UniformState start = new UniformState(
                UniformState.MILD_ANCHOR.lensStrength(),
                UniformState.MILD_ANCHOR.shearPixels(),
                UniformState.MILD_ANCHOR.desaturate(),
                UniformState.INTENSE_ANCHOR.collapseFactor());
            return lerpUniforms(start, UniformState.COLLAPSE_ANCHOR, local);
        }
        if (t <= 0.35F) {
            return lerpUniforms(UniformState.ZERO, UniformState.MILD_ANCHOR, smoothstep01(t / 0.35F));
        }
        return lerpUniforms(UniformState.MILD_ANCHOR, UniformState.INTENSE_ANCHOR, smoothstep01((t - 0.35F) / 0.65F));
    }

    /**
     * Frame-rate-independent exponential damping lerp from current to target uniforms.
     */
    public static UniformState dampUniforms(UniformState current, UniformState target, float dtSeconds) {
        UniformState cur = current == null ? UniformState.ZERO : current;
        UniformState tgt = target == null ? UniformState.ZERO : target;
        float dt = Float.isFinite(dtSeconds) ? Math.max(0.0F, Math.min(0.1F, dtSeconds)) : 0.016F;
        if (dt <= 0.0F) {
            return cur;
        }
        float lens = dampChannel(cur.lensStrength(), tgt.lensStrength(), dt);
        float shear = dampChannel(cur.shearPixels(), tgt.shearPixels(), dt);
        float desat = Math.min(MAX_DESATURATE, dampChannel(cur.desaturate(), tgt.desaturate(), dt));
        float collapse = dampChannel(cur.collapseFactor(), tgt.collapseFactor(), dt);
        UniformState next = new UniformState(lens, shear, desat, collapse);
        if (!tgt.isActive() && !next.isActive()) {
            return UniformState.ZERO;
        }
        return next;
    }

    /**
     * Computes monotonically decreasing alpha for each concentric feathered vignette layer
     * replacing solid 6-10px HUD border tape.
     */
    public static int featheredVignetteLayerAlpha(float frameIntensity, boolean collapse, int layerIndex, int layerCount) {
        if (!Float.isFinite(frameIntensity) || frameIntensity <= ACTIVATION_THRESHOLD
            || layerCount <= 0 || layerIndex < 0 || layerIndex >= layerCount) {
            return 0;
        }
        float clamped = Math.max(0.0F, Math.min(1.0F, frameIntensity));
        float falloff = 1.0F - ((float) layerIndex / (float) layerCount);
        float weight = falloff * falloff;
        float maxOuterAlpha = collapse ? 28.0F : 16.0F;
        return Math.max(0, Math.min(255, Math.round(clamped * maxOuterAlpha * weight)));
    }

    /**
     * Smooth fade-in alpha (0.0 -> 1.0) for the top-left vacuum domain HUD tag with no hard pop.
     */
    public static float vacuumTagAlpha(float intensity) {
        if (!Float.isFinite(intensity) || intensity <= VACUUM_TAG_FADE_START) {
            return 0.0F;
        }
        float t = Math.max(0.0F, Math.min(1.0F,
            (intensity - VACUUM_TAG_FADE_START) / (VACUUM_TAG_FADE_FULL - VACUUM_TAG_FADE_START)));
        return smoothstep01(t);
    }

    /**
     * Smooth 3-4 frame quadratic ease-out curve for energy change highlight on the Existence Scale HUD.
     */
    public static float energyFlashEaseOut(int flashTicks, float partialTick, int maxTicks) {
        if (flashTicks <= 0 || maxTicks <= 0) {
            return 0.0F;
        }
        float pt = Float.isFinite(partialTick) ? Math.max(0.0F, Math.min(1.0F, partialTick)) : 0.0F;
        float remaining = Math.max(0.0F, Math.min((float) maxTicks, (float) flashTicks - pt));
        float norm = remaining / (float) maxTicks;
        return norm * norm;
    }

    public static int lerpRgb(int fromRgb, int toRgb, float t) {
        float clamped = Float.isFinite(t) ? Math.max(0.0F, Math.min(1.0F, t)) : 0.0F;
        int r0 = (fromRgb >>> 16) & 0xFF;
        int g0 = (fromRgb >>> 8) & 0xFF;
        int b0 = fromRgb & 0xFF;
        int r1 = (toRgb >>> 16) & 0xFF;
        int g1 = (toRgb >>> 8) & 0xFF;
        int b1 = toRgb & 0xFF;
        int r = Math.round(r0 + (r1 - r0) * clamped);
        int g = Math.round(g0 + (g1 - g0) * clamped);
        int b = Math.round(b0 + (b1 - b0) * clamped);
        return (r << 16) | (g << 8) | b;
    }

    private static float dampChannel(float current, float target, float dt) {
        float rate = target >= current ? ATTACK_DAMPING_RATE : RELEASE_DAMPING_RATE;
        float alpha = 1.0F - (float) Math.exp(-rate * dt);
        float value = current + (target - current) * alpha;
        if (Math.abs(value - target) < 1.0e-4F) {
            return target;
        }
        return Math.max(0.0F, value);
    }

    private static UniformState lerpUniforms(UniformState a, UniformState b, float t) {
        return new UniformState(
            lerp(a.lensStrength(), b.lensStrength(), t),
            lerp(a.shearPixels(), b.shearPixels(), t),
            lerp(a.desaturate(), b.desaturate(), t),
            lerp(a.collapseFactor(), b.collapseFactor(), t));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smoothstep01(float x) {
        float c = Math.max(0.0F, Math.min(1.0F, x));
        return c * c * (3.0F - 2.0F * c);
    }

    private SpatialPostEffectPolicy() {
    }
}
