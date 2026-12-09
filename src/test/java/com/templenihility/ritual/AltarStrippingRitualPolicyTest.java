package com.templenihility.ritual;

import static org.junit.jupiter.api.Assertions.*;
import com.templenihility.ritual.AltarStrippingRitualPolicy.StrippingStage;
import org.junit.jupiter.api.Test;

class AltarStrippingRitualPolicyTest {
    @org.junit.jupiter.api.Test
    void zeroStateImprintStrippingRequiresTierThreeAndSixtyPower() {
        var target = AltarStrippingRitualPolicy.StrippingTarget.ZERO_STATE_IMPRINT;
        org.junit.jupiter.api.Assertions.assertFalse(
            AltarStrippingRitualPolicy.canStartStripping(true, 2, 100, false, target));
        org.junit.jupiter.api.Assertions.assertFalse(
            AltarStrippingRitualPolicy.canStartStripping(true, 3, 59, false, target));
        org.junit.jupiter.api.Assertions.assertTrue(
            AltarStrippingRitualPolicy.canStartStripping(true, 3, 60, false, target));
        org.junit.jupiter.api.Assertions.assertTrue(
            AltarStrippingRitualPolicy.canStartStripping(true, 3, 0, true, target));
    }


    @Test
    void stagesAdvanceInCanonicalStrippingOrder() {
        StrippingStage s = StrippingStage.IDLE;
        s = AltarStrippingRitualPolicy.nextStage(s);
        assertEquals(StrippingStage.DISORDER, s);
        s = AltarStrippingRitualPolicy.nextStage(s);
        assertEquals(StrippingStage.QUIESCENCE, s);
        s = AltarStrippingRitualPolicy.nextStage(s);
        assertEquals(StrippingStage.VOID_STASIS, s);
        s = AltarStrippingRitualPolicy.nextStage(s);
        assertEquals(StrippingStage.NIHILITY, s);
        s = AltarStrippingRitualPolicy.nextStage(s);
        assertEquals(StrippingStage.IDLE, s);
    }

    @Test
    void rollbackAndCompletionBoundariesAreExact() {
        assertEquals(StrippingStage.QUIESCENCE,
            AltarStrippingRitualPolicy.computeRollbackStage(StrippingStage.VOID_STASIS));
        assertEquals(StrippingStage.IDLE,
            AltarStrippingRitualPolicy.computeRollbackStage(StrippingStage.DISORDER));
        assertFalse(AltarStrippingRitualPolicy.isCompleteTransition(StrippingStage.NIHILITY, 39));
        assertTrue(AltarStrippingRitualPolicy.isCompleteTransition(StrippingStage.NIHILITY, 40));
        assertEquals(180, AltarStrippingRitualPolicy.totalDurationTicks());
    }

    @Test
    void strippingStagesProjectExpandingThenImploding3DDomes() {
        assertEquals(0.0, AltarStrippingRitualPolicy.domeRadiusForStage(StrippingStage.IDLE), 1e-6);
        assertEquals(3.2, AltarStrippingRitualPolicy.domeRadiusForStage(StrippingStage.DISORDER), 1e-6);
        assertEquals(5.0, AltarStrippingRitualPolicy.domeRadiusForStage(StrippingStage.QUIESCENCE), 1e-6);
        assertEquals(6.8, AltarStrippingRitualPolicy.domeRadiusForStage(StrippingStage.VOID_STASIS), 1e-6);
        assertEquals(4.2, AltarStrippingRitualPolicy.domeRadiusForStage(StrippingStage.NIHILITY), 1e-6);
        assertEquals((byte) 2, AltarStrippingRitualPolicy.domeKindForStage(StrippingStage.DISORDER));
        assertEquals((byte) 2, AltarStrippingRitualPolicy.domeKindForStage(StrippingStage.QUIESCENCE));
        assertEquals((byte) 0, AltarStrippingRitualPolicy.domeKindForStage(StrippingStage.VOID_STASIS));
        assertEquals((byte) 3, AltarStrippingRitualPolicy.domeKindForStage(StrippingStage.NIHILITY));
    }
}
