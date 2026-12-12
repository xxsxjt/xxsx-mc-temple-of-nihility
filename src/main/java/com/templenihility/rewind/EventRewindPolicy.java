package com.templenihility.rewind;

/**
 * Pure deterministic policy for Event Rewind ("事件退回") and Negative Existence overdraft.
 *
 * <p>When armed by the Zero Pendulum, an incoming heavy or lethal impact is rewound
 * as if it never happened, shifting the wielder's Existence Scale downward (even into
 * Negative Existence debt down to {@link #REWIND_NEGATIVE_FLOOR}).
 */
public final class EventRewindPolicy {

    public static final int WINDOW_TICKS = 120; // 6 seconds armed window
    public static final int COOLDOWN_TICKS = 240; // 12 seconds cooldown
    public static final int EXISTENCE_COST = 24;
    public static final int REWIND_NEGATIVE_FLOOR = -50;
    public static final float MIN_TRIGGER_DAMAGE = 6.0F;
    public static final int RECLAMATION_INTERVAL_TICKS = 80;
    public static final int RECLAMATION_STEP = 4;
    public static final double REWIND_SHELL_RADIUS = 4.2;
    public static final int REWIND_SHELL_TICKS = 24;
    public static final double REWIND_ECHO_MAX_DISTANCE = 16.0;

    private EventRewindPolicy() {
    }

    /**
     * Determines whether an incoming damage event should be rewound as unhappened.
     */
    public static boolean shouldRewindHit(boolean armed, float incomingDamage,
                                          float currentHealth, boolean bypassesInvulnerability) {
        if (!armed || bypassesInvulnerability || incomingDamage <= 0.0F || !Float.isFinite(incomingDamage)) {
            return false;
        }
        return incomingDamage >= MIN_TRIGGER_DAMAGE || incomingDamage >= currentHealth;
    }

    /**
     * Computes post-rewind Existence Scale, permitting controlled plunge into Negative Existence.
     */
    public static int computeRewoundExistence(int currentExistence, int allowedMinExistence) {
        int floor = Math.min(allowedMinExistence, REWIND_NEGATIVE_FLOOR);
        long next = (long) currentExistence - EXISTENCE_COST;
        return (int) Math.max(floor, next);
    }

    /**
     * Evaluates whether the player is within the Zero Equilibrium band (-5..+5).
     */
    public static boolean isZeroEquilibrium(int existence) {
        return existence >= -10 && existence <= 10;
    }

    /**
     * Evaluates whether passive world Existential Reclamation should nudge negative debt toward 0.
     */
    public static int computeReclaimedExistence(int currentExistence, long gameTime) {
        if (currentExistence >= 0 || gameTime % RECLAMATION_INTERVAL_TICKS != 0L) {
            return currentExistence;
        }
        return Math.min(0, currentExistence + RECLAMATION_STEP);
    }

    /**
     * Emits a spatial-echo particle tether back to the armed anchor when the player moved
     * a readable distance within REWIND_ECHO_MAX_DISTANCE blocks.
     */
    public static boolean shouldEmitAnchorEcho(double distanceSq) {
        return Double.isFinite(distanceSq)
            && distanceSq >= 0.36
            && distanceSq <= REWIND_ECHO_MAX_DISTANCE * REWIND_ECHO_MAX_DISTANCE;
    }
}
