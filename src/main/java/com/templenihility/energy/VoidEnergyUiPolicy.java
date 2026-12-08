package com.templenihility.energy;

/**
 * Pure policy for Void Energy Station world-state charge tiers, GUI bar scaling,
 * and server-authoritative player/station energy transfers.
 */
public final class VoidEnergyUiPolicy {
    public static final int TRANSFER_STEP = 50;
    public static final int MAX_CHARGE_LEVEL = 3;

    private VoidEnergyUiPolicy() {
    }

    public static int chargeLevelFor(int energy, int maxEnergy) {
        if (energy <= 0 || maxEnergy <= 0) {
            return 0;
        }
        double ratio = Math.min(1.0, (double) energy / (double) maxEnergy);
        if (ratio >= 0.85) {
            return 3;
        }
        if (ratio >= 0.40) {
            return 2;
        }
        return 1;
    }

    public static int lightLevelFor(boolean isPrism, int chargeLevel) {
        int clamped = Math.max(0, Math.min(MAX_CHARGE_LEVEL, chargeLevel));
        return isPrism ? (6 + clamped * 2) : (4 + clamped * 3);
    }

    public static int percent(int energy, int maxEnergy) {
        if (energy <= 0 || maxEnergy <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round((energy * 100.0) / maxEnergy)));
    }

    public static int fillPixels(int energy, int maxEnergy, int barWidth) {
        if (energy <= 0 || maxEnergy <= 0 || barWidth <= 0) {
            return 0;
        }
        int scaled = (int) Math.round((Math.min(energy, maxEnergy) * (double) barWidth) / maxEnergy);
        return Math.max(1, Math.min(barWidth, scaled));
    }

    public static int computeExtractToPlayer(int blockEnergy, int playerPower, int playerMaxPower, int requested) {
        if (blockEnergy <= 0 || requested <= 0) {
            return 0;
        }
        int room = Math.max(0, playerMaxPower - playerPower);
        return Math.min(requested, Math.min(blockEnergy, room));
    }

    public static int computeDepositFromPlayer(int blockEnergy, int blockMaxEnergy, int playerPower, int requested) {
        if (playerPower <= 0 || requested <= 0 || blockMaxEnergy <= 0) {
            return 0;
        }
        int room = Math.max(0, blockMaxEnergy - blockEnergy);
        return Math.min(requested, Math.min(playerPower, room));
    }
}
