package com.templenihility.stasis;

/**
 * Pure deterministic physics & damage policy for Temple of Nihility's genuine
 * 3D Spatial Severing ("空间切割") system.
 *
 * <p>Spatial Severing is NOT a flat "+25% damage multiplier". Instead, spatial slashes
 * carve persistent 3D shear planes into world space that:
 * <ul>
 *   <li>Deal armor-bypassing Spatial Shear damage scaled by traversal speed, drag distance,
 *       and intersecting X-grid cuts whenever entities cross or are dragged across the plane.</li>
 *   <li>Physically sever hostile projectiles and interrupt enemy charge/dash momentum crossing the rift.</li>
 *   <li>Freeze at peak tension inside TIME_STASIS domains and snap shut simultaneously upon thaw,
 *       detonating intersecting cuts via Cross-Sever Collapse proportional to intersection angle.</li>
 * </ul>
 */
public final class SpatialSeveringPolicy {
    public static final int MAX_CUTS_PER_LEVEL = 32;
    public static final int MAX_SYNCED_CUTS = 24;
    public static final int DEFAULT_CUT_DURATION_TICKS = 52; // 2.6 seconds
    public static final float RIFT_RING_DURATION_MULT = 1.40F;
    public static final float NEGATIVE_EXISTENCE_WIDTH_BONUS = 0.30F;
    public static final long SHEAR_COOLDOWN_TICKS = 8L;
    public static final double SHEAR_PLANE_THICKNESS = 0.72;
    public static final double CROSS_INTERSECT_RADIUS = 1.85;
    public static final double CLOSURE_SQUEEZE_RADIUS = 2.35;
    public static final int PROJECTILE_SEVER_VP_REFUND = 3;
    public static final int FORCED_DETONATION_VP_PER_CUT = 4;
    public static final float FORCED_DETONATION_BONUS_MULT = 1.25F;
    public static final int SPATIAL_PARRY_VP_REWARD = 12;
    public static final float SPATIAL_PARRY_BOSS_RECOIL = 10.0F;
    public static final float ZERO_FRACTURE_BONUS_MULT = 1.45F;
    public static final int ZERO_FRACTURE_VP_REWARD = 8;
    public static final int DAGGER_PHANTOM_BLINK_VP = 4;
    public static final float DAGGER_PHANTOM_CD_REFUND_RATIO = 0.40F;

    private SpatialSeveringPolicy() {
    }

    public static int computeCutDurationTicks(int baseTicks, boolean hasRiftRing) {
        int safe = Math.max(12, baseTicks);
        return hasRiftRing ? Math.round(safe * RIFT_RING_DURATION_MULT) : safe;
    }

    public static float computeCutHalfWidth(float baseHalfWidth, boolean negativeExistence) {
        float safe = Math.max(0.45F, baseHalfWidth);
        return negativeExistence ? safe * (1.0F + NEGATIVE_EXISTENCE_WIDTH_BONUS) : safe;
    }

    /**
     * Exact squared distance from point P to 3D line segment AB.
     */
    public static double pointToSegmentDistanceSq(double px, double py, double pz,
                                                  double ax, double ay, double az,
                                                  double bx, double by, double bz) {
        double abx = bx - ax;
        double aby = by - ay;
        double abz = bz - az;
        double lenSq = abx * abx + aby * aby + abz * abz;
        if (lenSq <= 1.0E-8) {
            double dx = px - ax;
            double dy = py - ay;
            double dz = pz - az;
            return dx * dx + dy * dy + dz * dz;
        }
        double t = ((px - ax) * abx + (py - ay) * aby + (pz - az) * abz) / lenSq;
        t = Math.max(0.0, Math.min(1.0, t));
        double cx = ax + abx * t;
        double cy = ay + aby * t;
        double cz = az + abz * t;
        double dx = px - cx;
        double dy = py - cy;
        double dz = pz - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Signed distance from point P to plane passing through C with unit normal N.
     */
    public static double signedPlaneDistance(double px, double py, double pz,
                                             double cx, double cy, double cz,
                                             double nx, double ny, double nz) {
        return (px - cx) * nx + (py - cy) * ny + (pz - cz) * nz;
    }

    /**
     * Returns true when an entity crossed from one side of the spatial cut plane to the other
     * OR moved rapidly inside the active shear plane band.
     */
    public static boolean didTraverseCutPlane(double prevSignedDist, double currSignedDist,
                                              double distToAxisSq, double halfWidth, double moveDist) {
        double maxAxisDist = Math.max(0.6, halfWidth + 0.55);
        if (distToAxisSq > maxAxisDist * maxAxisDist) {
            return false;
        }
        boolean crossedSides = (prevSignedDist * currSignedDist <= 0.0)
            && (Math.abs(prevSignedDist) <= SHEAR_PLANE_THICKNESS * 2.2)
            && (Math.abs(currSignedDist) <= SHEAR_PLANE_THICKNESS * 2.2);
        if (crossedSides && moveDist >= 0.08) {
            return true;
        }
        return Math.abs(currSignedDist) <= SHEAR_PLANE_THICKNESS && moveDist >= 0.22;
    }

    /**
     * Sine of the 3D angle between two cut directions (1.0 = perpendicular X-cross, 0.0 = parallel).
     */
    public static double segmentCrossSinAngle(double ux, double uy, double uz,
                                              double vx, double vy, double vz) {
        double uLen = Math.sqrt(ux * ux + uy * uy + uz * uz);
        double vLen = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (uLen <= 1.0E-6 || vLen <= 1.0E-6) {
            return 0.0;
        }
        double cx = uy * vz - uz * vy;
        double cy = uz * vx - ux * vz;
        double cz = ux * vy - uy * vx;
        double crossLen = Math.sqrt(cx * cx + cy * cy + cz * cz);
        return Math.max(0.0, Math.min(1.0, crossLen / (uLen * vLen)));
    }

    /**
     * Spatial Shear damage when an entity crosses, is knocked into, or is dragged through a 3D cut plane.
     * Scales with traversal velocity, displacement distance, and intersecting X-grid cuts.
     */
    public static float computeShearDamage(double relativeSpeed, double traversedDist,
                                           int intersectingCuts, float attackerAtk,
                                           boolean zeroEquilibrium) {
        double safeSpeed = Double.isFinite(relativeSpeed) ? Math.max(0.0, relativeSpeed) : 0.0;
        double safeDist = Double.isFinite(traversedDist) ? Math.max(0.0, traversedDist) : 0.0;
        double speedFactor = Math.min(1.8, safeSpeed * 2.4);
        double dragFactor = Math.min(1.4, safeDist * 0.65);
        double crossMult = 1.0 + Math.min(3, Math.max(0, intersectingCuts)) * 0.35;
        double eqMult = zeroEquilibrium ? 1.22 : 1.0;
        double base = 3.5 + Math.max(4.0, attackerAtk) * 0.42;
        double raw = base * (0.65 + speedFactor * 0.45 + dragFactor * 0.40) * crossMult * eqMult;
        return (float) Math.max(4.0, Math.min(42.0, raw));
    }

    /**
     * Cross-Sever Spatial Collapse damage when intersecting 3D cut planes snap shut.
     * Perpendicular X-crosses (sinAngle -> 1.0) maximize spatial compression damage.
     */
    public static float computeCrossCollapseDamage(int intersectingCutCount, double crossSinAngle, float baseAtk) {
        int cuts = Math.max(1, Math.min(4, intersectingCutCount));
        double sinA = Double.isFinite(crossSinAngle) ? Math.max(0.0, Math.min(1.0, crossSinAngle)) : 0.5;
        double base = 5.0 + Math.max(4.0, baseAtk) * 0.52;
        double raw = base * (1.0 + (cuts - 1) * 0.38) * (0.68 + 0.52 * sinA);
        return (float) Math.max(5.5, Math.min(46.0, raw));
    }

    /**
     * Single-cut closure squeeze damage when a spatial fissure violently seals on a nearby target.
     */
    public static float computeClosureSqueezeDamage(double distToAxis, float baseAtk) {
        if (!Double.isFinite(distToAxis) || distToAxis > CLOSURE_SQUEEZE_RADIUS) {
            return 0.0F;
        }
        double proximity = 1.0 - Math.max(0.0, distToAxis) / CLOSURE_SQUEEZE_RADIUS;
        double raw = (3.0 + Math.max(4.0, baseAtk) * 0.34) * (0.55 + 0.65 * proximity);
        return (float) Math.max(3.0, Math.min(22.0, raw));
    }
}
