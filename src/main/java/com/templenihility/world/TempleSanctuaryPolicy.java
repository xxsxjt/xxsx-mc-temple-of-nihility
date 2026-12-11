package com.templenihility.world;

/**
 * Pure, deterministic gameplay policy for interactive Nihility Temple architecture
 * (Sanctuary Pillar Resonance & Surge) and Boss Arena Environmental Resonance Nodes.
 */
public final class TempleSanctuaryPolicy {
    public static final long RESONANCE_WINDOW_TICKS = 600L;
    public static final int RESONANCE_REQUIRED_NODES = 3;
    public static final long SANCTUARY_SURGE_DURATION_TICKS = 2400L;
    public static final double SANCTUARY_SURGE_RADIUS = 28.0;
    public static final long SANCTUARY_VP_REGEN_INTERVAL_TICKS = 40L;
    public static final int SANCTUARY_VP_REGEN_AMOUNT = 2;
    public static final int SANCTUARY_AUTHORITY_BONUS = 1;
    public static final int GUIDE_RAY_SEARCH_RADIUS = 22;

    public static final long ARENA_NODE_INTERVAL_TICKS = 160L;
    public static final long ARENA_NODE_LIFETIME_TICKS = 140L;
    public static final double ARENA_NODE_ORBIT_RADIUS = 7.5;
    public static final double ARENA_NODE_SHATTER_REACH = 3.5;
    public static final double ARENA_NODE_CLOSE_OVERRIDE = 2.2;
    public static final float ARENA_NODE_FEEDBACK_DAMAGE_ENVOY = 14.0F;
    public static final float ARENA_NODE_FEEDBACK_DAMAGE_SAINT = 20.0F;
    public static final int ARENA_NODE_VP_REWARD = 25;
    public static final int ARENA_NODE_STAGGER_TICKS = 50;

    private TempleSanctuaryPolicy() {
    }

    public static boolean shouldActivateSanctuarySurge(int uniqueLinkedNodes, long elapsedSinceFirstTicks) {
        return uniqueLinkedNodes >= RESONANCE_REQUIRED_NODES
            && elapsedSinceFirstTicks >= 0L
            && elapsedSinceFirstTicks <= RESONANCE_WINDOW_TICKS;
    }

    public static boolean isSanctuarySurgeActive(long nowTick, long expiresAtTick, double distSqToCenter) {
        return nowTick < expiresAtTick
            && Double.isFinite(distSqToCenter)
            && distSqToCenter >= 0.0
            && distSqToCenter <= SANCTUARY_SURGE_RADIUS * SANCTUARY_SURGE_RADIUS;
    }

    public static int effectiveAuthorityTierWithSurge(int baseTier, boolean surgeActive) {
        int clamped = Math.max(0, Math.min(5, baseTier));
        return surgeActive ? Math.min(5, clamped + SANCTUARY_AUTHORITY_BONUS) : clamped;
    }

    public static boolean shouldSpawnArenaNode(boolean bossHasCombatTarget, boolean hasActiveNode, long ticksSinceLastSpawn) {
        return bossHasCombatTarget && !hasActiveNode && ticksSinceLastSpawn >= ARENA_NODE_INTERVAL_TICKS;
    }

    /**
     * Golden-angle stepped perimeter offset so consecutive arena resonance nodes
     * always crystallize at fresh tactical angles around the boss.
     */
    public static double[] computeArenaNodeOffset(int sequenceIndex, double radius) {
        double safeRadius = Math.max(2.5, radius);
        double angle = (sequenceIndex * 2.39996322972865332) % (Math.PI * 2.0);
        return new double[]{
            Math.cos(angle) * safeRadius,
            Math.sin(angle) * safeRadius
        };
    }

    public static boolean canShatterArenaNode(double distSq, double lookDot) {
        if (!Double.isFinite(distSq) || distSq < 0.0) {
            return false;
        }
        if (distSq <= ARENA_NODE_CLOSE_OVERRIDE * ARENA_NODE_CLOSE_OVERRIDE) {
            return true;
        }
        return distSq <= ARENA_NODE_SHATTER_REACH * ARENA_NODE_SHATTER_REACH
            && Double.isFinite(lookDot)
            && lookDot >= 0.25;
    }

    public static float feedbackDamageForBossTier(int bossTier) {
        return bossTier >= 5 ? ARENA_NODE_FEEDBACK_DAMAGE_SAINT : ARENA_NODE_FEEDBACK_DAMAGE_ENVOY;
    }
}
