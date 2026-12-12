package com.templenihility.energy;

/** Minecraft-free percentage rules for signed Void Power, Zero Equilibrium, and zeroing debt. */
public final class NegativeEntropyPolicy {
    public static final int ZERO_EQUILIBRIUM_BAND = 10;
    public static final double ZERO_EQUILIBRIUM_DAMAGE_MULTIPLIER = 1.22;
    public static final float ZERO_EQUILIBRIUM_ARMOR_REDUCTION_SCALE = 0.65F;

    public static boolean isNegativeDomain(int power) {
        return power < 0;
    }

    public static boolean isZeroEquilibrium(int power) {
        return power >= -ZERO_EQUILIBRIUM_BAND && power <= ZERO_EQUILIBRIUM_BAND;
    }

    public static double zeroEquilibriumDamageMultiplier(int power) {
        return isZeroEquilibrium(power) ? ZERO_EQUILIBRIUM_DAMAGE_MULTIPLIER : 1.0;
    }

    public static float zeroEquilibriumArmorReductionScale(int power) {
        return isZeroEquilibrium(power) ? ZERO_EQUILIBRIUM_ARMOR_REDUCTION_SCALE : 1.0F;
    }

    public static boolean crossedIntoNegativeDomain(int previousPower, int nextPower) {
        return previousPower >= 0 && nextPower < 0;
    }

    public static double damageMultiplier(int power, int maxPower) {
        if (!isNegativeDomain(power)) {
            return 1.0;
        }
        double ratio = Math.min(1.0, Math.abs((double) power) / Math.max(1.0, maxPower));
        return 1.0 + ratio * 0.45;
    }

    public static double incomingDamageMultiplier(int power, int maxPower) {
        if (!isNegativeDomain(power)) {
            return 1.0;
        }
        double ratio = Math.min(1.0, Math.abs((double) power) / Math.max(1.0, maxPower));
        return 1.0 + ratio * 0.20;
    }

    public static float zeroingDebtShieldFraction(int clearedDebt, int maxPower) {
        return Math.min(0.45F, (float) Math.max(0, clearedDebt) / Math.max(1, maxPower) * 0.45F);
    }

    public static int clampSigned(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private NegativeEntropyPolicy() {
    }
}
