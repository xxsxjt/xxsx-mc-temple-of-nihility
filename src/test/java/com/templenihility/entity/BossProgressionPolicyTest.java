package com.templenihility.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossProgressionPolicyTest {
    @Test
    void duplicateAndSummonDomeParametersScaleForSaintVsGrandEnvoy() {
        assertTrue(BossProgressionPolicy.duplicateCheckRadius(true) > BossProgressionPolicy.duplicateCheckRadius(false));
        assertTrue(BossProgressionPolicy.summonDomeRadius(true) > BossProgressionPolicy.summonDomeRadius(false));
        assertTrue(BossProgressionPolicy.summonDomeTicks(true) > BossProgressionPolicy.summonDomeTicks(false));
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
}
