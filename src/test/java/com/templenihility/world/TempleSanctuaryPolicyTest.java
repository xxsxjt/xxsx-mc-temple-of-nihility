package com.templenihility.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TempleSanctuaryPolicyTest {

    @Test
    void sanctuarySurgeRequiresThreeLinkedNodesWithinWindow() {
        assertFalse(TempleSanctuaryPolicy.shouldActivateSanctuarySurge(2, 100L));
        assertTrue(TempleSanctuaryPolicy.shouldActivateSanctuarySurge(3, 100L));
        assertTrue(TempleSanctuaryPolicy.shouldActivateSanctuarySurge(3, TempleSanctuaryPolicy.RESONANCE_WINDOW_TICKS));
        assertFalse(TempleSanctuaryPolicy.shouldActivateSanctuarySurge(3, TempleSanctuaryPolicy.RESONANCE_WINDOW_TICKS + 1L));
    }

    @Test
    void sanctuarySurgeActiveRespectsTimeAndRadius() {
        double insideSq = 10.0 * 10.0;
        double outsideSq = 40.0 * 40.0;
        assertTrue(TempleSanctuaryPolicy.isSanctuarySurgeActive(100L, 200L, insideSq));
        assertFalse(TempleSanctuaryPolicy.isSanctuarySurgeActive(200L, 200L, insideSq));
        assertFalse(TempleSanctuaryPolicy.isSanctuarySurgeActive(100L, 200L, outsideSq));
        assertFalse(TempleSanctuaryPolicy.isSanctuarySurgeActive(100L, 200L, Double.NaN));
    }

    @Test
    void sanctuaryAuthorityBonusClampsAtTierFive() {
        assertEquals(2, TempleSanctuaryPolicy.effectiveAuthorityTierWithSurge(2, false));
        assertEquals(3, TempleSanctuaryPolicy.effectiveAuthorityTierWithSurge(2, true));
        assertEquals(5, TempleSanctuaryPolicy.effectiveAuthorityTierWithSurge(5, true));
    }

    @Test
    void arenaNodeSpawnAndGoldenAngleSpread() {
        assertFalse(TempleSanctuaryPolicy.shouldSpawnArenaNode(false, false, 200L));
        assertFalse(TempleSanctuaryPolicy.shouldSpawnArenaNode(true, true, 200L));
        assertFalse(TempleSanctuaryPolicy.shouldSpawnArenaNode(true, false, 100L));
        assertTrue(TempleSanctuaryPolicy.shouldSpawnArenaNode(true, false, TempleSanctuaryPolicy.ARENA_NODE_INTERVAL_TICKS));

        double[] a = TempleSanctuaryPolicy.computeArenaNodeOffset(1, 7.5);
        double[] b = TempleSanctuaryPolicy.computeArenaNodeOffset(2, 7.5);
        double distBetween = Math.hypot(a[0] - b[0], a[1] - b[1]);
        assertTrue(distBetween > 6.0, "Consecutive arena nodes should separate cleanly around the boss");
        assertEquals(7.5, Math.hypot(a[0], a[1]), 1.0E-5);
    }

    @Test
    void arenaNodeShatterAndBossTierDamage() {
        assertTrue(TempleSanctuaryPolicy.canShatterArenaNode(1.5 * 1.5, -0.5), "Close override should allow shatter");
        assertTrue(TempleSanctuaryPolicy.canShatterArenaNode(3.2 * 3.2, 0.8), "Facing within reach should shatter");
        assertFalse(TempleSanctuaryPolicy.canShatterArenaNode(3.2 * 3.2, -0.4), "Facing away at mid-range should not shatter");
        assertFalse(TempleSanctuaryPolicy.canShatterArenaNode(5.0 * 5.0, 1.0), "Out of reach should not shatter");
        assertTrue(TempleSanctuaryPolicy.feedbackDamageForBossTier(5) > TempleSanctuaryPolicy.feedbackDamageForBossTier(4));
    }
}
