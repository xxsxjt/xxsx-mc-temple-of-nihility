package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpatialDistortionPolicyTest {
    @Test
    void nonSphericalArchitecturesAndNonStasisTerminusRing() {
        assertTrue(SpatialDistortionPolicy.isNonSphericalArchitecture(SpatialDistortionPolicy.KIND_MISSING_CUBE));
        assertTrue(SpatialDistortionPolicy.isNonSphericalArchitecture(SpatialDistortionPolicy.KIND_TERMINUS_RING));
        assertFalse(SpatialDistortionPolicy.isNonSphericalArchitecture(SpatialDistortionPolicy.KIND_ANCHOR));
        assertFalse(SpatialDistortionPolicy.doesKindApplyStasis(SpatialDistortionPolicy.KIND_TERMINUS_RING));
        assertTrue(SpatialDistortionPolicy.doesKindApplyStasis(SpatialDistortionPolicy.KIND_MISSING_CUBE));
        assertTrue(SpatialDistortionPolicy.doesKindApplyStasis(SpatialDistortionPolicy.KIND_ANCHOR));
        assertEquals("hud.templenihility.domain.missing_cube",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_MISSING_CUBE));
        assertEquals("hud.templenihility.domain.terminus",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_TERMINUS_RING));
    }


    @Test
    void fresnelAlphaPeaksAtGrazingRimAndThinsAtCenter() {
        float center = SpatialDistortionPolicy.computeFresnelAlpha(1.0, 0.03F, 0.28F);
        float mid = SpatialDistortionPolicy.computeFresnelAlpha(0.5, 0.03F, 0.28F);
        float rim = SpatialDistortionPolicy.computeFresnelAlpha(0.0, 0.03F, 0.28F);

        assertEquals(0.03F, center, 1e-4F);
        assertEquals(0.28F, rim, 1e-4F);
        assertTrue(mid > center && mid < rim, "Mid angle should interpolate smoothly between center and rim");
    }

    @Test
    void tiltedRingPointsStayExactSphereRadius() {
        double r = 6.0;
        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0 * i) / 16.0;
            float[] p = SpatialDistortionPolicy.computeTiltedRingPoint(angle, r, 0.68, 1.25);
            double dist = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            assertEquals(r, dist, 1e-3, "Every tilted shear-ring vertex must lie cleanly on sphere radius");
        }
    }

    @Test
    void proximityIntensityHandlesInsideMarginAndFarAway() {
        List<ZoneView> zones = List.of(new ZoneView(10.0, 64.0, 10.0, 6.0F, SpatialDistortionPolicy.KIND_ANCHOR));

        float inside = SpatialDistortionPolicy.computeProximityIntensity(10.0, 64.0, 10.0, zones);
        float boundary = SpatialDistortionPolicy.computeProximityIntensity(15.9, 64.0, 10.0, zones);
        float outsideMargin = SpatialDistortionPolicy.computeProximityIntensity(17.0, 64.0, 10.0, zones);
        float far = SpatialDistortionPolicy.computeProximityIntensity(30.0, 64.0, 10.0, zones);

        assertTrue(inside >= 0.7F && inside <= 1.0F);
        assertTrue(boundary > inside, "Crossing boundary should peak refractive edge sensation");
        assertTrue(outsideMargin > 0.0F && outsideMargin < inside);
        assertEquals(0.0F, far, 1e-5F);
    }

    @Test
    void colorsRemainStrictlyAchromaticZeroPurpleOrNeon() {
        for (byte kind : new byte[] {
                SpatialDistortionPolicy.KIND_ANCHOR,
                SpatialDistortionPolicy.KIND_LENS,
                SpatialDistortionPolicy.KIND_RITUAL,
                SpatialDistortionPolicy.KIND_COLLAPSE,
                SpatialDistortionPolicy.KIND_DOMAIN,
                SpatialDistortionPolicy.KIND_BARRIER,
                SpatialDistortionPolicy.KIND_MISSING_CUBE,
                SpatialDistortionPolicy.KIND_TERMINUS_RING }) {
            int[] shell = SpatialDistortionPolicy.shellRgbForKind(kind);
            int[] ring = SpatialDistortionPolicy.ringRgbForKind(kind);
            assertEquals(3, shell.length, "Shell RGB triple must have 3 channels for kind=" + kind);
            assertEquals(3, ring.length, "Ring RGB triple must have 3 channels for kind=" + kind);
            for (int c = 0; c < 3; c++) {
                assertTrue(shell[c] >= 0 && shell[c] <= 255, "Shell RGB channel out of range for kind=" + kind);
                assertTrue(ring[c] >= 0 && ring[c] <= 255, "Ring RGB channel out of range for kind=" + kind);
            }
            int shellSpread = Math.max(shell[0], Math.max(shell[1], shell[2]))
                - Math.min(shell[0], Math.min(shell[1], shell[2]));
            int ringSpread = Math.max(ring[0], Math.max(ring[1], ring[2]))
                - Math.min(ring[0], Math.min(ring[1], ring[2]));
            assertTrue(shellSpread <= 28, "Shell palette must stay strictly achromatic/slate for kind=" + kind);
            assertTrue(ringSpread <= 28, "Ring palette must stay strictly achromatic/silver for kind=" + kind);
        }
    }

    @Test
    void allEightKindsExposeExpectedShellAndRingRgbTriples() {
        assertArrayEquals(new int[] { 210, 214, 220 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_ANCHOR));
        assertArrayEquals(new int[] { 234, 238, 244 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_ANCHOR));
        assertArrayEquals(new int[] { 214, 218, 224 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_LENS));
        assertArrayEquals(new int[] { 234, 238, 244 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_LENS));
        assertArrayEquals(new int[] { 224, 226, 230 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_RITUAL));
        assertArrayEquals(new int[] { 238, 240, 244 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_RITUAL));
        assertArrayEquals(new int[] { 198, 201, 206 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_COLLAPSE));
        assertArrayEquals(new int[] { 244, 246, 250 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_COLLAPSE));
        assertArrayEquals(new int[] { 194, 197, 202 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_DOMAIN));
        assertArrayEquals(new int[] { 216, 220, 226 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_DOMAIN));
        assertArrayEquals(new int[] { 228, 231, 236 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_BARRIER));
        assertArrayEquals(new int[] { 244, 246, 250 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_BARRIER));
        assertArrayEquals(new int[] { 184, 188, 194 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_MISSING_CUBE));
        assertArrayEquals(new int[] { 240, 242, 246 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_MISSING_CUBE));
        assertArrayEquals(new int[] { 232, 235, 240 }, SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_TERMINUS_RING));
        assertArrayEquals(new int[] { 246, 248, 252 }, SpatialDistortionPolicy.ringRgbForKind(SpatialDistortionPolicy.KIND_TERMINUS_RING));
    }

    @Test
    void detectsSaintCollapseProximity() {
        List<ZoneView> collapse = List.of(new ZoneView(0.0, 70.0, 0.0, 9.0F, SpatialDistortionPolicy.KIND_COLLAPSE));
        assertTrue(SpatialDistortionPolicy.isNearCollapseZone(4.0, 70.0, 0.0, collapse));
        assertFalse(SpatialDistortionPolicy.isNearCollapseZone(25.0, 70.0, 0.0, collapse));
    }

    @Test
    void acousticVacuumDampeningSilencesCollapseMoreDeeplyThanAnchor() {
        assertEquals(1.0F, SpatialDistortionPolicy.computeAcousticDampening(0.0F, false), 1e-4F);
        float stasisVol = SpatialDistortionPolicy.computeAcousticDampening(1.0F, false);
        float collapseVol = SpatialDistortionPolicy.computeAcousticDampening(1.0F, true);
        assertEquals(0.42F, stasisVol, 1e-3F);
        assertEquals(0.18F, collapseVol, 1e-3F);
        assertTrue(collapseVol < stasisVol);
        assertTrue(SpatialDistortionPolicy.shouldDampenSoundSource("AMBIENT"));
        assertTrue(SpatialDistortionPolicy.shouldDampenSoundSource("HOSTILE"));
        assertFalse(SpatialDistortionPolicy.shouldDampenSoundSource("UI"));
        assertFalse(SpatialDistortionPolicy.shouldDampenSoundSource("MASTER"));
    }

    @Test
    void dominantZoneKindSelectsStrongestZoneAndMapsToLocalizedTagKey() {
        List<ZoneView> zones = List.of(
            new ZoneView(0.0, 64.0, 0.0, 6.0F, SpatialDistortionPolicy.KIND_ANCHOR),
            new ZoneView(0.0, 64.0, 0.0, 9.0F, SpatialDistortionPolicy.KIND_COLLAPSE));
        assertEquals(SpatialDistortionPolicy.KIND_COLLAPSE,
            SpatialDistortionPolicy.dominantZoneKind(1.0, 64.0, 0.0, zones));
        assertEquals((byte) -1,
            SpatialDistortionPolicy.dominantZoneKind(40.0, 64.0, 0.0, zones));
        assertEquals("hud.templenihility.domain.collapse",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_COLLAPSE));
        assertEquals("hud.templenihility.domain.grand_envoy",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_DOMAIN));
        assertEquals("hud.templenihility.domain.ritual",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_RITUAL));
        assertEquals("hud.templenihility.domain.barrier",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_BARRIER));
        assertEquals("hud.templenihility.domain.stasis",
            SpatialDistortionPolicy.domainTagKey(SpatialDistortionPolicy.KIND_ANCHOR));
        int[] domainShell = SpatialDistortionPolicy.shellRgbForKind(SpatialDistortionPolicy.KIND_DOMAIN);
        int spread = Math.max(domainShell[0], Math.max(domainShell[1], domainShell[2]))
            - Math.min(domainShell[0], Math.min(domainShell[1], domainShell[2]));
        assertTrue(spread <= 30, "Grand Envoy domain shell must stay strictly achromatic");
    }
}
