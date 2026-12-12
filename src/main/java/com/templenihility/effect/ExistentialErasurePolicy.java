package com.templenihility.effect;

/**
 * Pure deterministic policy for Nihility's rule-level Existential Erasure mechanics:
 * 4-stack defense erosion, conceptual vulnerability, healing cancellation,
 * invulnerability-frame compression, absorption stripping, and 4-stack Existential Collapse.
 */
public final class ExistentialErasurePolicy {
    public static final int FULL_CANCEL_EXISTENCE_STACKS = 4;
    public static final int IFRAME_ERASE_EXISTENCE_STACKS = 3;
    public static final float HEAL_REDUCTION_PER_STACK = 0.25F;
    public static final float ARMOR_EROSION_PER_STACK = 0.08F;
    public static final float VULNERABILITY_PER_STACK = 0.06F;
    public static final int ERASED_INVULN_CAP_TICKS = 11;
    public static final float ABSORPTION_STRIP_PER_HIT = 4.0F;
    public static final float COLLAPSE_MIN_DAMAGE = 6.0F;
    public static final float COLLAPSE_MAX_DAMAGE = 32.0F;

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

    /**
     * Scales target armor effectiveness downward by 8% per Existence Reduction stack (up to -32% at 4 stacks).
     */
    public static float armorReductionScaleForStacks(int existenceStacks) {
        int clamped = Math.max(0, Math.min(FULL_CANCEL_EXISTENCE_STACKS, existenceStacks));
        return Math.max(0.60F, 1.0F - clamped * ARMOR_EROSION_PER_STACK);
    }

    /**
     * Amplifies incoming Nihility damage by +6% per Existence Reduction stack (up to +24% at 4 stacks).
     */
    public static float vulnerabilityMultiplierForStacks(int existenceStacks) {
        int clamped = Math.max(0, Math.min(FULL_CANCEL_EXISTENCE_STACKS, existenceStacks));
        return 1.0F + clamped * VULNERABILITY_PER_STACK;
    }

    /**
     * Conceptual rupture burst triggered upon reaching 4 Existence Reduction stacks ("存在坍缩").
     */
    public static float computeExistentialCollapseDamage(float currentHealth, float maxHealth) {
        if (maxHealth <= 0.0F || !Float.isFinite(maxHealth)) {
            return COLLAPSE_MIN_DAMAGE;
        }
        float missing = Math.max(0.0F, maxHealth - Math.max(0.0F, currentHealth));
        float raw = 4.5F + missing * 0.14F;
        return Math.max(COLLAPSE_MIN_DAMAGE, Math.min(COLLAPSE_MAX_DAMAGE, raw));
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
