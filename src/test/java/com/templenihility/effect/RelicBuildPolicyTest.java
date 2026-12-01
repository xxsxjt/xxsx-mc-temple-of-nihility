package com.templenihility.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.effect.RelicBuildPolicy.DeathSaveChoice;
import org.junit.jupiter.api.Test;

class RelicBuildPolicyTest {

    @Test
    void deathSavePrefersChaosCrownBeforeSoulAnchor() {
        assertEquals(DeathSaveChoice.CHAOS_CROWN,
            RelicBuildPolicy.resolveDeathSave(true, true, 60, true, true));
        assertEquals(DeathSaveChoice.SOUL_ANCHOR,
            RelicBuildPolicy.resolveDeathSave(true, true, 40, true, true));
        assertEquals(DeathSaveChoice.SOUL_ANCHOR,
            RelicBuildPolicy.resolveDeathSave(true, false, 100, true, true));
        assertEquals(DeathSaveChoice.NONE,
            RelicBuildPolicy.resolveDeathSave(true, false, 100, true, false));
    }

    @Test
    void chaosBloodScalesWithMissingHealthAndCaps() {
        assertEquals(1.0F, RelicBuildPolicy.chaosBloodDamageMultiplier(20.0F, 20.0F), 0.001F);
        assertEquals(1.40F, RelicBuildPolicy.chaosBloodDamageMultiplier(10.0F, 20.0F), 0.001F);
        assertEquals(1.64F, RelicBuildPolicy.chaosBloodDamageMultiplier(1.0F, 20.0F), 0.001F);
    }

    @Test
    void chaosGauntletBuildsAndResetsComboStacks() {
        assertEquals(1, RelicBuildPolicy.nextChaosGauntletStacks(0, 10L));
        assertEquals(5, RelicBuildPolicy.nextChaosGauntletStacks(4, 30L));
        assertEquals(1, RelicBuildPolicy.nextChaosGauntletStacks(5, 10L));
        assertEquals(1, RelicBuildPolicy.nextChaosGauntletStacks(4, 120L));
    }

    @Test
    void siphonConvertsOverhealIntoSoulShieldUpToCap() {
        float[] fullHp = RelicBuildPolicy.computeSiphonHealAndShield(10.0F, 20.0F, 20.0F, 10.5F);
        assertEquals(0.0F, fullHp[0], 0.001F);
        assertEquals(1.5F, fullHp[1], 0.001F);

        float[] partial = RelicBuildPolicy.computeSiphonHealAndShield(10.0F, 19.0F, 20.0F, 0.0F);
        assertEquals(1.0F, partial[0], 0.001F);
        assertEquals(1.5F, partial[1], 0.001F);
    }

    @Test
    void backstabDetectsRearConeAccurately() {
        // Target at (0, 10) facing +Z (0, 1); attacker behind at (0, 8)
        assertTrue(RelicBuildPolicy.isBackstab(0.0, 8.0, 0.0, 10.0, 0.0, 1.0));
        // Attacker in front at (0, 12)
        assertFalse(RelicBuildPolicy.isBackstab(0.0, 12.0, 0.0, 10.0, 0.0, 1.0));
    }

    @Test
    void zeroExecuteAndMissingMarkAndArmorBonusesMatchSpec() {
        assertEquals(0.0F, RelicBuildPolicy.zeroSlashExecuteBonus(80.0F, 100.0F, 2), 0.001F);
        assertEquals(3.6F, RelicBuildPolicy.zeroSlashExecuteBonus(80.0F, 100.0F, 3), 0.001F);
        assertEquals(12.6F, RelicBuildPolicy.zeroSlashExecuteBonus(30.0F, 100.0F, 0), 0.001F);

        assertEquals(12.0F, RelicBuildPolicy.missingMarkExecuteBonus(100.0F), 0.001F);
        assertEquals(60.0F, RelicBuildPolicy.missingMarkExecuteBonus(500.0F), 0.001F);

        assertEquals(0, RelicBuildPolicy.armorSetVoidPowerBonus(1));
        assertEquals(25, RelicBuildPolicy.armorSetVoidPowerBonus(2));
        assertEquals(50, RelicBuildPolicy.armorSetVoidPowerBonus(4));
    }

    @Test
    void tieredArmorProgressionAndMixedSetCarryover() {
        var none = RelicBuildPolicy.tieredArmorSetBonus(1, 0, 0);
        assertEquals(0, none.vpMaxBonus());
        assertEquals(0.0, none.dodgeChance(), 0.0001);

        var t1Full = RelicBuildPolicy.tieredArmorSetBonus(4, 0, 0);
        assertEquals(1, t1Full.fourPieceTier());
        assertEquals(30, t1Full.vpMaxBonus());
        assertEquals(0.10, t1Full.dodgeChance(), 0.0001);
        assertFalse(t1Full.hasZeroCounter());

        var t2Full = RelicBuildPolicy.tieredArmorSetBonus(0, 4, 0);
        assertEquals(2, t2Full.fourPieceTier());
        assertEquals(55, t2Full.vpMaxBonus());
        assertEquals(0.16, t2Full.dodgeChance(), 0.0001);
        assertEquals(1, t2Full.autoRepairIntervalSeconds());
        assertEquals(25, t2Full.durabilityRepairAmount(1000));

        var t3Full = RelicBuildPolicy.tieredArmorSetBonus(0, 0, 4);
        assertEquals(3, t3Full.fourPieceTier());
        assertEquals(80, t3Full.vpMaxBonus());
        assertEquals(0.28, t3Full.dodgeChance(), 0.0001);
        assertEquals(1, t3Full.autoRepairIntervalSeconds());
        assertTrue(t3Full.hasZeroCounter());
        assertTrue(t3Full.hasDebuffDecay());
        assertEquals(0.45, t3Full.maxHealthBonus(), 0.0001);
        assertEquals(0.20, t3Full.armorBonus(), 0.0001);
        assertEquals(9, t3Full.voidPowerRegen(180));
        assertEquals(27, t3Full.phaseDodgeRefund(180));
        assertEquals(50, t3Full.voidPowerRegen(1000));
        assertEquals(150, t3Full.phaseDodgeRefund(1000));

        var t3Two = RelicBuildPolicy.tieredArmorSetBonus(0, 0, 2);
        assertEquals(40, t3Two.vpMaxBonus());
        assertEquals(0.25, t3Two.maxHealthBonus(), 0.0001);
        assertEquals(0.20, t3Two.armorBonus(), 0.0001);
        assertEquals(7, t3Two.voidPowerRegen(140));
        assertEquals(0, t3Two.phaseDodgeRefund(140));
        assertEquals(0.0, t2Full.maxHealthBonus(), 0.0001);
        assertEquals(0.0, t2Full.armorBonus(), 0.0001);
        assertEquals(2, t2Full.voidPowerRegen(1000));
        assertEquals(8, t2Full.phaseDodgeRefund(1000));

        // Upgrading piece-by-piece: 2 Shade + 2 Nihility -> 2pc Tier 3 regen & debuff decay, 4pc Tier 2 dodge!
        var mixed22 = RelicBuildPolicy.tieredArmorSetBonus(0, 2, 2);
        assertEquals(3, mixed22.twoPieceTier());
        assertEquals(2, mixed22.fourPieceTier());
        assertEquals(55, mixed22.vpMaxBonus());
        assertTrue(mixed22.hasDebuffDecay());
        assertEquals(0.16, mixed22.dodgeChance(), 0.0001);
        assertEquals(0.25, mixed22.maxHealthBonus(), 0.0001);
        assertEquals(8, mixed22.voidPowerRegen(155));
        assertEquals(8, mixed22.phaseDodgeRefund(155));

        // 3 Stillstone + 1 Shade preserves full 4pc Tier 1 set bonus while upgrading!
        var mixed31 = RelicBuildPolicy.tieredArmorSetBonus(3, 1, 0);
        assertEquals(1, mixed31.twoPieceTier());
        assertEquals(1, mixed31.fourPieceTier());
        assertEquals(30, mixed31.vpMaxBonus());
        assertEquals(0.10, mixed31.dodgeChance(), 0.0001);
        assertEquals(1, mixed31.autoRepairIntervalSeconds());
        assertEquals(15, mixed31.durabilityRepairAmount(1000));
    }

    @Test
    void durabilityRepairScalesFastAcrossAllArmorTiers() {
        var none = RelicBuildPolicy.tieredArmorSetBonus(1, 0, 0);
        assertEquals(0, none.autoRepairIntervalSeconds());
        assertEquals(0, none.durabilityRepairAmount(1000));

        var t1Two = RelicBuildPolicy.tieredArmorSetBonus(2, 0, 0);
        assertEquals(2, t1Two.autoRepairIntervalSeconds());
        assertEquals(4, t1Two.durabilityRepairAmount(200));
        assertEquals(10, t1Two.durabilityRepairAmount(1000));

        var t1Four = RelicBuildPolicy.tieredArmorSetBonus(4, 0, 0);
        assertEquals(1, t1Four.autoRepairIntervalSeconds());
        assertEquals(8, t1Four.durabilityRepairAmount(200));
        assertEquals(15, t1Four.durabilityRepairAmount(1000));

        var t2Two = RelicBuildPolicy.tieredArmorSetBonus(0, 2, 0);
        assertEquals(1, t2Two.autoRepairIntervalSeconds());
        assertEquals(12, t2Two.durabilityRepairAmount(500));
        assertEquals(15, t2Two.durabilityRepairAmount(1000));

        var t3Two = RelicBuildPolicy.tieredArmorSetBonus(0, 0, 2);
        assertEquals(1, t3Two.autoRepairIntervalSeconds());
        assertEquals(25, t3Two.durabilityRepairAmount(500));
        assertEquals(30, t3Two.durabilityRepairAmount(1000));

        var t3Four = RelicBuildPolicy.tieredArmorSetBonus(0, 0, 4);
        assertEquals(1, t3Four.autoRepairIntervalSeconds());
        assertEquals(45, t3Four.durabilityRepairAmount(500));
        assertEquals(50, t3Four.durabilityRepairAmount(1000));
        assertEquals(100, t3Four.durabilityRepairAmount(2000));
        assertEquals(0, t3Four.durabilityRepairAmount(0));
        assertEquals(0, t3Four.durabilityRepairAmount(-5));
    }

    @Test
    void lethalZeroExecuteHonorsBossImmunityAndStacks() {
        assertTrue(RelicBuildPolicy.shouldLethalZeroExecute(24.0F, 100.0F, 0, false));
        assertFalse(RelicBuildPolicy.shouldLethalZeroExecute(30.0F, 100.0F, 0, false));
        assertTrue(RelicBuildPolicy.shouldLethalZeroExecute(34.0F, 100.0F, 3, false));
        assertFalse(RelicBuildPolicy.shouldLethalZeroExecute(10.0F, 100.0F, 3, true));
        assertFalse(RelicBuildPolicy.shouldLethalZeroExecute(0.0F, 100.0F, 3, false));
    }

    @Test
    void boundaryWaveDamageEscalatesAcrossAllThreeWaves() {
        float w0 = RelicBuildPolicy.boundaryWaveDamageMultiplier(0);
        float w1 = RelicBuildPolicy.boundaryWaveDamageMultiplier(1);
        float w2 = RelicBuildPolicy.boundaryWaveDamageMultiplier(2);
        assertTrue(w0 > 0.0F && w1 > w0 && w2 > w1);
        assertEquals(1.10F, w0, 0.001F);
        assertEquals(1.40F, w1, 0.001F);
        assertEquals(1.85F, w2, 0.001F);
        assertEquals(0.04F, RelicBuildPolicy.boundaryWavePercentMaxHpBonus(0), 0.001F);
        assertEquals(0.06F, RelicBuildPolicy.boundaryWavePercentMaxHpBonus(1), 0.001F);
        assertEquals(0.10F, RelicBuildPolicy.boundaryWavePercentMaxHpBonus(2), 0.001F);
    }

    @Test
    void eclipsePhaseRequiresFiveSecondsSinceInitializedCombatTick() {
        assertEquals(100L, RelicBuildPolicy.ECLIPSE_IDLE_PHASE_TICKS);
        assertEquals(60L, RelicBuildPolicy.ECLIPSE_AMBUSH_WINDOW_TICKS);
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(1000L, 0L));
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(1000L, -1L));
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(199L, 100L));
        assertTrue(RelicBuildPolicy.shouldEnterEclipsePhase(200L, 100L));
        assertTrue(RelicBuildPolicy.shouldEnterEclipsePhase(1000L, 100L));
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(100L, 200L));
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(200L, 200L));
        assertFalse(RelicBuildPolicy.shouldEnterEclipsePhase(299L, 200L));
        assertTrue(RelicBuildPolicy.shouldEnterEclipsePhase(300L, 200L));
    }

    @Test
    void siphonCapsScaleWithPlayerMaxHealthAndNeverRemoveExistingShield() {
        float[] cappedHeal = RelicBuildPolicy.computeSiphonHealAndShield(10000.0F, 200.0F, 400.0F, 0.0F);
        assertEquals(100.0F, cappedHeal[0], 0.001F);
        assertEquals(0.0F, cappedHeal[1], 0.001F);
        float[] cappedShield = RelicBuildPolicy.computeSiphonHealAndShield(10000.0F, 400.0F, 400.0F, 220.0F);
        assertEquals(0.0F, cappedShield[0], 0.001F);
        assertEquals(20.0F, cappedShield[1], 0.001F);
        float[] fullShield = RelicBuildPolicy.computeSiphonHealAndShield(10000.0F, 400.0F, 400.0F, 300.0F);
        assertEquals(0.0F, fullShield[1], 0.001F);
        float[] negativeShield = RelicBuildPolicy.computeSiphonHealAndShield(400.0F, 400.0F, 400.0F, -5.0F);
        assertEquals(100.0F, negativeShield[1], 0.001F);
        float[] noDamage = RelicBuildPolicy.computeSiphonHealAndShield(0.0F, 200.0F, 400.0F, 0.0F);
        assertEquals(0.0F, noDamage[0], 0.001F);
        assertEquals(0.0F, noDamage[1], 0.001F);
        float[] noHealth = RelicBuildPolicy.computeSiphonHealAndShield(10.0F, 0.0F, 0.0F, 0.0F);
        assertEquals(0.0F, noHealth[0], 0.001F);
        assertEquals(0.0F, noHealth[1], 0.001F);
    }

    @Test
    void supremeWeaponBonusesScaleWithoutFlatCaps() {
        assertEquals(15.0F, RelicBuildPolicy.zeroSlashExecuteBonus(1.0F, 100.0F, 3), 0.001F);
        assertEquals(150.0F, RelicBuildPolicy.zeroSlashExecuteBonus(10.0F, 1000.0F, 3), 0.001F);
        assertEquals(126.0F, RelicBuildPolicy.zeroSlashExecuteBonus(300.0F, 1000.0F, 0), 0.001F);
        assertEquals(0.0F, RelicBuildPolicy.zeroSlashExecuteBonus(120.0F, 100.0F, 3), 0.001F);
        assertEquals(0.0F, RelicBuildPolicy.zeroSlashExecuteBonus(0.0F, 0.0F, 3), 0.001F);
        assertEquals(1200.0F, RelicBuildPolicy.missingMarkExecuteBonus(10000.0F), 0.001F);
        assertEquals(0.0F, RelicBuildPolicy.missingMarkExecuteBonus(-10.0F), 0.001F);
        assertEquals(100.0F, 1000.0F * RelicBuildPolicy.boundaryWavePercentMaxHpBonus(2), 0.001F);
    }

}
