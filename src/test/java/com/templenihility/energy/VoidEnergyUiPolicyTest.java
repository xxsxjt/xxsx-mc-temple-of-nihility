package com.templenihility.energy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VoidEnergyUiPolicyTest {
    @Test
    void chargeLevelScalesAcrossFourWorldTiers() {
        assertEquals(0, VoidEnergyUiPolicy.chargeLevelFor(0, 10_000));
        assertEquals(0, VoidEnergyUiPolicy.chargeLevelFor(-10, 10_000));
        assertEquals(1, VoidEnergyUiPolicy.chargeLevelFor(1, 10_000));
        assertEquals(1, VoidEnergyUiPolicy.chargeLevelFor(3_999, 10_000));
        assertEquals(2, VoidEnergyUiPolicy.chargeLevelFor(4_000, 10_000));
        assertEquals(2, VoidEnergyUiPolicy.chargeLevelFor(8_499, 10_000));
        assertEquals(3, VoidEnergyUiPolicy.chargeLevelFor(8_500, 10_000));
        assertEquals(3, VoidEnergyUiPolicy.chargeLevelFor(10_000, 10_000));
    }

    @Test
    void lightLevelIncreasesMonotonicallyWithChargeTier() {
        assertEquals(4, VoidEnergyUiPolicy.lightLevelFor(false, 0));
        assertEquals(7, VoidEnergyUiPolicy.lightLevelFor(false, 1));
        assertEquals(10, VoidEnergyUiPolicy.lightLevelFor(false, 2));
        assertEquals(13, VoidEnergyUiPolicy.lightLevelFor(false, 3));
        assertEquals(6, VoidEnergyUiPolicy.lightLevelFor(true, 0));
        assertEquals(12, VoidEnergyUiPolicy.lightLevelFor(true, 3));
    }

    @Test
    void fillPixelsGuaranteesVisibleSliverWhenNonEmpty() {
        assertEquals(0, VoidEnergyUiPolicy.fillPixels(0, 10_000, 162));
        assertEquals(1, VoidEnergyUiPolicy.fillPixels(1, 10_000, 162));
        assertEquals(81, VoidEnergyUiPolicy.fillPixels(5_000, 10_000, 162));
        assertEquals(162, VoidEnergyUiPolicy.fillPixels(10_000, 10_000, 162));
    }

    @Test
    void extractAndDepositClampSafelyAndNeverDrainNegativeExistence() {
        assertEquals(50, VoidEnergyUiPolicy.computeExtractToPlayer(500, 20, 100, 50));
        assertEquals(30, VoidEnergyUiPolicy.computeExtractToPlayer(500, 70, 100, 50));
        assertEquals(0, VoidEnergyUiPolicy.computeExtractToPlayer(500, 100, 100, 50));
        assertEquals(50, VoidEnergyUiPolicy.computeExtractToPlayer(500, -30, 100, 50));

        assertEquals(50, VoidEnergyUiPolicy.computeDepositFromPlayer(100, 1_200, 80, 50));
        assertEquals(20, VoidEnergyUiPolicy.computeDepositFromPlayer(1_180, 1_200, 80, 50));
        assertEquals(0, VoidEnergyUiPolicy.computeDepositFromPlayer(100, 1_200, -25, 50));
        assertEquals(0, VoidEnergyUiPolicy.computeDepositFromPlayer(100, 1_200, 0, 50));
    }
}
