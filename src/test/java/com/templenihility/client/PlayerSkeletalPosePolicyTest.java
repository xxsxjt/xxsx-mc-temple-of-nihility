package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.PlayerSkeletalPosePolicy.BonePose;
import com.templenihility.client.PlayerSkeletalPosePolicy.SkillKind;
import com.templenihility.client.PlayerSkeletalPosePolicy.WeaponClass;
import org.junit.jupiter.api.Test;

class PlayerSkeletalPosePolicyTest {

    @Test
    void neutralForNoneWeapon() {
        BonePose pose = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.NONE, SkillKind.NONE, 0.0F, false, 0.0F, 0.0F, 0, false, 0.0F, 12.0F);
        assertEquals(0.0F, pose.blend());
        assertEquals(0.0F, pose.bodyY());
    }

    @Test
    void everySkillAndWeaponProducesFiniteBoundedRotations() {
        for (WeaponClass weapon : WeaponClass.values()) {
            if (weapon == WeaponClass.NONE) {
                continue;
            }
            for (SkillKind skill : SkillKind.values()) {
                for (float t = 0.0F; t <= 16.0F; t += 2.0F) {
                    BonePose pose = PlayerSkeletalPosePolicy.solvePose(
                        weapon, skill, t, false, 0.0F, 0.0F, 0, false, 0.4F, t);
                    assertFiniteAndBounded(pose, weapon + "/" + skill + "@" + t);
                }
            }
            for (int combo = 0; combo < 3; combo++) {
                for (float swing = 0.05F; swing <= 0.95F; swing += 0.2F) {
                    BonePose pose = PlayerSkeletalPosePolicy.solvePose(
                        weapon, SkillKind.NONE, -1.0F, false, 0.0F, swing, combo, false, 0.5F, 30.0F);
                    assertFiniteAndBounded(pose, weapon + "/combo" + combo + "@" + swing);
                    assertTrue(pose.blend() > 0.25F, "Active melee swing should drive upper-body blend");
                }
            }
        }
    }

    @Test
    void bladeOfZeroChargeBuildsCoiledTorsoTwist() {
        BonePose early = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.SWORD, SkillKind.NONE, -1.0F, true, 1.0F, 0.0F, 0, false, 0.0F, 10.0F);
        BonePose full = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.SWORD, SkillKind.NONE, -1.0F, true, 18.0F, 0.0F, 0, false, 0.0F, 28.0F);
        assertTrue(Math.abs(full.bodyY()) > Math.abs(early.bodyY()),
            "Charging Blade of Zero should deepen martial iaido torso coil");
        assertTrue(full.crouchDip() > early.crouchDip(),
            "Charging should lower center of gravity");
    }

    @Test
    void boundaryBreakSweepsTorsoAcrossThreeCinematicWaves() {
        BonePose windup = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.GREATSWORD, SkillKind.BOUNDARY_BREAK, 12.0F, false, 0.0F, 0.0F, 0, false, 0.0F, 12.0F);
        BonePose wave1 = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.GREATSWORD, SkillKind.BOUNDARY_BREAK, 20.0F, false, 0.0F, 0.0F, 0, false, 0.0F, 20.0F);
        BonePose wave2 = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.GREATSWORD, SkillKind.BOUNDARY_BREAK, 26.0F, false, 0.0F, 0.0F, 0, false, 0.0F, 26.0F);
        BonePose wave3 = PlayerSkeletalPosePolicy.solvePose(
            WeaponClass.GREATSWORD, SkillKind.BOUNDARY_BREAK, 34.0F, false, 0.0F, 0.0F, 0, false, 0.0F, 34.0F);
        assertTrue(windup.bodyY() < -0.4F, "Windup should coil torso back");
        assertTrue(wave1.bodyY() > 0.4F, "Wave 1 should whip torso across into horizontal cleave");
        assertTrue(wave2.bodyY() < -0.4F, "Wave 2 should reverse into rising backhand sweep");
        assertTrue(wave3.bodyX() > 0.3F && wave3.crouchDip() > 0.35F, "Wave 3 should slam downward into braced stance");
    }

    private static void assertFiniteAndBounded(BonePose p, String ctx) {
        float[] vals = {
            p.blend(), p.bodyX(), p.bodyY(), p.bodyZ(),
            p.rightArmX(), p.rightArmY(), p.rightArmZ(),
            p.leftArmX(), p.leftArmY(), p.leftArmZ(),
            p.legStrideSplit(), p.crouchDip()
        };
        for (float v : vals) {
            assertTrue(Float.isFinite(v), "Non-finite value in " + ctx);
            assertTrue(Math.abs(v) <= 3.5F, "Rotation out of sane range in " + ctx + ": " + v);
        }
        assertTrue(p.blend() >= 0.0F && p.blend() <= 1.0F, "Blend out of [0,1] in " + ctx);
    }
}
