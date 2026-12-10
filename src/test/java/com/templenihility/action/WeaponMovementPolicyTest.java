package com.templenihility.action;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WeaponMovementPolicyTest {

    @Test
    void daggerAutoLockFavorsTightCrosshairTargetIn3DCone() {
        double centerScore = WeaponMovementPolicy.scoreBackstabCandidate(
            0, 1.6, 0,
            0, 0.3, 1.0,
            0, 3.1, 5.0
        );
        double offAxisScore = WeaponMovementPolicy.scoreBackstabCandidate(
            0, 1.6, 0,
            0, 0.3, 1.0,
            1.4, 3.1, 5.0
        );
        double behindScore = WeaponMovementPolicy.scoreBackstabCandidate(
            0, 1.6, 0,
            0, 0.0, 1.0,
            0, 1.6, -4.0
        );
        double tooFarScore = WeaponMovementPolicy.scoreBackstabCandidate(
            0, 1.6, 0,
            0, 0.0, 1.0,
            0, 1.6, 15.0
        );

        assertFalse(Double.isNaN(centerScore), "Direct 3D cone target should lock");
        assertFalse(Double.isNaN(offAxisScore), "Slightly off-axis target within cone should lock");
        assertTrue(centerScore < offAxisScore, "Tighter crosshair target should win priority");
        assertTrue(Double.isNaN(behindScore), "Targets behind the player must never lock");
        assertTrue(Double.isNaN(tooFarScore), "Targets beyond lock range must not lock");
    }

    @Test
    void rearCandidateOffsetsPlacePlayerDirectlyBehindTargetFacing() {
        // Target facing +Z (0, 1): primary candidate should be directly behind at (0, -d)
        double[][] offsets = WeaponMovementPolicy.computeRearCandidateOffsets(0.0, 1.0, 1.5);
        assertEquals(6, offsets.length);
        assertEquals(0.0, offsets[0][0], 1.0E-5);
        assertEquals(-1.5, offsets[0][1], 1.0E-5);
        // Secondary candidates flank behind the target
        assertTrue(offsets[1][1] < 0.0 && offsets[2][1] < 0.0);
        assertTrue(offsets[1][0] * offsets[2][0] < 0.0, "Flanks should be symmetric left/right");
    }

    @Test
    void computeYawPitchTowardFacesTargetSpineAccurately() {
        // Standing at (0, 1.6, -2), looking at target spine (0, 1.6, 0) -> +Z direction -> yaw 0, pitch 0
        float[] aim = WeaponMovementPolicy.computeYawPitchToward(0, 1.6, -2, 0, 1.6, 0);
        assertEquals(0.0F, aim[0], 0.01F);
        assertEquals(0.0F, aim[1], 0.01F);

        // Looking upward at target at (0, 3.6, 0) from (0, 1.6, -2) -> negative pitch (~ -45 deg)
        float[] aimUp = WeaponMovementPolicy.computeYawPitchToward(0, 1.6, -2, 0, 3.6, 0);
        assertEquals(-45.0F, aimUp[1], 0.5F);
    }

    @Test
    void backstabAndSwordThrustDamageScalesAppropriately() {
        assertTrue(WeaponMovementPolicy.computeBackstabStrikeDamage(10.0) >= 14.0F);
        assertTrue(WeaponMovementPolicy.computeSwordThrustDamage(10.0) >= 11.0F);
        assertTrue(WeaponMovementPolicy.computeBackstabStrikeDamage(10.0)
            > WeaponMovementPolicy.computeSwordThrustDamage(10.0),
            "Focused single-target dagger backstab should exceed AoE piercing sword thrust per hit");
    }
}
