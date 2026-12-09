package com.templenihility.effect;

public final class VoidPhaseStateResolver {
    public static final double EXIT_COLLISION_DEFLATE = 1.0E-3;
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
     * Abyss Mantle crouch-slam may only prime during a genuine non-flying airborne dive.
     * Prevents false priming during creative flight, Void Phase (INTO_NIHILITY) descent,
     * swimming, climbing, or elytra flight.
     */
    public static boolean canPrimeAbyssSlam(boolean onGround, boolean flying, boolean noPhysics,
                                            boolean inWater, boolean fallFlying, boolean onClimbable,
                                            boolean shiftDown, double deltaY) {
        return !onGround && !flying && !noPhysics && !inWater && !fallFlying && !onClimbable
            && shiftDown && deltaY < -0.25;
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
