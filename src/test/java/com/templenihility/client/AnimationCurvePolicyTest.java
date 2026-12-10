package com.templenihility.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationCurvePolicyTest {

    @Test
    void exponentialDampIsFrameRateIndependent() {
        float singleStep = AnimationCurvePolicy.damp(0.0F, 1.0F, 10.0F, 0.10F);
        float multiStep = 0.0F;
        for (int i = 0; i < 10; i++) {
            multiStep = AnimationCurvePolicy.damp(multiStep, 1.0F, 10.0F, 0.01F);
        }
        assertEquals(singleStep, multiStep, 1.0E-4F,
            "Damping across 10x10ms frames must match a single 100ms step");
    }

    @Test
    void combatSwingEnvelopeHasAnticipationOvershootAndSmoothRecovery() {
        float start = AnimationCurvePolicy.combatSwingEnvelope(0.0F);
        float anticipation = AnimationCurvePolicy.combatSwingEnvelope(0.18F);
        float impactPeak = AnimationCurvePolicy.combatSwingEnvelope(0.44F);
        float hold = AnimationCurvePolicy.combatSwingEnvelope(0.52F);
        float end = AnimationCurvePolicy.combatSwingEnvelope(1.0F);

        assertEquals(0.0F, start, 1.0E-4F);
        assertTrue(anticipation < -0.15F, "Swing must coil back during anticipation");
        assertTrue(impactPeak > 1.0F, "Strike must snap slightly past 1.0 for punchy impact");
        assertTrue(hold > 0.92F && hold < impactPeak, "Impact hold should settle smoothly");
        assertEquals(0.0F, end, 1.0E-4F);
    }

    @Test
    void springStepRemainsBoundedAndConvergesOnLagSpike() {
        float pos = 0.0F;
        float vel = 0.0F;
        for (int i = 0; i < 120; i++) {
            float[] next = AnimationCurvePolicy.springStep(pos, vel, 1.0F, 180.0F, 22.0F, 0.016F);
            pos = next[0];
            vel = next[1];
            assertTrue(Float.isFinite(pos) && Float.isFinite(vel));
        }
        assertEquals(1.0F, pos, 0.02F);

        // Even a huge 5-second hitch dt is safely clamped
        float[] hitch = AnimationCurvePolicy.springStep(0.0F, 0.0F, 1.0F, 180.0F, 22.0F, 5.0F);
        assertTrue(Float.isFinite(hitch[0]) && Math.abs(hitch[0]) < 2.0F);
    }

    @Test
    void staggeredWingWaveDiffersAcrossPairsForOrganicCascade() {
        float u = AnimationCurvePolicy.staggeredWingWave(12.0F, 0, 0.12F, 0.10F);
        float m = AnimationCurvePolicy.staggeredWingWave(12.0F, 1, 0.12F, 0.10F);
        float l = AnimationCurvePolicy.staggeredWingWave(12.0F, 2, 0.12F, 0.10F);
        assertNotEquals(u, m, 1.0E-3F);
        assertNotEquals(m, l, 1.0E-3F);
    }
}
