package com.templenihility.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExistentialErasurePolicyTest {
    @Test
    void healingCancellationTriggersOnZeroedHealLockOrFourStacks() {
        assertTrue(ExistentialErasurePolicy.shouldCancelHealing(true, false, 0));
        assertTrue(ExistentialErasurePolicy.shouldCancelHealing(false, true, 0));
        assertTrue(ExistentialErasurePolicy.shouldCancelHealing(false, false, 4));
        assertFalse(ExistentialErasurePolicy.shouldCancelHealing(false, false, 2));

        assertEquals(0.0F, ExistentialErasurePolicy.computeRemainingHeal(10.0F, true, false, 0), 1e-5F);
        assertEquals(6.0F, ExistentialErasurePolicy.computeRemainingHeal(10.0F, false, false, 2), 1e-5F);
    }

    @Test
    void invulnerabilityFrameCompressionAndAbsorptionStripRequireZeroedOrThreeStacks() {
        assertEquals(20, ExistentialErasurePolicy.computeErasedInvulnerableTime(20, false, 2));
        assertEquals(ExistentialErasurePolicy.ERASED_INVULN_CAP_TICKS,
            ExistentialErasurePolicy.computeErasedInvulnerableTime(20, true, 0));
        assertEquals(ExistentialErasurePolicy.ERASED_INVULN_CAP_TICKS,
            ExistentialErasurePolicy.computeErasedInvulnerableTime(20, false, 3));

        assertEquals(8.0F, ExistentialErasurePolicy.computeRemainingAbsorption(8.0F, false, 1), 1e-5F);
        assertEquals(4.0F, ExistentialErasurePolicy.computeRemainingAbsorption(8.0F, true, 0), 1e-5F);
        assertEquals(0.0F, ExistentialErasurePolicy.computeRemainingAbsorption(2.5F, false, 3), 1e-5F);
    }
}
