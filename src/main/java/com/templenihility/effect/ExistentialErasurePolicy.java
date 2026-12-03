package com.templenihility.effect;

/**
 * Pure deterministic policy for Nihility's rule-level Existential Erasure mechanics:
 * healing event cancellation, invulnerability-frame compression, and absorption stripping.
 */
public final class ExistentialErasurePolicy {
    public static final int FULL_CANCEL_EXISTENCE_STACKS = 4;
    public static final int IFRAME_ERASE_EXISTENCE_STACKS = 3;
    public static final float HEAL_REDUCTION_PER_STACK = 0.20F;
    public static final int ERASED_INVULN_CAP_TICKS = 11;
    public static final float ABSORPTION_STRIP_PER_HIT = 4.0F;

    private ExistentialErasurePolicy() {
    }

    public static boolean shouldCancelHealing(boolean hasZeroedEffect, boolean hasHealLock, int existenceStacks) {
        return hasZeroedEffect || hasHealLock || existenceStacks >= FULL_CANCEL_EXISTENCE_STACKS;
    }

    public static float computeRemainingHeal(float incomingHeal, boolean hasZeroedEffect,
                                             boolean hasHealLock, int existenceStacks) {
        if (incomingHeal <= 0.0F || shouldCancelHealing(hasZeroedEffect, hasHealLock, existenceStacks)) {
            return 0.0F;
        }
        int clamped = Math.max(0, Math.min(FULL_CANCEL_EXISTENCE_STACKS, existenceStacks));
        float mult = Math.max(0.0F, 1.0F - clamped * HEAL_REDUCTION_PER_STACK);
        return incomingHeal * mult;
    }

    public static int computeErasedInvulnerableTime(int currentInvulnTicks, boolean hasZeroedEffect, int existenceStacks) {
        if (currentInvulnTicks <= 0) {
            return 0;
        }
        if (!hasZeroedEffect && existenceStacks < IFRAME_ERASE_EXISTENCE_STACKS) {
            return currentInvulnTicks;
        }
        return Math.min(currentInvulnTicks, ERASED_INVULN_CAP_TICKS);
    }

    public static float computeRemainingAbsorption(float currentAbsorption, boolean hasZeroedEffect, int existenceStacks) {
        if (currentAbsorption <= 0.0F) {
            return 0.0F;
        }
        if (!hasZeroedEffect && existenceStacks < IFRAME_ERASE_EXISTENCE_STACKS) {
            return currentAbsorption;
        }
        return Math.max(0.0F, currentAbsorption - ABSORPTION_STRIP_PER_HIT);
    }
}
