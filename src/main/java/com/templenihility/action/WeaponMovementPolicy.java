package com.templenihility.action;

/**
 * Pure deterministic kinematics & targeting policy for Temple of Nihility weapon skills:
 *  - Dagger Shadow Backstab: small-cone 3D auto-lock along look vector -> safe rear-flank anchor
 *    behind the target's facing direction -> automatic yaw/pitch alignment + backstab strike.
 *  - Sword Zero Thrust: full 3D look-direction piercing dash (supports upward/downward pitch).
 */
public final class WeaponMovementPolicy {
    public static final double DAGGER_LOCK_RANGE = 9.5;
    public static final double DAGGER_LOCK_MIN_COS = 0.86; // ~30.6 degree cone around crosshair
    public static final double DAGGER_LOCK_MAX_LATERAL = 2.6;
    public static final double DAGGER_FREE_DASH_RANGE = 6.5;
    public static final double SWORD_THRUST_RANGE = 7.0;
    public static final float DAGGER_BACKSTAB_DAMAGE_MULT = 1.45F;
    public static final float SWORD_THRUST_DAMAGE_MULT = 1.15F;

    private WeaponMovementPolicy() {
    }

    /**
     * Scores a candidate target for Dagger small-cone auto-lock along the player's 3D look vector.
     * Lower positive score = better lock (tighter to crosshair & closer). Returns Double.NaN if outside cone/range.
     */
    public static double scoreBackstabCandidate(double eyeX, double eyeY, double eyeZ,
                                                double lookX, double lookY, double lookZ,
                                                double targetX, double targetY, double targetZ) {
        double lookLen = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (lookLen < 1.0E-6) {
            return Double.NaN;
        }
        double lx = lookX / lookLen;
        double ly = lookY / lookLen;
        double lz = lookZ / lookLen;

        double dx = targetX - eyeX;
        double dy = targetY - eyeY;
        double dz = targetZ - eyeZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 0.25 || distSq > DAGGER_LOCK_RANGE * DAGGER_LOCK_RANGE) {
            return Double.NaN;
        }
        double dist = Math.sqrt(distSq);
        double forwardDot = dx * lx + dy * ly + dz * lz;
        if (forwardDot <= 0.2) {
            return Double.NaN;
        }
        double cos = forwardDot / dist;
        if (cos < DAGGER_LOCK_MIN_COS) {
            return Double.NaN;
        }
        double perpSq = Math.max(0.0, distSq - forwardDot * forwardDot);
        if (perpSq > DAGGER_LOCK_MAX_LATERAL * DAGGER_LOCK_MAX_LATERAL) {
            return Double.NaN;
        }
        // Strongly favor tight crosshair alignment while breaking ties by proximity
        return (1.0 - cos) * 14.0 + dist * 0.28;
    }

    /**
     * Generates prioritized horizontal (dx, dz) offsets behind a target's facing direction (targetLookX, targetLookZ).
     * Order: direct 180° rear, then ±35° rear flanks, then ±65° flanks, then tighter rear fallback.
     */
    public static double[][] computeRearCandidateOffsets(double targetLookX, double targetLookZ, double standDistance) {
        double len = Math.hypot(targetLookX, targetLookZ);
        double bx = len > 1.0E-5 ? -targetLookX / len : 0.0;
        double bz = len > 1.0E-5 ? -targetLookZ / len : -1.0;
        double d = Math.max(0.85, standDistance);
        double[] anglesDeg = { 0.0, 35.0, -35.0, 65.0, -65.0, 0.0 };
        double[] scales = { 1.0, 1.0, 1.0, 0.95, 0.95, 0.72 };
        double[][] out = new double[anglesDeg.length][2];
        for (int i = 0; i < anglesDeg.length; i++) {
            double rad = Math.toRadians(anglesDeg[i]);
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);
            double rx = bx * cos - bz * sin;
            double rz = bx * sin + bz * cos;
            out[i][0] = rx * d * scales[i];
            out[i][1] = rz * d * scales[i];
        }
        return out;
    }

    /**
     * Computes Minecraft yaw & pitch degrees from (fromX, fromY, fromZ) looking directly at (toX, toY, toZ).
     */
    public static float[] computeYawPitchToward(double fromX, double fromY, double fromZ,
                                                double toX, double toY, double toZ) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        double horiz = Math.hypot(dx, dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.max(1.0E-4, horiz))));
        pitch = Math.max(-80.0F, Math.min(80.0F, pitch));
        return new float[] { yaw, pitch };
    }

    public static float computeBackstabStrikeDamage(double baseAttackDamage) {
        return (float) Math.max(9.0, baseAttackDamage * DAGGER_BACKSTAB_DAMAGE_MULT);
    }

    public static float computeSwordThrustDamage(double baseAttackDamage) {
        return (float) Math.max(8.5, baseAttackDamage * SWORD_THRUST_DAMAGE_MULT);
    }
}
