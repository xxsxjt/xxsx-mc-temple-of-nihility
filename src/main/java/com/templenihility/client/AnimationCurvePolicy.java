package com.templenihility.client;

/**
 * Pure frame-rate-independent animation math for Temple of Nihility creatures and first-person weapons.
 * Replaces linear/sine snap transitions with exponential damping, spring-damper inertia,
 * 4-phase martial combat swing envelopes, figure-8 gait bob, and staggered seraphic wing cascades.
 */
public final class AnimationCurvePolicy {
    private static final float PI = (float) Math.PI;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private AnimationCurvePolicy() {
    }

    /** Frame-rate-independent exponential smoothing from current toward target. */
    public static float damp(float current, float target, float lambda, float dtSeconds) {
        if (!Float.isFinite(current)) {
            return Float.isFinite(target) ? target : 0.0F;
        }
        if (!Float.isFinite(target)) {
            return current;
        }
        if (dtSeconds <= 0.0F || lambda <= 0.0F) {
            return current;
        }
        float clampedDt = Math.min(0.25F, dtSeconds);
        float alpha = 1.0F - (float) Math.exp(-lambda * clampedDt);
        return current + (target - current) * alpha;
    }

    /** Shortest-arc angular damping in radians. */
    public static float dampAngle(float currentRad, float targetRad, float lambda, float dtSeconds) {
        if (!Float.isFinite(currentRad)) {
            return Float.isFinite(targetRad) ? targetRad : 0.0F;
        }
        float diff = wrapRadians(targetRad - currentRad);
        return currentRad + diff * (1.0F - (float) Math.exp(-Math.max(0.0F, lambda) * Math.min(0.25F, Math.max(0.0F, dtSeconds))));
    }

    public static float wrapRadians(float rad) {
        float wrapped = (rad + PI) % TWO_PI;
        if (wrapped < 0.0F) {
            wrapped += TWO_PI;
        }
        return wrapped - PI;
    }

    /**
     * Semi-implicit spring-damper integration step returning [nextPos, nextVel].
     * Clamps dt <= 0.05s to guarantee unconditional stability across frame hitches.
     */
    public static float[] springStep(float pos, float vel, float target,
                                     float stiffness, float damping, float dtSeconds) {
        float dt = Math.max(0.0F, Math.min(0.05F, dtSeconds));
        if (dt <= 0.0F) {
            return new float[] { pos, vel };
        }
        float accel = (target - pos) * stiffness - vel * damping;
        float nextVel = vel + accel * dt;
        float nextPos = pos + nextVel * dt;
        if (!Float.isFinite(nextPos) || !Float.isFinite(nextVel)) {
            return new float[] { target, 0.0F };
        }
        return new float[] { nextPos, nextVel };
    }

    /**
     * 4-phase martial strike envelope on t in [0, 1]:
     *  - 0.00..0.22: anticipation coil (pulls negative to -0.24)
     *  - 0.22..0.44: explosive easeOutExpo strike snap (-0.24 -> +1.08 slight overshoot)
     *  - 0.44..0.58: weighty hit-stop / impact hold (1.08 -> 0.96)
     *  - 0.58..1.00: smooth easeInOutCubic follow-through back to 0.0
     */
    public static float combatSwingEnvelope(float t) {
        float c = clamp01(t);
        if (c < 0.22F) {
            float p = c / 0.22F;
            return -0.24F * (float) Math.sin(p * PI * 0.5F);
        }
        if (c < 0.44F) {
            float p = (c - 0.22F) / 0.22F;
            float expo = p >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -10.0 * p);
            return -0.24F + 1.32F * expo;
        }
        if (c < 0.58F) {
            float p = (c - 0.44F) / 0.14F;
            return 1.08F - 0.12F * p;
        }
        float p = (c - 0.58F) / 0.42F;
        float recover = easeInOutCubic(p);
        return 0.96F * (1.0F - recover);
    }

    /**
     * Organic figure-8 walk gait bob returning [xOffset, yOffset, rollDegrees].
     * Weapon weight (0.65 dagger .. 1.45 greatsword) scales amplitude and inertial lag.
     */
    public static float[] figureEightWalkBob(float walkPos, float walkSpeed, float weaponWeight) {
        float spd = Math.max(0.0F, Math.min(1.35F, walkSpeed));
        float w = Math.max(0.55F, Math.min(1.60F, weaponWeight));
        float phase = walkPos * 0.6662F;
        float bobX = (float) Math.sin(phase) * 0.032F * spd * w;
        float bobY = -Math.abs((float) Math.cos(phase)) * 0.026F * spd * w
            + (float) Math.sin(phase * 2.0F - 0.45F) * 0.008F * spd;
        float rollDeg = (float) Math.sin(phase - 0.35F) * 2.2F * spd * w;
        return new float[] { bobX, bobY, rollDeg };
    }

    /**
     * Staggered organic wave for multi-pair seraphic wings (upper=0, mid=1, lower=2).
     * Creates a cascading wave from shoulder outward rather than rigid synchronized flapping.
     */
    public static float staggeredWingWave(float ageTicks, int pairIndex, float freq, float amp) {
        float phaseDelay = pairIndex * 0.58F;
        float primary = (float) Math.sin(ageTicks * freq - phaseDelay);
        float harmonic = (float) Math.sin(ageTicks * freq * 2.0F - phaseDelay * 1.4F) * 0.22F;
        return (primary + harmonic) * amp;
    }

    public static float easeOutExpo(float x) {
        float c = clamp01(x);
        return c >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -10.0 * c);
    }

    public static float easeOutBack(float x) {
        float c = clamp01(x);
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float inv = c - 1.0F;
        return 1.0F + c3 * inv * inv * inv + c1 * inv * inv;
    }

    public static float easeInOutCubic(float x) {
        float c = clamp01(x);
        return c < 0.5F
            ? 4.0F * c * c * c
            : 1.0F - (float) Math.pow(-2.0F * c + 2.0F, 3.0) * 0.5F;
    }

    public static float clamp01(float x) {
        return Math.max(0.0F, Math.min(1.0F, x));
    }
}
