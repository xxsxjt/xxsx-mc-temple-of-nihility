package com.templenihility.effect;

public final class VoidPhaseStateResolver {
    public static final double EXIT_COLLISION_DEFLATE = 1.0E-3;
    public static final double MIN_ABYSS_SLAM_FALL_DISTANCE = 2.5;
    public static final double MIN_ABYSS_SLOW_FALL_DISTANCE = 2.2;
    public static final double MIN_CLOAK_SLOW_FALL_DISTANCE = 1.8;
    public static final double ABYSS_SLOW_FALL_SPEED_CAP = -0.42;
    public static final double CLOAK_SLOW_FALL_SPEED_CAP = -0.48;
    public static final double[] EXACT_XZ_VERTICAL_LIFTS = {
        0.125, 0.25, 0.5, 0.75, 1.0, 1.5, 2.0
    };

    public record Snapshot(boolean mayFly, boolean flying, boolean noGravity,
                           boolean noPhysics, boolean invisible) {
    }

    public record RestoredState(boolean mayFly, boolean flying, boolean noGravity,
                                boolean noPhysics, boolean invisible) {
    }

    public static RestoredState resolve(Snapshot snapshot, boolean spectator,
                                        boolean currentMayFly, boolean currentFlying,
                                        boolean hasVanillaInvisibility) {
        boolean mayFly = spectator ? currentMayFly : snapshot.mayFly();
        boolean flying = spectator ? currentFlying : snapshot.mayFly() && snapshot.flying();
        return new RestoredState(
            mayFly,
            flying,
            snapshot.noGravity(),
            spectator || snapshot.noPhysics(),
            snapshot.invisible() || hasVanillaInvisibility
        );
    }

    public static boolean restoreWeakInvisibility(boolean wasInvisible, boolean hasVanillaInvisibility) {
        return wasInvisible || hasVanillaInvisibility;
    }

    /**
     * Only invoke safe-exit unstuck relocation if the player is genuinely embedded in solid blocks
     * (i.e. even a slightly deflated bounding box still intersects solid geometry), never when
     * merely grazing a floor, slab, carpet, or wall edge.
     */
    public static boolean shouldRelocateOnPhaseExit(boolean noPhysics, boolean clientSide,
                                                    boolean deflatedBoxCollisionFree) {
        return !noPhysics && !clientSide && !deflatedBoxCollisionFree;
    }

    /**
     * Legacy overload retained for compatibility; assumes sufficient fall distance.
     */
    public static boolean canPrimeAbyssSlam(boolean onGround, boolean flying, boolean noPhysics,
                                            boolean inWater, boolean fallFlying, boolean onClimbable,
                                            boolean shiftDown, double deltaY) {
        return canPrimeAbyssSlam(onGround, flying, noPhysics, inWater, fallFlying, onClimbable,
            shiftDown, deltaY, MIN_ABYSS_SLAM_FALL_DISTANCE);
    }

    /**
     * Abyss Mantle crouch-slam may only prime during a genuine non-flying airborne dive
     * after falling past normal jump height (fallDistance >= 2.5 blocks).
     * Prevents false priming during regular jumping, double-hops, creative flight, Void Phase,
     * swimming, climbing, or elytra flight.
     */
    public static boolean canPrimeAbyssSlam(boolean onGround, boolean flying, boolean noPhysics,
                                            boolean inWater, boolean fallFlying, boolean onClimbable,
                                            boolean shiftDown, double deltaY, double fallDistance) {
        return !onGround && !flying && !noPhysics && !inWater && !fallFlying && !onClimbable
            && shiftDown && deltaY < -0.32 && fallDistance >= MIN_ABYSS_SLAM_FALL_DISTANCE;
    }

    /**
     * Passive Abyss Mantle slow-fall only activates on client/fall-reset during a genuine fall
     * past normal jump height (> 2.2 blocks) and never interferes with normal sprint-jumping.
     */
    public static boolean shouldApplyAbyssMantleSlowFall(boolean onGround, boolean flying, boolean noPhysics,
                                                         boolean inWater, boolean fallFlying, boolean onClimbable,
                                                         boolean shiftDown, double deltaY, double fallDistance) {
        return !onGround && !flying && !noPhysics && !inWater && !fallFlying && !onClimbable
            && !shiftDown && fallDistance >= MIN_ABYSS_SLOW_FALL_DISTANCE
            && deltaY < ABYSS_SLOW_FALL_SPEED_CAP;
    }

    /**
     * Passive Void Cloak slow-fall only activates during a genuine fall past normal jump height.
     */
    public static boolean shouldApplyCloakSlowFall(boolean onGround, boolean flying, boolean noPhysics,
                                                   boolean inWater, boolean fallFlying, boolean onClimbable,
                                                   double deltaY, double fallDistance) {
        return !onGround && !flying && !noPhysics && !inWater && !fallFlying && !onClimbable
            && fallDistance >= MIN_CLOAK_SLOW_FALL_DISTANCE && deltaY < CLOAK_SLOW_FALL_SPEED_CAP;
    }

    /**
     * Sneak-glide on Void Cloak activates cleanly while airborne and descending.
     */
    public static boolean shouldApplyCloakGlide(boolean onGround, boolean flying, boolean noPhysics,
                                                boolean inWater, boolean fallFlying, boolean onClimbable,
                                                boolean shiftDown, double deltaY, double fallDistance) {
        return !onGround && !flying && !noPhysics && !inWater && !fallFlying && !onClimbable
            && shiftDown && deltaY < -0.10 && fallDistance >= 1.2;
    }

    /**
     * Clears any stale primed Abyss Slam state if the player enters flight, phase, water, climb, or elytra.
     */
    public static boolean shouldCancelPrimedAbyssSlam(boolean flying, boolean noPhysics,
                                                      boolean inWater, boolean fallFlying,
                                                      boolean onClimbable) {
        return flying || noPhysics || inWater || fallFlying || onClimbable;
    }

    private VoidPhaseStateResolver() {
    }
}
