package com.templenihility.stasis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VoidStasisPolicyTest {
    @org.junit.jupiter.api.Test
    void stasisImprintRequiresActiveFieldFrozenTargetAndEnergy() {
        org.junit.jupiter.api.Assertions.assertEquals(
            VoidStasisPolicy.StasisImprintResult.NOT_IN_STASIS,
            VoidStasisPolicy.evaluateStasisImprint(false, 2, true));
        org.junit.jupiter.api.Assertions.assertEquals(
            VoidStasisPolicy.StasisImprintResult.NO_FROZEN_ENTITY,
            VoidStasisPolicy.evaluateStasisImprint(true, 0, true));
        org.junit.jupiter.api.Assertions.assertEquals(
            VoidStasisPolicy.StasisImprintResult.INSUFFICIENT_ENERGY,
            VoidStasisPolicy.evaluateStasisImprint(true, 1, false));
        org.junit.jupiter.api.Assertions.assertEquals(
            VoidStasisPolicy.StasisImprintResult.SUCCESS,
            VoidStasisPolicy.evaluateStasisImprint(true, 1, true));
    }

    @Test
    void sphereContainmentMatchesExactRadiusBoundary() {
        assertTrue(VoidStasisPolicy.isInsideSphere(0, 0, 0, 3, 4, 0, 5.0));
        assertFalse(VoidStasisPolicy.isInsideSphere(0, 0, 0, 3.01, 4, 0, 5.0));
        assertFalse(VoidStasisPolicy.isInsideSphere(0, 0, 0, 0, 0, 0, 0.0));
    }

    @Test
    void freezesProjectilesFallingBlocksItemsAndNonBossMobsButExemptsPlayersAndSaintBoss() {
        assertTrue(VoidStasisPolicy.shouldFreezeEntityType(false, false, true, false, false, false, false));
        assertTrue(VoidStasisPolicy.shouldFreezeEntityType(false, false, false, true, false, false, false));
        assertTrue(VoidStasisPolicy.shouldFreezeEntityType(false, false, false, false, true, false, false));
        assertTrue(VoidStasisPolicy.shouldFreezeEntityType(false, false, false, false, false, true, false));

        assertFalse(VoidStasisPolicy.shouldFreezeEntityType(true, false, false, false, false, false, false));
        assertFalse(VoidStasisPolicy.shouldFreezeEntityType(false, true, true, false, false, false, false));
        assertFalse(VoidStasisPolicy.shouldFreezeEntityType(false, false, false, false, false, true, true));
    }

    @Test
    void clampStoredVelocityPreservesNormalVectorsAndCapsExtremeOrNonFiniteSpeeds() {
        double[] normal = VoidStasisPolicy.clampStoredVelocity(1.2, -0.4, 0.8);
        assertEquals(1.2, normal[0], 1e-6);
        assertEquals(-0.4, normal[1], 1e-6);
        assertEquals(0.8, normal[2], 1e-6);

        double[] capped = VoidStasisPolicy.clampStoredVelocity(30.0, 0.0, 0.0);
        assertEquals(VoidStasisPolicy.MAX_RESTORED_SPEED, capped[0], 1e-6);

        double[] bad = VoidStasisPolicy.clampStoredVelocity(Double.NaN, 1.0, 0.0);
        assertEquals(0.0, bad[0], 1e-6);
        assertEquals(0.0, bad[1], 1e-6);
    }

    @Test
    void boundaryRingOffsetPlacesPointsAtExpectedHorizontalRadius() {
        double[] off = VoidStasisPolicy.computeBoundaryRingOffset(0, 8, 6.0, 0.0);
        double horiz = Math.hypot(off[0], off[2]);
        assertEquals(6.0, horiz, 1e-6);
    }

    @Test
    void domainZoneAppliesViscosityInsteadOfHardFreezingMobs() {
        assertFalse(VoidStasisPolicy.shouldHardFreezeMobInZone((byte) 4, false));
        assertTrue(VoidStasisPolicy.shouldHardFreezeMobInZone((byte) 1, false));
        assertFalse(VoidStasisPolicy.shouldHardFreezeMobInZone((byte) 1, true));
        assertTrue(VoidStasisPolicy.shouldApplyDomainViscosity((byte) 4, true, false));
        assertFalse(VoidStasisPolicy.shouldApplyDomainViscosity((byte) 4, true, true));
        assertFalse(VoidStasisPolicy.shouldApplyDomainViscosity((byte) 1, true, false));
        assertTrue(VoidStasisPolicy.shouldApplyDomainViscosity((byte) 3, true, false));
        assertFalse(VoidStasisPolicy.shouldHardFreezeMobInZone((byte) 3, false));
        assertTrue(VoidStasisPolicy.viscosityDragForZone((byte) 3) < VoidStasisPolicy.viscosityDragForZone((byte) 4));
    }

    @Test
    void envoyAndBossesAreImmuneToSelfFreezingInVoidStasis() {
        assertTrue(VoidStasisPolicy.isStasisImmuneNihilityEntity(true, false));
        assertTrue(VoidStasisPolicy.isStasisImmuneNihilityEntity(false, true));
        assertFalse(VoidStasisPolicy.isStasisImmuneNihilityEntity(false, false));
    }

    @Test
    void negativeExistenceExpandsStasisLensRadiusAndDuration() {
        assertEquals(VoidStasisPolicy.LENS_RADIUS, VoidStasisPolicy.lensRadiusForPower(0), 1e-6);
        assertEquals(VoidStasisPolicy.LENS_RADIUS, VoidStasisPolicy.lensRadiusForPower(20), 1e-6);
        assertEquals(VoidStasisPolicy.LENS_OVERDRAFT_RADIUS, VoidStasisPolicy.lensRadiusForPower(-1), 1e-6);
        assertEquals(VoidStasisPolicy.LENS_DURATION_TICKS, VoidStasisPolicy.lensDurationForPower(10));
        assertEquals(VoidStasisPolicy.LENS_OVERDRAFT_DURATION_TICKS, VoidStasisPolicy.lensDurationForPower(-16));
    }

    @Test
    void interpolateRadiusShrinksSmoothlyAndClampsEndpoints() {
        assertEquals(12.0, VoidStasisPolicy.interpolateRadius(12.0, 2.0, 100L, 220L, 100L), 1e-6);
        assertEquals(7.0, VoidStasisPolicy.interpolateRadius(12.0, 2.0, 100L, 220L, 160L), 1e-6);
        assertEquals(2.0, VoidStasisPolicy.interpolateRadius(12.0, 2.0, 100L, 220L, 220L), 1e-6);
        assertEquals(2.0, VoidStasisPolicy.interpolateRadius(12.0, 2.0, 100L, 220L, 300L), 1e-6);
        assertEquals(6.0, VoidStasisPolicy.interpolateRadius(6.0, 6.0, 100L, 220L, 140L), 1e-6);
    }

    @Test
    void survivalPlayersAreAffectedByStasisWhileCreativeSpectatorAndFullVoidPhaseAreExempt() {
        assertTrue(VoidStasisPolicy.shouldAffectPlayerInStasis(false, false, false));
        assertFalse(VoidStasisPolicy.shouldAffectPlayerInStasis(true, false, false));
        assertFalse(VoidStasisPolicy.shouldAffectPlayerInStasis(false, true, false));
        assertFalse(VoidStasisPolicy.shouldAffectPlayerInStasis(false, false, true));

        // Full stasis (Anchor/Lens) imposes heavier drag than Collapse or Domain, and T3 4pc halves it.
        assertTrue(VoidStasisPolicy.playerMoveSpeedModifier((byte) 1, false)
            < VoidStasisPolicy.playerMoveSpeedModifier((byte) 3, false));
        assertTrue(VoidStasisPolicy.playerMoveSpeedModifier((byte) 3, false)
            < VoidStasisPolicy.playerMoveSpeedModifier((byte) 4, false));
        assertEquals(
            VoidStasisPolicy.playerMoveSpeedModifier((byte) 1, false) * 0.5,
            VoidStasisPolicy.playerMoveSpeedModifier((byte) 1, true),
            1e-6);
        assertEquals(2, VoidStasisPolicy.playerSlownessAmplifier((byte) 1, false));
        assertEquals(0, VoidStasisPolicy.playerSlownessAmplifier((byte) 1, true));
        assertTrue(VoidStasisPolicy.playerGravityModifier((byte) 1, false) < 0.0);
        assertTrue(VoidStasisPolicy.shouldDampPlayerEntryBurst(0.50));
        assertFalse(VoidStasisPolicy.shouldDampPlayerEntryBurst(0.04));
        assertFalse(VoidStasisPolicy.shouldDampPlayerEntryBurst(Double.NaN));
    }

    @Test
    void sanitizeFrozenRotationPreservesValidAnglesAndRejectsNonFinite() {
        assertEquals(137.5F, VoidStasisPolicy.sanitizeFrozenRotation(137.5F), 1e-6F);
        assertEquals(-42.25F, VoidStasisPolicy.sanitizeFrozenRotation(-42.25F), 1e-6F);
        assertEquals(0.0F, VoidStasisPolicy.sanitizeFrozenRotation(Float.NaN), 1e-6F);
        assertEquals(0.0F, VoidStasisPolicy.sanitizeFrozenRotation(Float.POSITIVE_INFINITY), 1e-6F);
    }

    @Test
    void multiTypeAndAuthorityTierHierarchySeparatesTimeStasisErasureAndOrder() {
        assertEquals(VoidStasisPolicy.DomainType.TIME_STASIS, VoidStasisPolicy.domainTypeForKind((byte) 1));
        assertEquals(VoidStasisPolicy.DomainType.TIME_STASIS, VoidStasisPolicy.domainTypeForKind((byte) 2));
        assertEquals(VoidStasisPolicy.DomainType.EXISTENCE_ERASURE, VoidStasisPolicy.domainTypeForKind((byte) 3));
        assertEquals(VoidStasisPolicy.DomainType.ORDER_VISCOSITY, VoidStasisPolicy.domainTypeForKind((byte) 4));

        // T3 Anchor genuinely hard-freezes T0 vanilla mobs, T1 Believer, AND T2 Follower!
        assertEquals(VoidStasisPolicy.AuthorityOutcome.HARD_FREEZE,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 0));
        assertEquals(VoidStasisPolicy.AuthorityOutcome.HARD_FREEZE,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 1));
        assertEquals(VoidStasisPolicy.AuthorityOutcome.HARD_FREEZE,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 2));
        // Same-tier (T3 Envoy in T3 Anchor) gets heavy viscosity; higher-tier (T4/T5) is immune!
        assertEquals(VoidStasisPolicy.AuthorityOutcome.VISCOSITY,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 3));
        assertEquals(VoidStasisPolicy.AuthorityOutcome.IMMUNE,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 4));
        assertEquals(VoidStasisPolicy.AuthorityOutcome.IMMUNE,
            VoidStasisPolicy.evaluateLivingOutcome(VoidStasisPolicy.DomainType.TIME_STASIS, 3, 5));

        // Player authority tier scales with real gear/state (0..5)
        assertEquals(0, VoidStasisPolicy.playerAuthorityTier(0, false, false, false, false));
        assertTrue(VoidStasisPolicy.playerAuthorityTier(3, false, false, false, false) >= 2);
        assertTrue(VoidStasisPolicy.playerAuthorityTier(3, true, false, false, false) >= 3);
        assertEquals(5, VoidStasisPolicy.playerAuthorityTier(0, false, false, true, false));
        assertEquals(5, VoidStasisPolicy.playerAuthorityTier(0, false, false, false, true));
    }

    @Test
    void timeStasisBlocksEnvironmentalTickDamageAndBanksCombatDamage() {
        // Zombies do not burn in sun, fire/lava/poison/wither/drown/suffocate are frozen inside TIME_STASIS
        assertTrue(VoidStasisPolicy.shouldBlockEnvironmentalTimeDamage(true, true));
        assertFalse(VoidStasisPolicy.shouldBlockEnvironmentalTimeDamage(false, true));
        assertFalse(VoidStasisPolicy.shouldBlockEnvironmentalTimeDamage(true, false));

        // Combat damage is banked inside TIME_STASIS and accumulates safely up to cap
        assertTrue(VoidStasisPolicy.shouldBankCombatDamage(true, true, false));
        assertFalse(VoidStasisPolicy.shouldBankCombatDamage(true, true, true));
        assertFalse(VoidStasisPolicy.shouldBankCombatDamage(false, true, false));
        assertEquals(25.0F, VoidStasisPolicy.accumulateBankedDamage(10.0F, 15.0F), 1e-4F);
        assertEquals(VoidStasisPolicy.MAX_BANKED_STASIS_DAMAGE,
            VoidStasisPolicy.accumulateBankedDamage(300.0F, 200.0F), 1e-4F);
    }

    @Test
    void deflectedProjectileFollowsLookAndBoostsSpeed() {
        double[] slowDeflect = VoidStasisPolicy.computeDeflectedVelocity(0.4, 0.0, 0.0, 0.0, 0.0, 2.0);
        assertEquals(0.0, slowDeflect[0], 1e-6);
        assertEquals(0.0, slowDeflect[1], 1e-6);
        assertEquals(VoidStasisPolicy.DEFLECT_MIN_SPEED, slowDeflect[2], 1e-6);

        double[] fastDeflect = VoidStasisPolicy.computeDeflectedVelocity(2.0, 0.0, 0.0, 0.0, 1.0, 0.0);
        assertEquals(0.0, fastDeflect[0], 1e-6);
        assertEquals(2.9, fastDeflect[1], 1e-6);
        assertEquals(0.0, fastDeflect[2], 1e-6);

        double[] capped = VoidStasisPolicy.computeDeflectedVelocity(10.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        assertEquals(VoidStasisPolicy.MAX_RESTORED_SPEED, capped[0], 1e-6);

        double[] safe = VoidStasisPolicy.computeDeflectedVelocity(Double.NaN, 0.0, 0.0, 0.0, 0.0, 0.0);
        assertTrue(Double.isFinite(safe[0]) && Double.isFinite(safe[1]) && Double.isFinite(safe[2]));
    }

    @Test
    void domainLawSubtitleKeysCoverAllDomainTypes() {
        assertEquals("hud.templenihility.law.time_stasis",
            VoidStasisPolicy.domainLawSubtitleKey(VoidStasisPolicy.DomainType.TIME_STASIS));
        assertEquals("hud.templenihility.law.existence_erasure",
            VoidStasisPolicy.domainLawSubtitleKey(VoidStasisPolicy.DomainType.EXISTENCE_ERASURE));
        assertEquals("hud.templenihility.law.order_viscosity",
            VoidStasisPolicy.domainLawSubtitleKey(VoidStasisPolicy.DomainType.ORDER_VISCOSITY));
    }
}
