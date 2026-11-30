package com.templenihility.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ContainerGuardPolicyTest {
    @Test
    void everyCombinationMatchesTheDetectionMatrix() {
        // Columns: chest open, chest break, vault open, vault break; no LOS then LOS.
        double[][][] expected = {
            {{12.0, 20.0}, {16.0, 24.0}, {16.0, 24.0}, {16.0, 24.0}},
            {{5.5, 11.0}, {9.0, 16.0}, {12.0, 18.0}, {12.0, 18.0}},
            {{0.0, 5.0}, {5.0, 10.0}, {6.0, 12.0}, {6.0, 12.0}},
            {{0.0, 0.0}, {0.0, 0.0}, {10.0, 16.0}, {10.0, 16.0}}
        };
        for (int mask = 0; mask < 64; mask++) {
            boolean vault = (mask & 1) != 0;
            boolean breaking = (mask & 2) != 0;
            boolean sneaking = (mask & 4) != 0;
            boolean hidden = (mask & 8) != 0;
            boolean full = (mask & 16) != 0;
            boolean los = (mask & 32) != 0;
            int state = full ? 3 : hidden ? 2 : sneaking ? 1 : 0;
            int action = (vault ? 2 : 0) + (breaking ? 1 : 0);
            assertEquals(expected[state][action][los ? 1 : 0],
                ContainerGuardPolicy.detectionRadius(vault, breaking, sneaking, hidden, full, los),
                "Detection flags " + mask);
        }
    }

    @Test
    void fullPhaseTakesPrecedenceOverHiddenAndSneaking() {
        assertEquals(0.0, ContainerGuardPolicy.detectionRadius(false, true, true, true, true, true));
        assertEquals(16.0, ContainerGuardPolicy.detectionRadius(true, false, true, true, true, true));
        assertEquals(10.0, ContainerGuardPolicy.detectionRadius(true, true, true, true, true, false));
    }

    @Test
    void hiddenChestOpeningRequiresLineOfSightEvenAtZeroDistance() {
        double radius = ContainerGuardPolicy.detectionRadius(false, false, false, true, false, false);
        assertEquals(0.0, radius);
        assertFalse(ContainerGuardPolicy.shouldAlert(0.0, radius));
        assertTrue(ContainerGuardPolicy.shouldAlert(25.0,
            ContainerGuardPolicy.detectionRadius(false, false, false, true, false, true)));
    }

    @Test
    void breakingRevealsHiddenThievesThroughWalls() {
        assertEquals(5.0, ContainerGuardPolicy.detectionRadius(false, true, true, true, false, false));
        assertEquals(10.0, ContainerGuardPolicy.detectionRadius(false, true, true, true, false, true));
    }

    @Test
    void vaultWardsStillDetectFullPhase() {
        assertTrue(ContainerGuardPolicy.shouldAlert(16.0 * 16.0,
            ContainerGuardPolicy.detectionRadius(true, false, false, false, true, true)));
        assertTrue(ContainerGuardPolicy.shouldAlert(10.0 * 10.0,
            ContainerGuardPolicy.detectionRadius(true, true, false, false, true, false)));
    }

    @Test
    void everyPositiveRadiusIncludesItsBoundaryAndExcludesOutside() {
        for (double radius : new double[] {5.0, 5.5, 6.0, 9.0, 10.0, 11.0, 12.0, 16.0, 18.0, 20.0, 24.0}) {
            double boundary = radius * radius;
            assertTrue(ContainerGuardPolicy.shouldAlert(0.0, radius));
            assertTrue(ContainerGuardPolicy.shouldAlert(Math.nextDown(boundary), radius));
            assertTrue(ContainerGuardPolicy.shouldAlert(boundary, radius));
            assertFalse(ContainerGuardPolicy.shouldAlert(Math.nextUp(boundary), radius));
        }
    }

    @Test
    void distanceIsSquaredButRadiusIsInBlocks() {
        assertTrue(ContainerGuardPolicy.shouldAlert(30.25, 5.5));
        assertFalse(ContainerGuardPolicy.shouldAlert(36.0, 5.5));
        assertFalse(ContainerGuardPolicy.shouldAlert(625.0, 24.0));
    }

    @Test
    void zeroNegativeAndNonFiniteInputsNeverAlert() {
        for (double radius : new double[] {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertFalse(ContainerGuardPolicy.shouldAlert(0.0, radius));
        }
        for (double distance : new double[] {-1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertFalse(ContainerGuardPolicy.shouldAlert(distance, 24.0));
        }
    }

    @Test
    void stealthAndWallsNeverIncreaseDetectionExceptTheExplicitFullPhaseVaultWard() {
        for (boolean vault : new boolean[] {false, true}) {
            for (boolean breaking : new boolean[] {false, true}) {
                for (boolean los : new boolean[] {false, true}) {
                    double standing = ContainerGuardPolicy.detectionRadius(vault, breaking, false, false, false, los);
                    double sneaking = ContainerGuardPolicy.detectionRadius(vault, breaking, true, false, false, los);
                    double hidden = ContainerGuardPolicy.detectionRadius(vault, breaking, true, true, false, los);
                    assertTrue(standing >= sneaking);
                    assertTrue(sneaking >= hidden);
                }
                for (int phase = 0; phase < 4; phase++) {
                    boolean sneaking = phase == 1;
                    boolean hidden = phase == 2;
                    boolean full = phase == 3;
                    assertTrue(ContainerGuardPolicy.detectionRadius(vault, breaking, sneaking, hidden, full, true)
                        >= ContainerGuardPolicy.detectionRadius(vault, breaking, sneaking, hidden, full, false));
                }
            }
        }
    }
}
