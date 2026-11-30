package com.templenihility.energy;

/** Minecraft-free percentage rules for signed Void Power and zeroing debt. */
public final class NegativeEntropyPolicy {
    public static boolean isNegativeDomain(int power) {
        return power < 0;
    }

    public static double damageMultiplier(int power, int maxPower) {
        if (!isNegativeDomain(power)) {
            return 1.0;
        }
        double ratio = Math.min(1.0, Math.abs((double) power) / Math.max(1.0, maxPower));
        return 1.0 + ratio * 0.60;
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
