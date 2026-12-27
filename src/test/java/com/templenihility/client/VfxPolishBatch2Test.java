package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.particle.NihilityParticlePolicy;
import com.templenihility.world.NihilityVfxPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for VFX Polish Batch 2:
 * - NihilityParticle continuous grayscale ramps, smooth CHAOS envelopes, and ambient-blended lighting.
 * - NihilityLineVfxRenderer upgraded ring/arc tessellation (24-32), restrained line widths, and smooth cut tremor.
 * - SpatialDistortionRenderer 28x16 sphere mesh and restrained equator refraction boost.
 * - NihilityVisualEffects non-overlapping field pulse cadence (interval >= duration), shared SFX pitch
 *   convergence [0.75F, 1.30F], and short-window anti-stacking cooldown throttling.
 */
class VfxPolishBatch2Test {

    @Test
    void particleGrayscaleRampIsContinuousAndStrictlyAchromatic() throws IOException {
        String[] styles = { "MOTE", "RIPPLE", "SHARD", "ABYSS", "CHAOS", "VOID_SLASH", "ZERO_SIGIL" };
        for (String style : styles) {
            float prev = -1.0F;
            float min = 1.0F;
            float max = 0.0F;
            for (int step = 0; step <= 10; step++) {
                float u = step / 10.0F;
                float lum = NihilityParticlePolicy.sampleLuminance(style, u, 0.0);
                assertTrue(lum >= 0.0F && lum <= 1.0F, style + " luminance out of bounds: " + lum);
                assertTrue(lum >= prev - 1e-5F, style + " luminance should increase continuously with u");
                prev = lum;
                min = Math.min(min, lum);
                max = Math.max(max, lum);

                float[] rgb = NihilityParticlePolicy.toneToAchromaticRgb(lum);
                float spread = Math.max(rgb[0], Math.max(rgb[1], rgb[2]))
                    - Math.min(rgb[0], Math.min(rgb[1], rgb[2]));
                assertTrue(spread <= 0.04F, style + " RGB must stay strictly achromatic, spread=" + spread);
            }
            assertTrue(max - min >= 0.08F, style + " should span a continuous grayscale range rather than a constant");
        }

        // Verify distinct mid-tones exist (not binary black/white hard-cut)
        float chaosLow = NihilityParticlePolicy.sampleLuminance("CHAOS", 0.0F, 0.0);
        float chaosMid = NihilityParticlePolicy.sampleLuminance("CHAOS", 0.5F, 0.0);
        float chaosHigh = NihilityParticlePolicy.sampleLuminance("CHAOS", 1.0F, 0.0);
        assertTrue(chaosMid > chaosLow + 0.15F && chaosMid < chaosHigh - 0.15F,
            "CHAOS mid-tone must sit smoothly between dark and pale endpoints");

        String particleSrc = Files.readString(
            Path.of("src/main/java/com/templenihility/client/particle/NihilityParticle.java"),
            StandardCharsets.UTF_8);
        assertFalse(particleSrc.contains("Math.pow(Math.sin(age * 0.65"),
            "CHAOS high-frequency pow(sin(age * 0.65)) twitching must be removed");
        assertTrue(particleSrc.contains("NihilityParticlePolicy.sampleLuminance("),
            "NihilityParticle must use continuous grayscale ramp policy");
        assertTrue(particleSrc.contains("NihilityParticlePolicy.blendPackedLight("),
            "NihilityParticle must blend packed light with ambient light");
        assertFalse(particleSrc.contains("return 0xF000F0"),
            "NihilityParticle must not unconditionally return FULLBRIGHT for all particles");
    }

    @Test
    void chaosEnvelopesAreSmoothWithoutHighFrequencyTwitching() {
        float prevSize = NihilityParticlePolicy.chaosSizeFactor(0.0F);
        float prevAlpha = NihilityParticlePolicy.chaosAlphaFade(0.0F);
        float peakAlpha = prevAlpha;
        for (int i = 1; i <= 40; i++) {
            float p = i / 40.0F;
            float size = NihilityParticlePolicy.chaosSizeFactor(p);
            float alpha = NihilityParticlePolicy.chaosAlphaFade(p);
            assertTrue(size >= 0.60F && size <= 1.10F, "CHAOS size out of restrained range: " + size);
            assertTrue(alpha >= 0.0F && alpha <= 1.0F, "CHAOS alpha out of bounds: " + alpha);
            assertTrue(Math.abs(size - prevSize) <= 0.06F,
                "CHAOS size step too jerky at p=" + p + ": delta=" + Math.abs(size - prevSize));
            assertTrue(Math.abs(alpha - prevAlpha) <= 0.12F,
                "CHAOS alpha step too jerky at p=" + p + ": delta=" + Math.abs(alpha - prevAlpha));
            peakAlpha = Math.max(peakAlpha, alpha);
            prevSize = size;
            prevAlpha = alpha;
        }
        assertTrue(peakAlpha >= 0.65F, "CHAOS alpha should reach a clear smooth peak");
        assertEquals(0.0F, NihilityParticlePolicy.chaosAlphaFade(1.0F), 1e-4F);
    }

    @Test
    void darkParticlesRespectAmbientLightWhileCoreGlowStaysLuminous() {
        int darkAmbient = (2 << 20) | (2 << 4);
        assertFalse(NihilityParticlePolicy.isCoreGlow("ABYSS", 0.25F));
        assertFalse(NihilityParticlePolicy.isCoreGlow("CHAOS", 0.30F));
        int darkAbyssLight = NihilityParticlePolicy.blendPackedLight(darkAmbient, 0.22F, false);
        assertTrue(darkAbyssLight < NihilityParticlePolicy.FULLBRIGHT,
            "Dark ABYSS particles must not be forced to FULLBRIGHT in dark scenes");
        int abyssBlock = (darkAbyssLight >>> 4) & 0xF;
        assertTrue(abyssBlock <= 6, "Dark ABYSS particle block light should stay subdued, got " + abyssBlock);

        assertTrue(NihilityParticlePolicy.isCoreGlow("VOID_SLASH", 0.90F));
        assertTrue(NihilityParticlePolicy.isCoreGlow("ZERO_SIGIL", 0.85F));
        int coreSlashLight = NihilityParticlePolicy.blendPackedLight(darkAmbient, 0.92F, true);
        assertEquals(NihilityParticlePolicy.FULLBRIGHT, coreSlashLight,
            "High-luminance core glow particles should keep full brightness");
    }

    @Test
    void lineVfxRendererUpgradesRingSegmentsRestrainsLineWidthAndUsesSmoothTremor() throws IOException {
        String src = Files.readString(
            Path.of("src/main/java/com/templenihility/client/renderer/NihilityLineVfxRenderer.java"),
            StandardCharsets.UTF_8);

        Pattern ringPattern = Pattern.compile("ringOnPlane\\([^;]+,\\s*(\\d+),");
        Matcher ringMatcher = ringPattern.matcher(src);
        int ringCalls = 0;
        while (ringMatcher.find()) {
            int segs = Integer.parseInt(ringMatcher.group(1));
            ringCalls++;
            assertTrue(segs >= 24 && segs <= 32,
                "ringOnPlane segment count should be upgraded to 24-32, found " + segs);
        }
        assertTrue(ringCalls >= 10, "Expected at least 10 ringOnPlane calls, found " + ringCalls);

        Pattern localSegsPattern = Pattern.compile("int\\s+segs\\s*=\\s*(\\d+)\\s*;");
        Matcher localSegsMatcher = localSegsPattern.matcher(src);
        int localSegsCount = 0;
        while (localSegsMatcher.find()) {
            int segs = Integer.parseInt(localSegsMatcher.group(1));
            localSegsCount++;
            assertTrue(segs >= 24 && segs <= 32,
                "Arc/disc segment count should be upgraded to 24-32, found " + segs);
        }
        assertTrue(localSegsCount >= 4, "Expected at least 4 local segment counts, found " + localSegsCount);

        assertFalse(src.contains("? 2.8F"), "Line width 2.8F should be restrained");
        assertFalse(src.contains("2.6 : 0.65"), "Persistent cut high-frequency 2.6 tremor must be replaced");
        assertTrue(src.contains("NihilityVfxPolicy.computeSpatialCutTremor("),
            "Persistent cuts must delegate to smooth tremor envelope policy");

        assertEquals(0.0, NihilityVfxPolicy.computeSpatialCutTremor(100.0, 0.5F, true, true), 1e-9,
            "Frozen spatial cuts should have zero tremor");
        double prev = NihilityVfxPolicy.computeSpatialCutTremor(0.0, 0.5F, true, false);
        for (int tick = 1; tick <= 60; tick++) {
            double val = NihilityVfxPolicy.computeSpatialCutTremor(tick * 0.25, 0.5F, true, false);
            assertTrue(Math.abs(val) <= 0.03, "Spatial cut tremor amplitude must stay restrained: " + val);
            assertTrue(Math.abs(val - prev) <= 0.01, "Spatial cut tremor must vary smoothly without jitter");
            prev = val;
        }
    }

    @Test
    void spatialDistortionMeshIs28x16WithRestrainedEquatorBoost() throws IOException {
        String src = Files.readString(
            Path.of("src/main/java/com/templenihility/client/renderer/SpatialDistortionRenderer.java"),
            StandardCharsets.UTF_8);
        assertTrue(src.contains("LON_SEGMENTS = 28;"), "LON_SEGMENTS should be upgraded to 28");
        assertTrue(src.contains("LAT_SEGMENTS = 16;"), "LAT_SEGMENTS should be upgraded to 16");
        assertFalse(src.contains("0.25 * Math.exp(-ny * ny * 10.0)"),
            "Excessive 0.25 equatorBoost overexposure should be reduced");
        assertTrue(src.contains("0.08 * Math.exp(-ny * ny * 8.0)"),
            "Restrained 0.08 equatorBoost expected");
        assertFalse(src.contains("Math.min(0.56F,"), "Old 0.56F dome alpha cap should be softened");
        assertTrue(src.contains("Math.min(0.34F,"), "Refraction dome alpha peak should be capped at 0.34F");
    }

    @Test
    void fieldPulseIntervalIsAtLeastDurationAndSharedSfxPitchesAndThrottleAreEnforced() throws IOException {
        assertTrue(NihilityVfxPolicy.FIELD_PULSE_INTERVAL_TICKS >= NihilityVfxPolicy.FIELD_PULSE_DURATION_TICKS,
            "Field pulse interval must be >= duration to avoid overlapping stacked rings");
        assertTrue(NihilityVfxPolicy.shouldEmitFieldPulse(0));
        assertFalse(NihilityVfxPolicy.shouldEmitFieldPulse(6));
        assertTrue(NihilityVfxPolicy.shouldEmitFieldPulse(NihilityVfxPolicy.FIELD_PULSE_INTERVAL_TICKS));

        assertEquals(0.75F, NihilityVfxPolicy.clampSharedSfxPitch(0.55F), 1e-5F);
        assertEquals(1.30F, NihilityVfxPolicy.clampSharedSfxPitch(1.80F), 1e-5F);
        assertEquals(1.05F, NihilityVfxPolicy.clampSharedSfxPitch(1.05F), 1e-5F);

        Map<String, Long> throttle = new HashMap<>();
        assertTrue(NihilityVfxPolicy.shouldEmitSharedSfx(throttle, "minecraft:overworld:stasis_deflect_ping", 100L, 3));
        assertFalse(NihilityVfxPolicy.shouldEmitSharedSfx(throttle, "minecraft:overworld:stasis_deflect_ping", 100L, 3),
            "Same-tick duplicate shared SFX must be throttled");
        assertFalse(NihilityVfxPolicy.shouldEmitSharedSfx(throttle, "minecraft:overworld:stasis_deflect_ping", 102L, 3),
            "Within-cooldown shared SFX must be throttled");
        assertTrue(NihilityVfxPolicy.shouldEmitSharedSfx(throttle, "minecraft:overworld:stasis_deflect_ping", 103L, 3),
            "Shared SFX should fire again once cooldown window elapses");
        assertTrue(NihilityVfxPolicy.shouldEmitSharedSfx(throttle, "minecraft:overworld:dagger_phase_blink", 100L, 3),
            "Different shared SFX keys must not block one another");

        String vfxSrc = Files.readString(
            Path.of("src/main/java/com/templenihility/world/NihilityVisualEffects.java"),
            StandardCharsets.UTF_8);
        assertFalse(vfxSrc.contains("if (age % 6 == 0)"),
            "gravityFieldPulse/riftFieldPulse must not emit every 6 ticks for a 10-tick ring");
        assertTrue(vfxSrc.contains("NihilityVfxPolicy.shouldEmitFieldPulse(age)"),
            "Field pulses must use NihilityVfxPolicy.shouldEmitFieldPulse");

        Pattern sharedSoundLine = Pattern.compile(
            "sound\\([^;]*ModSounds\\.(STASIS_DEFLECT_PING|DAGGER_PHASE_BLINK|RITUAL_RESONANCE)\\.get\\(\\)[^;]+;");
        Pattern floatLiteral = Pattern.compile("(\\d+\\.\\d+)F");
        Matcher lineMatcher = sharedSoundLine.matcher(vfxSrc);
        int checkedCalls = 0;
        while (lineMatcher.find()) {
            String stmt = lineMatcher.group();
            checkedCalls++;
            // Volume is the first float literal; any subsequent float literals are pitch values
            Matcher numMatcher = floatLiteral.matcher(stmt);
            int idx = 0;
            while (numMatcher.find()) {
                float val = Float.parseFloat(numMatcher.group(1));
                if (idx >= 1) {
                    assertTrue(val >= NihilityVfxPolicy.SHARED_SFX_MIN_PITCH
                            && val <= NihilityVfxPolicy.SHARED_SFX_MAX_PITCH,
                        "Shared SFX pitch " + val + " out of [0.75F, 1.30F] in: " + stmt);
                }
                idx++;
            }
            assertTrue(idx >= 2, "Expected volume and pitch literals in: " + stmt);
        }
        assertTrue(checkedCalls >= 25, "Expected to audit all shared SFX call sites, checked " + checkedCalls);
    }
}
