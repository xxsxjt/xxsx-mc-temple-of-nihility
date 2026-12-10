package com.templenihility.effect;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class VoidPhaseStateResolverTest {
    @Test
    void phaseExitNeverTeleportsWhenDeflatedBoxIsClear() {
        assertFalse(VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, false, true));
        assertFalse(VoidPhaseStateResolver.shouldRelocateOnPhaseExit(true, false, false));
        assertFalse(VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, true, false));
        assertTrue(VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, false, false));
    }

    @Test
    void abyssSlamRequiresGenuineFallAndNeverPrimesOnNormalJumpsOrFlight() {
        assertFalse(VoidPhaseStateResolver.canPrimeAbyssSlam(false, false, false, false, false, false, true, -0.40, 1.2));
        assertTrue(VoidPhaseStateResolver.canPrimeAbyssSlam(false, false, false, false, false, false, true, -0.40, 3.0));
        assertFalse(VoidPhaseStateResolver.canPrimeAbyssSlam(false, true, false, false, false, false, true, -0.40, 3.5));
        assertFalse(VoidPhaseStateResolver.canPrimeAbyssSlam(false, false, true, false, false, false, true, -0.40, 3.5));
        assertTrue(VoidPhaseStateResolver.shouldCancelPrimedAbyssSlam(true, false, false, false, false));
        assertTrue(VoidPhaseStateResolver.shouldCancelPrimedAbyssSlam(false, true, false, false, false));
    }

    @Test
    void abyssMantleAndCloakSlowFallIgnoreNormalJumpsAndOnlyEngageOnRealFalls() {
        // Normal 1.25-block jump reaches vy ~ -0.45 with fallDistance ~ 1.2 -> MUST NOT engage!
        assertFalse(VoidPhaseStateResolver.shouldApplyAbyssMantleSlowFall(
            false, false, false, false, false, false, false, -0.45, 1.2));
        assertFalse(VoidPhaseStateResolver.shouldApplyCloakSlowFall(
            false, false, false, false, false, false, -0.50, 1.2));
        // Genuine fall past threshold engages cleanly
        assertTrue(VoidPhaseStateResolver.shouldApplyAbyssMantleSlowFall(
            false, false, false, false, false, false, false, -0.48, 2.5));
        assertTrue(VoidPhaseStateResolver.shouldApplyCloakSlowFall(
            false, false, false, false, false, false, -0.55, 2.0));
        // Sneaking disables Abyss Mantle slow-fall so player can dive cleanly
        assertFalse(VoidPhaseStateResolver.shouldApplyAbyssMantleSlowFall(
            false, false, false, false, false, false, true, -0.60, 4.0));
    }

    @Test
    void survivalRestoresOriginalAbilities() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(false, false, false, false, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, false);
        assertEquals(new VoidPhaseStateResolver.RestoredState(false, false, false, false, false), restored);
    }

    @Test
    void externalFlightPermissionSurvivesPhase() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(true, true, true, true, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, false);
        assertEquals(new VoidPhaseStateResolver.RestoredState(true, true, true, true, false), restored);
    }

    @Test
    void mayFlyDoesNotForceFlyingAfterRestore() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(true, false, false, false, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, false);
        assertEquals(new VoidPhaseStateResolver.RestoredState(true, false, false, false, false), restored);
    }

    @Test
    void spectatorKeepsCurrentFlightAndCollision() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(false, false, false, false, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, true, true, true, false);
        assertEquals(new VoidPhaseStateResolver.RestoredState(true, true, false, true, false), restored);
    }

    @Test
    void vanillaInvisibilityIsPreserved() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(false, false, false, false, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, true);
        assertEquals(new VoidPhaseStateResolver.RestoredState(false, false, false, false, true), restored);
    }

    @Test
    void weakPhaseInvisibilityRestoresPreviousVisibility() {
        assertFalse(VoidPhaseStateResolver.restoreWeakInvisibility(false, false));
        assertTrue(VoidPhaseStateResolver.restoreWeakInvisibility(true, false));
    }

    @Test
    void weakPhaseInvisibilityPreservesVanillaInvisibilityEffect() {
        assertTrue(VoidPhaseStateResolver.restoreWeakInvisibility(false, true));
    }

    @Test
    void fullPhaseRestoresSavedInvisibilityAlongsideVanillaEffect() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(true, true, true, true, false);
        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, true);
        assertEquals(new VoidPhaseStateResolver.RestoredState(true, true, true, true, true), restored);
    }
}
