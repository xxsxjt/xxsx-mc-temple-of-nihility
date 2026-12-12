package com.templenihility.rewind;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EventRewindPolicyTest {

    @Test
    void rewindsHeavyOrLethalHitsOnlyWhenArmedAndNotBypass() {
        assertFalse(EventRewindPolicy.shouldRewindHit(false, 20.0F, 20.0F, false));
        assertFalse(EventRewindPolicy.shouldRewindHit(true, 4.0F, 20.0F, false));
        assertTrue(EventRewindPolicy.shouldRewindHit(true, 6.0F, 20.0F, false));
        assertTrue(EventRewindPolicy.shouldRewindHit(true, 3.0F, 2.5F, false));
        assertFalse(EventRewindPolicy.shouldRewindHit(true, 999.0F, 20.0F, true));
    }

    @Test
    void rewindCanPlungeIntoNegativeExistenceWithBoundedFloor() {
        assertEquals(76, EventRewindPolicy.computeRewoundExistence(100, 0));
        assertEquals(-14, EventRewindPolicy.computeRewoundExistence(10, 0));
        assertEquals(EventRewindPolicy.REWIND_NEGATIVE_FLOOR,
            EventRewindPolicy.computeRewoundExistence(-40, 0));
        assertEquals(-64, EventRewindPolicy.computeRewoundExistence(-40, -100));
    }

    @Test
    void zeroEquilibriumAndReclamationBehaveDeterministically() {
        assertTrue(EventRewindPolicy.isZeroEquilibrium(0));
        assertTrue(EventRewindPolicy.isZeroEquilibrium(-10));
        assertFalse(EventRewindPolicy.isZeroEquilibrium(-11));
        assertEquals(-16, EventRewindPolicy.computeReclaimedExistence(-20, 80L));
        assertEquals(-20, EventRewindPolicy.computeReclaimedExistence(-20, 81L));
        assertEquals(0, EventRewindPolicy.computeReclaimedExistence(-2, 160L));
    }

    @Test
    void spatialRewindShellAndAnchorEchoBoundsAreValid() {
        assertTrue(EventRewindPolicy.REWIND_SHELL_RADIUS >= 3.0);
        assertTrue(EventRewindPolicy.REWIND_SHELL_TICKS >= 16);
        assertFalse(EventRewindPolicy.shouldEmitAnchorEcho(0.10));
        assertTrue(EventRewindPolicy.shouldEmitAnchorEcho(4.0));
        assertTrue(EventRewindPolicy.shouldEmitAnchorEcho(256.0));
        assertFalse(EventRewindPolicy.shouldEmitAnchorEcho(400.0));
        assertFalse(EventRewindPolicy.shouldEmitAnchorEcho(Double.NaN));
    }
}
