package com.templenihility.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CreatureCombatPolicyTest {
    @Test
    void endgameBossesHaveTheRequestedSingleHitCaps() {
        float envoyCap = CreatureCombatPolicy.mitigatedDamage(4, 9999.0F, 340.0F, 1.0);
        float saintCap = CreatureCombatPolicy.mitigatedDamage(5, 9999.0F, 460.0F, 1.0);
        assertEquals(340.0F * 0.28F, envoyCap, 0.01F);
        assertEquals(460.0F * 0.22F, saintCap, 0.01F);
        assertTrue(saintCap > 0.0F);
    }

    @Test
    void singleHitCapsScaleAsRequestedAcrossAllTiers() {
        assertEquals(0.55F, CreatureCombatPolicy.singleHitDamageCap(1, 100.0F) / 100.0F, 0.001F);
        assertEquals(0.45F, CreatureCombatPolicy.singleHitDamageCap(2, 100.0F) / 100.0F, 0.001F);
        assertEquals(0.35F, CreatureCombatPolicy.singleHitDamageCap(3, 100.0F) / 100.0F, 0.001F);
        assertEquals(0.28F, CreatureCombatPolicy.singleHitDamageCap(4, 100.0F) / 100.0F, 0.001F);
        assertEquals(0.22F, CreatureCombatPolicy.singleHitDamageCap(5, 100.0F) / 100.0F, 0.001F);
    }

    @Test
    void highTierEntitiesHaveUninterruptibleSuperArmorDuringWindup() {
        assertFalse(CreatureCombatPolicy.canInterruptWindup(3, 100.0F, 200.0F));
        assertFalse(CreatureCombatPolicy.canInterruptWindup(4, 200.0F, 340.0F));
        assertFalse(CreatureCombatPolicy.canInterruptWindup(5, 500.0F, 520.0F));
        assertFalse(CreatureCombatPolicy.canInterruptWindup(2, 10.0F, 120.0F));
        assertTrue(CreatureCombatPolicy.canInterruptWindup(2, 50.0F, 120.0F));
    }

    @Test
    void voidErosionStaysStrictlyBoundedForBothBossesAndPlayers() {
        float vsBoss = CreatureCombatPolicy.voidErosionBonus(5, 2000.0F, false, 1.5F);
        float vsPlayer = CreatureCombatPolicy.voidErosionBonus(5, 40.0F, true, 1.5F);
        assertTrue(vsBoss > 0.0F);
        assertTrue(vsBoss <= CreatureCombatPolicy.MAX_MOB_VOID_EROSION_PER_HIT);
        assertTrue(vsPlayer > 0.0F);
        assertTrue(vsPlayer <= CreatureCombatPolicy.MAX_PLAYER_VOID_EROSION_PER_HIT);
        assertEquals(2.5F, CreatureCombatPolicy.MAX_PLAYER_VOID_EROSION_PER_HIT, 0.0F);
        assertEquals(2.5F, vsPlayer, 0.0F);
        assertEquals(0.0F, CreatureCombatPolicy.voidErosionBonus(5, 2000.0F, false, 0.0F));
        assertEquals(0.0F, CreatureCombatPolicy.mitigatedDamage(5, -5.0F, 520.0F, 1.0));
    }

    @Test
    void liberatedSaintReceivesSlightlyStrongerMitigationBelowThreshold() {
        float fullHp = CreatureCombatPolicy.mitigatedDamage(5, 40.0F, 520.0F, 1.0);
        float liberated = CreatureCombatPolicy.mitigatedDamage(5, 40.0F, 520.0F, 0.4);
        assertTrue(liberated < fullHp);
    }

    @Test
    void endgameBossPassiveMitigationUsesTheSofterThresholds() {
        assertEquals(0.94F, CreatureCombatPolicy.incomingDamageMultiplier(4, 0.75), 0.001F);
        assertEquals(0.88F, CreatureCombatPolicy.incomingDamageMultiplier(4, 0.50), 0.001F);
        assertEquals(0.95F, CreatureCombatPolicy.incomingDamageMultiplier(5, 0.50), 0.001F);
        assertEquals(0.88F, CreatureCombatPolicy.incomingDamageMultiplier(5, 0.45), 0.001F);
    }
}
