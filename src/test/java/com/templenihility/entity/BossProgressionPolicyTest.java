package com.templenihility.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class BossProgressionPolicyTest {
    @Test
    void duplicateAndSummonDomeParametersScaleForSaintVsGrandEnvoy() {
        assertTrue(BossProgressionPolicy.duplicateCheckRadius(true) > BossProgressionPolicy.duplicateCheckRadius(false));
        assertTrue(BossProgressionPolicy.summonDomeRadius(true) > BossProgressionPolicy.summonDomeRadius(false));
        assertTrue(BossProgressionPolicy.summonDomeTicks(true) > BossProgressionPolicy.summonDomeTicks(false));
    }

    @Test
    void summonRitualCostsAreNonZeroAndStrictlyBelowGuaranteedBossDrops() {
        var envoyCost = BossProgressionPolicy.summonCost(false);
        var saintCost = BossProgressionPolicy.summonCost(true);
        assertTrue(envoyCost.crystals() >= 1 && envoyCost.shards() >= 1 && envoyCost.voidPower() >= 20);
        assertTrue(saintCost.crystals() >= 1 && saintCost.shards() > envoyCost.shards()
            && saintCost.catalystCount() == 1 && saintCost.voidPower() > envoyCost.voidPower());
        // Grand Envoy guaranteed min drops: 3 shards, 1 crystal -> cost (2 shards, 1 crystal) is strictly profitable
        assertTrue(envoyCost.shards() < 3);
        // Living Saint guaranteed min drops: 6 shards, 2 crystals, 1 saint_heart -> cost (3 shards, 1 crystal, 1 catalyst) is strictly profitable
        assertTrue(saintCost.shards() < 6 && saintCost.crystals() < 2);

        assertFalse(BossProgressionPolicy.hasRequiredOfferings(false, 0, 2, 0));
        assertTrue(BossProgressionPolicy.hasRequiredOfferings(false, 1, 2, 0));
        assertFalse(BossProgressionPolicy.hasRequiredOfferings(true, 1, 3, 0));
        assertTrue(BossProgressionPolicy.hasRequiredOfferings(true, 1, 3, 1));
    }

    @Test
    void collapseSigilAmplifiesDamageUnderNegativeExistenceOverdraft() {
        assertEquals(BossProgressionPolicy.COLLAPSE_SIGIL_BASE_DAMAGE,
            BossProgressionPolicy.collapseSigilDamage(0), 1e-6F);
        assertEquals(BossProgressionPolicy.COLLAPSE_SIGIL_BASE_DAMAGE,
            BossProgressionPolicy.collapseSigilDamage(24), 1e-6F);
        assertEquals(BossProgressionPolicy.COLLAPSE_SIGIL_OVERDRAFT_DAMAGE,
            BossProgressionPolicy.collapseSigilDamage(-6), 1e-6F);
        assertTrue(BossProgressionPolicy.COLLAPSE_SIGIL_OVERDRAFT_DAMAGE > BossProgressionPolicy.COLLAPSE_SIGIL_BASE_DAMAGE);
    }

    @Test
    void trophySanctuaryPulseLiftsNegativeDebtToZeroAndRestoresPositivePowerUpToMax() {
        assertEquals(-6, BossProgressionPolicy.trophyNextPower(-10, 100));
        assertEquals(0, BossProgressionPolicy.trophyNextPower(-2, 100));
        assertEquals(16, BossProgressionPolicy.trophyNextPower(12, 100));
        assertEquals(100, BossProgressionPolicy.trophyNextPower(98, 100));
        assertEquals(100, BossProgressionPolicy.trophyNextPower(100, 100));
    }

    @Test
    void zeroingAltarResonanceHalvesEnergyAndReducesShards() {
        var envoyBase = BossProgressionPolicy.summonCost(false, false);
        var envoyAltar = BossProgressionPolicy.summonCost(false, true);
        var saintBase = BossProgressionPolicy.summonCost(true, false);
        var saintAltar = BossProgressionPolicy.summonCost(true, true);

        assertEquals(envoyBase.shards() - 1, envoyAltar.shards());
        assertEquals(envoyBase.voidPower() / 2, envoyAltar.voidPower());
        assertEquals(saintBase.shards() - 1, saintAltar.shards());
        assertEquals(saintBase.voidPower() / 2, saintAltar.voidPower());
        assertTrue(BossProgressionPolicy.hasRequiredOfferings(envoyAltar, 1, 1, 0));
    }
}
