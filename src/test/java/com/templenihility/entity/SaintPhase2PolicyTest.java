package com.templenihility.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SaintPhase2PolicyTest {
    @Test
    void phase2TriggersAtHalfHealthAndResetsOnlyOutOfCombatNearFullHealth() {
        assertFalse(SaintPhase2Policy.shouldEnterPhase2(260.0F, 500.0F, false));
        assertTrue(SaintPhase2Policy.shouldEnterPhase2(250.0F, 500.0F, false));
        assertFalse(SaintPhase2Policy.shouldEnterPhase2(200.0F, 500.0F, true));
        assertFalse(SaintPhase2Policy.shouldEnterPhase2(0.0F, 500.0F, false));

        assertFalse(SaintPhase2Policy.shouldResetPhase2(490.0F, 500.0F, true, true));
        assertFalse(SaintPhase2Policy.shouldResetPhase2(400.0F, 500.0F, false, true));
        assertTrue(SaintPhase2Policy.shouldResetPhase2(470.0F, 500.0F, false, true));
    }

    @Test
    void phase2PulsesSpatialCollapsePeriodicallyOnlyInActiveCombat() {
        assertFalse(SaintPhase2Policy.shouldPulsePhase2Collapse(0, true, true));
        assertFalse(SaintPhase2Policy.shouldPulsePhase2Collapse(160, false, true));
        assertFalse(SaintPhase2Policy.shouldPulsePhase2Collapse(160, true, false));
        assertFalse(SaintPhase2Policy.shouldPulsePhase2Collapse(159, true, true));
        assertTrue(SaintPhase2Policy.shouldPulsePhase2Collapse(160, true, true));
        assertTrue(SaintPhase2Policy.shouldPulsePhase2Collapse(320, true, true));
    }
}
