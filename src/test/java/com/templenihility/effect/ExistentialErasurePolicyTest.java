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
        // 25% heal reduction per stack -> 2 stacks = 50% remaining
        assertEquals(5.0F, ExistentialErasurePolicy.computeRemainingHeal(10.0F, false, false, 2), 1e-5F);
        assertEquals(0.0F, ExistentialErasurePolicy.computeRemainingHeal(10.0F, false, false, 4), 1e-5F);
    }

    @Test
    void armorErosionVulnerabilityAndFourStackCollapseScaleCleanly() {
        assertEquals(1.0F, ExistentialErasurePolicy.armorReductionScaleForStacks(0), 1e-5F);
        assertEquals(0.68F, ExistentialErasurePolicy.armorReductionScaleForStacks(4), 1e-5F);
        assertEquals(1.0F, ExistentialErasurePolicy.vulnerabilityMultiplierForStacks(0), 1e-5F);
        assertEquals(1.24F, ExistentialErasurePolicy.vulnerabilityMultiplierForStacks(4), 1e-5F);

        float normalCollapse = ExistentialErasurePolicy.computeExistentialCollapseDamage(50.0F, 100.0F);
        float bossCollapse = ExistentialErasurePolicy.computeExistentialCollapseDamage(100.0F, 560.0F);
        assertEquals(11.5F, normalCollapse, 1e-4F);
        assertEquals(32.0F, bossCollapse, 1e-4F);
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
