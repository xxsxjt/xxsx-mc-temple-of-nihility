package com.templenihility.entity;

/**
 * Pure deterministic policy for the T5 Nihility Saint's Phase 2 ("Spatial Collapse")
 * transition and pacing.
 */
public final class SaintPhase2Policy {
    public static final float PHASE2_TRIGGER_HP_RATIO = 0.50F;
    public static final float PHASE2_RESET_HP_RATIO = 0.92F;
    public static final int SPATIAL_SHEAR_INTERVAL_TICKS = 14;
    public static final double COLLAPSE_STASIS_RADIUS = 9.0;
    public static final int COLLAPSE_STASIS_TICKS = 60;
    public static final double TERMINUS_COLLAPSE_RADIUS = 8.5;
    public static final int TERMINUS_COLLAPSE_TICKS = 50;
    public static final int TERMINUS_COLLAPSE_PHASE2_TICKS = 65;

    private SaintPhase2Policy() {
    }

    public static boolean shouldEnterPhase2(float currentHealth, float maxHealth, boolean alreadyPhase2) {
        if (alreadyPhase2 || maxHealth <= 0.0F || currentHealth <= 0.0F) {
            return false;
        }
        return (currentHealth / maxHealth) <= PHASE2_TRIGGER_HP_RATIO;
    }

    public static boolean shouldResetPhase2(float currentHealth, float maxHealth, boolean combatActive, boolean alreadyPhase2) {
        if (!alreadyPhase2 || combatActive || maxHealth <= 0.0F) {
            return false;
        }
        return (currentHealth / maxHealth) >= PHASE2_RESET_HP_RATIO;
    }

    public static int terminusCollapseTicks(boolean phase2) {
        return phase2 ? TERMINUS_COLLAPSE_PHASE2_TICKS : TERMINUS_COLLAPSE_TICKS;
    }
}
