package com.templenihility.entity;

/**
 * Pure deterministic policy for T4/T5 survival boss summoning (reusable seal + partial boss-drop/material
 * offering + Void Power cost strictly below boss drop yield), Collapse Sigil apex relic,
 * and Saint's Halo Trophy sanctuary aura.
 */
public final class BossProgressionPolicy {
    public static final double ENVOY_DUPLICATE_CHECK_RADIUS = 18.0;
    public static final double SAINT_DUPLICATE_CHECK_RADIUS = 28.0;
    public static final double ENVOY_SUMMON_DOME_RADIUS = 6.5;
    public static final int ENVOY_SUMMON_DOME_TICKS = 55;
    public static final double SAINT_SUMMON_DOME_RADIUS = 9.0;
    public static final int SAINT_SUMMON_DOME_TICKS = 70;
    public static final double SUMMON_FORWARD_DISTANCE = 5.0;
    public static final int ALTAR_RESONANCE_HORIZONTAL_RADIUS = 6;
    public static final int ALTAR_RESONANCE_VERTICAL_RADIUS = 3;

    // Reusable Boss Summon Ritual Costs (strictly lower than guaranteed boss drops to form a rewarding combat loop):
    // Grand Envoy drops: 3-6 shards, 1-2 crystals, 1 order_astrolabe_core (+8% nihility_core)
    public static final int ENVOY_SUMMON_CRYSTAL_COST = 1;
    public static final int ENVOY_SUMMON_SHARD_COST = 2;
    public static final int ENVOY_SUMMON_ENERGY_COST = 25;

    // Living Saint drops: 6-10 shards, 2-4 crystals, 1-2 saint_heart, 1 terminus_halo_shard (+25% nihility_core)
    public static final int SAINT_SUMMON_CRYSTAL_COST = 1;
    public static final int SAINT_SUMMON_SHARD_COST = 3;
    public static final int SAINT_SUMMON_CATALYST_COST = 1; // 1x order_astrolabe_core OR saint_heart OR nihility_core
    public static final int SAINT_SUMMON_ENERGY_COST = 40;

    public static final int COLLAPSE_SIGIL_COOLDOWN_TICKS = 280;
    public static final int COLLAPSE_SIGIL_ENERGY_COST = 22;
    public static final double COLLAPSE_SIGIL_CAST_DISTANCE = 5.5;
    public static final double COLLAPSE_SIGIL_START_RADIUS = 7.5;
    public static final double COLLAPSE_SIGIL_END_RADIUS = 3.0;
    public static final int COLLAPSE_SIGIL_DURATION_TICKS = 90;
    public static final float COLLAPSE_SIGIL_BASE_DAMAGE = 10.0F;
    public static final float COLLAPSE_SIGIL_OVERDRAFT_DAMAGE = 14.0F;

    public static final double TROPHY_SANCTUARY_RADIUS = 10.0;
    public static final double TROPHY_DOME_RADIUS = 4.8;
    public static final int TROPHY_PULSE_INTERVAL_TICKS = 40;
    public static final int TROPHY_POWER_RESTORE = 4;

    public record SummonCost(int crystals, int shards, int catalystCount, int voidPower) {
    }

    private BossProgressionPolicy() {
    }

    public static SummonCost summonCost(boolean saint) {
        return summonCost(saint, false);
    }

    /**
     * When invoked within 6 blocks of a built Zeroing Altar (tier >= 1), altar resonance halves
     * Void Power cost and reduces Nihility Shard offering by 1.
     */
    public static SummonCost summonCost(boolean saint, boolean nearZeroingAltar) {
        int crystals = saint ? SAINT_SUMMON_CRYSTAL_COST : ENVOY_SUMMON_CRYSTAL_COST;
        int shards = saint ? SAINT_SUMMON_SHARD_COST : ENVOY_SUMMON_SHARD_COST;
        int catalyst = saint ? SAINT_SUMMON_CATALYST_COST : 0;
        int power = saint ? SAINT_SUMMON_ENERGY_COST : ENVOY_SUMMON_ENERGY_COST;
        if (nearZeroingAltar) {
            shards = Math.max(1, shards - 1);
            power = Math.max(10, power / 2);
        }
        return new SummonCost(crystals, shards, catalyst, power);
    }

    public static boolean hasRequiredOfferings(boolean saint, int availableCrystals, int availableShards, int availableCatalysts) {
        return hasRequiredOfferings(summonCost(saint, false), availableCrystals, availableShards, availableCatalysts);
    }

    public static boolean hasRequiredOfferings(SummonCost cost, int availableCrystals, int availableShards, int availableCatalysts) {
        return availableCrystals >= cost.crystals()
            && availableShards >= cost.shards()
            && availableCatalysts >= cost.catalystCount();
    }

    public static double duplicateCheckRadius(boolean saint) {
        return saint ? SAINT_DUPLICATE_CHECK_RADIUS : ENVOY_DUPLICATE_CHECK_RADIUS;
    }

    public static double summonDomeRadius(boolean saint) {
        return saint ? SAINT_SUMMON_DOME_RADIUS : ENVOY_SUMMON_DOME_RADIUS;
    }

    public static int summonDomeTicks(boolean saint) {
        return saint ? SAINT_SUMMON_DOME_TICKS : ENVOY_SUMMON_DOME_TICKS;
    }

    public static float collapseSigilDamage(int postCastVoidPower) {
        return postCastVoidPower < 0 ? COLLAPSE_SIGIL_OVERDRAFT_DAMAGE : COLLAPSE_SIGIL_BASE_DAMAGE;
    }

    /**
     * Computes next Void Power after a Saint's Halo Trophy sanctuary pulse.
     * Gently lifts Negative Existence debt toward 0 and restores positive Void Power up to maxPower.
     */
    public static int trophyNextPower(int currentPower, int maxPower) {
        int clampedMax = Math.max(1, maxPower);
        if (currentPower < 0) {
            return Math.min(0, currentPower + TROPHY_POWER_RESTORE);
        }
        if (currentPower >= clampedMax) {
            return currentPower;
        }
        return Math.min(clampedMax, currentPower + TROPHY_POWER_RESTORE);
    }
}
