package com.templenihility.stasis;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpatialSeveringPolicyTest {
    @Test
    void riftRingExtendsDurationAndNegativeExistenceWidensCut() {
        assertEquals(52, SpatialSeveringPolicy.computeCutDurationTicks(52, false));
        assertEquals(73, SpatialSeveringPolicy.computeCutDurationTicks(52, true));
        assertEquals(1.0F, SpatialSeveringPolicy.computeCutHalfWidth(1.0F, false), 1.0E-4F);
        assertEquals(1.30F, SpatialSeveringPolicy.computeCutHalfWidth(1.0F, true), 1.0E-4F);
    }

    @Test
    void pointToSegmentDistanceMatchesExactGeometry() {
        assertEquals(0.0, SpatialSeveringPolicy.pointToSegmentDistanceSq(2.0, 0.0, 0.0, 0.0, 0.0, 0.0, 4.0, 0.0, 0.0), 1.0E-6);
        assertEquals(9.0, SpatialSeveringPolicy.pointToSegmentDistanceSq(2.0, 3.0, 0.0, 0.0, 0.0, 0.0, 4.0, 0.0, 0.0), 1.0E-6);
        assertEquals(4.0, SpatialSeveringPolicy.pointToSegmentDistanceSq(6.0, 0.0, 0.0, 0.0, 0.0, 0.0, 4.0, 0.0, 0.0), 1.0E-6);
    }

    @Test
    void planeCrossingAndVelocityTriggerShear() {
        // Crossing from -0.4 to +0.3 near axis with movement 0.7 -> triggers!
        assertTrue(SpatialSeveringPolicy.didTraverseCutPlane(-0.4, 0.3, 0.2, 1.2, 0.7));
        // Stationary entity sitting near plane -> does not spam shear
        assertFalse(SpatialSeveringPolicy.didTraverseCutPlane(0.1, 0.12, 0.2, 1.2, 0.02));
        // Far away from cut axis -> never triggers
        assertFalse(SpatialSeveringPolicy.didTraverseCutPlane(-0.4, 0.3, 25.0, 1.2, 0.7));
    }

    @Test
    void perpendicularXCrossMaximizesSinAngleAndCollapseDamage() {
        double perp = SpatialSeveringPolicy.segmentCrossSinAngle(1, 0, 0, 0, 0, 1);
        double parallel = SpatialSeveringPolicy.segmentCrossSinAngle(1, 0, 0, 2, 0, 0);
        assertEquals(1.0, perp, 1.0E-5);
        assertEquals(0.0, parallel, 1.0E-5);

        float perpDmg = SpatialSeveringPolicy.computeCrossCollapseDamage(2, perp, 12.0F);
        float parDmg = SpatialSeveringPolicy.computeCrossCollapseDamage(2, parallel, 12.0F);
        assertTrue(perpDmg > parDmg, "Perpendicular X-cross must deal more spatial collapse damage than parallel");
        assertTrue(perpDmg >= 5.5F && perpDmg <= 46.0F);
    }

    @Test
    void shearDamageScalesWithVelocityDragAndEquilibriumWithinCaps() {
        float slow = SpatialSeveringPolicy.computeShearDamage(0.15, 0.25, 0, 10.0F, false);
        float fastDraggedCrossEq = SpatialSeveringPolicy.computeShearDamage(0.95, 1.6, 2, 14.0F, true);
        assertTrue(fastDraggedCrossEq > slow);
        assertTrue(slow >= 4.0F);
        assertTrue(fastDraggedCrossEq <= 42.0F);
    }

    @Test
    void closureSqueezeDecaysWithDistanceAndRespectsBounds() {
        float center = SpatialSeveringPolicy.computeClosureSqueezeDamage(0.1, 12.0F);
        float edge = SpatialSeveringPolicy.computeClosureSqueezeDamage(2.1, 12.0F);
        float outside = SpatialSeveringPolicy.computeClosureSqueezeDamage(3.0, 12.0F);
        assertTrue(center > edge);
        assertTrue(edge >= 3.0F);
        assertEquals(0.0F, outside, 1.0E-6F);
    }

    @Test
    void forcedDetonationAndSpatialParryConstantsAreBalancedAndPositive() {
        assertTrue(SpatialSeveringPolicy.FORCED_DETONATION_VP_PER_CUT > 0);
        assertTrue(SpatialSeveringPolicy.FORCED_DETONATION_BONUS_MULT > 1.0F);
        assertTrue(SpatialSeveringPolicy.SPATIAL_PARRY_VP_REWARD >= 8);
        assertTrue(SpatialSeveringPolicy.SPATIAL_PARRY_BOSS_RECOIL >= 6.0F);
    }

    @Test
    void zeroFractureAndPhantomBlinkConstantsAreBalanced() {
        assertTrue(SpatialSeveringPolicy.ZERO_FRACTURE_BONUS_MULT > SpatialSeveringPolicy.FORCED_DETONATION_BONUS_MULT);
        assertTrue(SpatialSeveringPolicy.ZERO_FRACTURE_VP_REWARD >= 6);
        assertTrue(SpatialSeveringPolicy.DAGGER_PHANTOM_BLINK_VP > 0);
        assertTrue(SpatialSeveringPolicy.DAGGER_PHANTOM_CD_REFUND_RATIO > 0.0F
            && SpatialSeveringPolicy.DAGGER_PHANTOM_CD_REFUND_RATIO <= 0.60F);
    }
}
