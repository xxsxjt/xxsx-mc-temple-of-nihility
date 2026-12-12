package com.templenihility.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NegativeEntropyPolicyTest {
    @Test
    void domainRequiresStrictlyNegativePower() {
        assertTrue(NegativeEntropyPolicy.isNegativeDomain(-1));
        assertTrue(NegativeEntropyPolicy.isNegativeDomain(Integer.MIN_VALUE));
        assertFalse(NegativeEntropyPolicy.isNegativeDomain(0));
        assertFalse(NegativeEntropyPolicy.isNegativeDomain(100));
    }

    @Test
    void nonnegativePowerDoesNotChangeDamage() {
        for (int power : new int[] {0, 1, 100, Integer.MAX_VALUE}) {
            assertEquals(1.0, NegativeEntropyPolicy.damageMultiplier(power, 100), 1.0E-9);
            assertEquals(1.0, NegativeEntropyPolicy.incomingDamageMultiplier(power, 100), 1.0E-9);
        }
    }

    @Test
    void outgoingDamageScalesByDebtPercentageAndCapsAtFortyFivePercent() {
        assertEquals(1.0045, NegativeEntropyPolicy.damageMultiplier(-1, 100), 1.0E-9);
        assertEquals(1.225, NegativeEntropyPolicy.damageMultiplier(-50, 100), 1.0E-9);
        assertEquals(1.225, NegativeEntropyPolicy.damageMultiplier(-400, 800), 1.0E-9);
        assertEquals(1.45, NegativeEntropyPolicy.damageMultiplier(-100, 100), 1.0E-9);
        assertEquals(1.45, NegativeEntropyPolicy.damageMultiplier(-200, 100), 1.0E-9);
    }

    @Test
    void incomingDamageScalesByDebtPercentageAndCapsAtTwentyPercent() {
        assertEquals(1.002, NegativeEntropyPolicy.incomingDamageMultiplier(-1, 100), 1.0E-9);
        assertEquals(1.10, NegativeEntropyPolicy.incomingDamageMultiplier(-50, 100), 1.0E-9);
        assertEquals(1.10, NegativeEntropyPolicy.incomingDamageMultiplier(-400, 800), 1.0E-9);
        assertEquals(1.20, NegativeEntropyPolicy.incomingDamageMultiplier(-100, 100), 1.0E-9);
        assertEquals(1.20, NegativeEntropyPolicy.incomingDamageMultiplier(-200, 100), 1.0E-9);
    }

    @Test
    void damageMathHandlesMinimumIntegerAndNonpositiveCapacity() {
        for (int max : new int[] {100, 0, -100, Integer.MAX_VALUE}) {
            assertEquals(1.45, NegativeEntropyPolicy.damageMultiplier(Integer.MIN_VALUE, max), 1.0E-9);
            assertEquals(1.20, NegativeEntropyPolicy.incomingDamageMultiplier(Integer.MIN_VALUE, max), 1.0E-9);
        }
        assertEquals(1.45, NegativeEntropyPolicy.damageMultiplier(-1, 0), 1.0E-9);
        assertEquals(1.20, NegativeEntropyPolicy.incomingDamageMultiplier(-1, -1), 1.0E-9);
    }

    @Test
    void zeroingShieldIsPercentageBasedAndCappedAtFortyFivePercent() {
        assertEquals(0.0F, NegativeEntropyPolicy.zeroingDebtShieldFraction(-50, 100), 1.0E-6F);
        assertEquals(0.0F, NegativeEntropyPolicy.zeroingDebtShieldFraction(0, 100), 1.0E-6F);
        assertEquals(0.225F, NegativeEntropyPolicy.zeroingDebtShieldFraction(50, 100), 1.0E-6F);
        assertEquals(0.225F, NegativeEntropyPolicy.zeroingDebtShieldFraction(400, 800), 1.0E-6F);
        assertEquals(0.45F, NegativeEntropyPolicy.zeroingDebtShieldFraction(100, 100), 1.0E-6F);
        assertEquals(0.45F, NegativeEntropyPolicy.zeroingDebtShieldFraction(200, 100), 1.0E-6F);
    }

    @Test
    void shieldMathHandlesExtremeDebtAndNonpositiveCapacity() {
        assertEquals(0.0F, NegativeEntropyPolicy.zeroingDebtShieldFraction(Integer.MIN_VALUE, 0), 1.0E-6F);
        assertEquals(0.45F, NegativeEntropyPolicy.zeroingDebtShieldFraction(Integer.MAX_VALUE, 100), 1.0E-6F);
        assertEquals(0.45F, NegativeEntropyPolicy.zeroingDebtShieldFraction(1, 0), 1.0E-6F);
        assertEquals(0.45F, NegativeEntropyPolicy.zeroingDebtShieldFraction(1, -1), 1.0E-6F);
    }

    @Test
    void signedClampHonorsBothBoundsAndZero() {
        assertEquals(-100, NegativeEntropyPolicy.clampSigned(-120, -100, 100));
        assertEquals(-100, NegativeEntropyPolicy.clampSigned(-100, -100, 100));
        assertEquals(-45, NegativeEntropyPolicy.clampSigned(-45, -100, 100));
        assertEquals(0, NegativeEntropyPolicy.clampSigned(0, -100, 100));
        assertEquals(100, NegativeEntropyPolicy.clampSigned(100, -100, 100));
        assertEquals(100, NegativeEntropyPolicy.clampSigned(120, -100, 100));
        assertEquals(0, NegativeEntropyPolicy.clampSigned(-45, 0, 100));
        assertEquals(0, NegativeEntropyPolicy.clampSigned(45, 0, 0));
        assertEquals(Integer.MIN_VALUE,
            NegativeEntropyPolicy.clampSigned(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void zeroEquilibriumBandGrantsPrecisionDamageAndArmorPierce() {
        assertTrue(NegativeEntropyPolicy.isZeroEquilibrium(-10));
        assertTrue(NegativeEntropyPolicy.isZeroEquilibrium(0));
        assertTrue(NegativeEntropyPolicy.isZeroEquilibrium(10));
        assertFalse(NegativeEntropyPolicy.isZeroEquilibrium(-11));
        assertFalse(NegativeEntropyPolicy.isZeroEquilibrium(11));
        assertEquals(1.22, NegativeEntropyPolicy.zeroEquilibriumDamageMultiplier(0), 1.0E-9);
        assertEquals(1.0, NegativeEntropyPolicy.zeroEquilibriumDamageMultiplier(15), 1.0E-9);
        assertEquals(0.65F, NegativeEntropyPolicy.zeroEquilibriumArmorReductionScale(-8), 1.0E-6F);
        assertEquals(1.0F, NegativeEntropyPolicy.zeroEquilibriumArmorReductionScale(12), 1.0E-6F);
        assertTrue(NegativeEntropyPolicy.crossedIntoNegativeDomain(4, -6));
        assertTrue(NegativeEntropyPolicy.crossedIntoNegativeDomain(0, -1));
        assertFalse(NegativeEntropyPolicy.crossedIntoNegativeDomain(-5, -15));
        assertFalse(NegativeEntropyPolicy.crossedIntoNegativeDomain(10, 0));
    }
}
