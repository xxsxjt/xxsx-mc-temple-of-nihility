package com.templenihility.ritual;

import static org.junit.jupiter.api.Assertions.*;
import com.templenihility.ritual.AltarStrippingRitualPolicy.StrippingStage;
import org.junit.jupiter.api.Test;

class AltarStrippingRitualPolicyTest {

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
}
