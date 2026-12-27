package com.templenihility.client.particle;

/**
 * Pure-JDK aesthetic & lighting curves for {@link NihilityParticle}:
 * continuous grayscale ramps, smooth CHAOS ease-in/decay envelopes, and
 * ambient-blended packed light coords (preserving high brightness only for core glow).
 */
public final class NihilityParticlePolicy {
    public static final int FULLBRIGHT = 0xF000F0;

    private NihilityParticlePolicy() {
    }

    /**
     * Samples a continuous achromatic luminance tone in [0, 1] for each particle style,
     * eliminating binary black/white hard cuts.
     */
    public static float sampleLuminance(String styleName, float u, double ySpeed) {
        float t = clamp01(u);
        return switch (styleName) {
            case "MOTE" -> lerp(0.76F, 0.92F, t);
            case "RIPPLE" -> lerp(0.80F, 0.90F, t);
            case "SHARD" -> lerp(0.64F, 0.94F, t);
            case "ABYSS" -> lerp(0.16F, 0.62F, t);
            case "CHAOS" -> lerp(0.20F, 0.86F, t);
            case "VOID_SLASH" -> lerp(0.38F, 0.95F, t);
            case "ZERO_SIGIL" -> ySpeed < -0.001
                ? lerp(0.14F, 0.44F, t)
                : lerp(0.42F, 0.88F, t);
            default -> lerp(0.45F, 0.85F, t);
        };
    }

    /**
     * Converts continuous luminance to strictly achromatic cool-slate RGB (channel spread <= 0.04).
     */
    public static float[] toneToAchromaticRgb(float luminance) {
        float l = clamp01(luminance);
        float r = clamp01(l - 0.015F);
        float g = l;
        float b = clamp01(l + 0.02F);
        return new float[] { r, g, b };
    }

    /**
     * Smooth ease-in / gentle decay size multiplier for CHAOS particles (replaces pow(sin(age*0.65)) twitching).
     */
    public static float chaosSizeFactor(float progress) {
        float p = clamp01(progress);
        float easeIn = smoothstep01(p / 0.28F);
        float tail = 1.0F - smoothstep01((p - 0.35F) / 0.65F);
        return 0.68F + 0.36F * easeIn * (0.45F + 0.55F * tail);
    }

    /**
     * Smooth ease-in / quadratic decay alpha envelope for CHAOS particles (no high-frequency flicker).
     */
    public static float chaosAlphaFade(float progress) {
        float p = clamp01(progress);
        float fadeIn = 0.35F + 0.65F * smoothstep01(p / 0.16F);
        float fadeOut = (1.0F - p) * (1.0F - p * 0.35F);
        return clamp01(fadeIn * fadeOut);
    }

    /**
     * Determines whether a particle qualifies as a bright/core glow emitter.
     * Dark ash/abyss/chaos smoke particles must never be forced to FULLBRIGHT.
     */
    public static boolean isCoreGlow(String styleName, float luminance) {
        return switch (styleName) {
            case "VOID_SLASH", "ZERO_SIGIL" -> luminance >= 0.72F;
            case "MOTE", "RIPPLE" -> luminance >= 0.84F;
            case "SHARD" -> luminance >= 0.86F;
            default -> false;
        };
    }

    /**
     * Blends ambient packed Minecraft light ((sky << 20) | (block << 4)) with particle luminance.
     * Dark particles follow ambient lighting with a gentle capped lift instead of flat FULLBRIGHT;
     * only bright core-glow particles reach high/full self-illumination.
     */
    public static int blendPackedLight(int ambientPackedLight, float luminance, boolean coreGlow) {
        int ambBlock = (ambientPackedLight >>> 4) & 0xF;
        int ambSky = (ambientPackedLight >>> 20) & 0xF;
        float l = clamp01(luminance);

        if (coreGlow) {
            int minGlow = l >= 0.88F ? 15 : 13;
            int outBlock = Math.max(ambBlock, minGlow);
            int outSky = Math.max(ambSky, minGlow);
            return (outSky << 20) | (outBlock << 4);
        }

        // Non-core / dark particles stay grounded in scene lighting with modest luminance-scaled lift.
        int blockLift = Math.round(l * 4.0F);
        int skyLift = Math.round(l * 3.0F);
        int cap = l < 0.40F ? 11 : 13;
        int outBlock = Math.min(15, Math.max(ambBlock, Math.min(cap, ambBlock + blockLift)));
        int outSky = Math.min(15, Math.max(ambSky, Math.min(cap, ambSky + skyLift)));
        return (outSky << 20) | (outBlock << 4);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        if (!Float.isFinite(v)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static float smoothstep01(float x) {
        float c = clamp01(x);
        return c * c * (3.0F - 2.0F * c);
    }
}
