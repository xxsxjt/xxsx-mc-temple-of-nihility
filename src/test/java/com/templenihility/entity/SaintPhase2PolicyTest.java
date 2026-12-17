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

    @Test
    void spatialShearAndFinalConvergenceRequireActiveCombat() {
        assertTrue(SaintPhase2Policy.shouldEmitPhase2SpatialShear(
            SaintPhase2Policy.SPATIAL_SHEAR_INTERVAL_TICKS, true, true));
        assertFalse(SaintPhase2Policy.shouldEmitPhase2SpatialShear(
            SaintPhase2Policy.SPATIAL_SHEAR_INTERVAL_TICKS, true, false));
        assertFalse(SaintPhase2Policy.shouldEmitPhase2SpatialShear(
            SaintPhase2Policy.SPATIAL_SHEAR_INTERVAL_TICKS, false, true));
        assertFalse(SaintPhase2Policy.shouldEmitPhase2SpatialShear(0, true, true));

        assertTrue(SaintPhase2Policy.shouldTriggerFinalConvergence(120.0F, 500.0F, true, true, false));
        assertFalse(SaintPhase2Policy.shouldTriggerFinalConvergence(120.0F, 500.0F, true, false, false));
        assertFalse(SaintPhase2Policy.shouldTriggerFinalConvergence(120.0F, 500.0F, false, true, false));
        assertFalse(SaintPhase2Policy.shouldTriggerFinalConvergence(120.0F, 500.0F, true, true, true));
        assertFalse(SaintPhase2Policy.shouldTriggerFinalConvergence(200.0F, 500.0F, true, true, false));
    }
}
