package com.templenihility.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VoidPhaseStateResolverTest {
    @org.junit.jupiter.api.Test
    void phaseExitNeverTeleportsWhenDeflatedBoxIsClear() {
        org.junit.jupiter.api.Assertions.assertFalse(
            VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, false, true));
        org.junit.jupiter.api.Assertions.assertFalse(
            VoidPhaseStateResolver.shouldRelocateOnPhaseExit(true, false, false));
        org.junit.jupiter.api.Assertions.assertFalse(
            VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, true, false));
        org.junit.jupiter.api.Assertions.assertTrue(
            VoidPhaseStateResolver.shouldRelocateOnPhaseExit(false, false, false));
    }

    @org.junit.jupiter.api.Test
    void abyssSlamDoesNotPrimeDuringFlightOrVoidPhase() {
        org.junit.jupiter.api.Assertions.assertTrue(
            VoidPhaseStateResolver.canPrimeAbyssSlam(false, false, false, false, false, false, true, -0.4));
        org.junit.jupiter.api.Assertions.assertFalse(
            VoidPhaseStateResolver.canPrimeAbyssSlam(false, true, false, false, false, false, true, -0.4));
        org.junit.jupiter.api.Assertions.assertFalse(
            VoidPhaseStateResolver.canPrimeAbyssSlam(false, false, true, false, false, false, true, -0.4));
        org.junit.jupiter.api.Assertions.assertTrue(
            VoidPhaseStateResolver.shouldCancelPrimedAbyssSlam(true, false, false, false, false));
        org.junit.jupiter.api.Assertions.assertTrue(
            VoidPhaseStateResolver.shouldCancelPrimedAbyssSlam(false, true, false, false, false));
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
        assertEquals(false, VoidPhaseStateResolver.restoreWeakInvisibility(false, false));
        assertEquals(true, VoidPhaseStateResolver.restoreWeakInvisibility(true, false));
    }

    @Test
    void weakPhaseInvisibilityPreservesVanillaInvisibilityEffect() {
        assertEquals(true, VoidPhaseStateResolver.restoreWeakInvisibility(false, true));
    }

    @Test
    void fullPhaseRestoresSavedInvisibilityAlongsideVanillaEffect() {
        var snapshot = new VoidPhaseStateResolver.Snapshot(true, true, true, true, false);

        var restored = VoidPhaseStateResolver.resolve(snapshot, false, true, true, true);

        assertEquals(new VoidPhaseStateResolver.RestoredState(true, true, true, true, true), restored);
    }
}
