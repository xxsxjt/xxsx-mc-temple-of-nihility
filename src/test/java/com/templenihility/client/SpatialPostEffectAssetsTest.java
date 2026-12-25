package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.SpatialPostEffectPolicy.Backend;
import com.templenihility.client.SpatialPostEffectPolicy.Preset;
import com.templenihility.config.SpatialPostMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Pure-JDK verification for M4 spatial-shear shader assets, post_effect JSON presets,
 * policy semantics (AUTO/ON/OFF + fallback), HUD frame-only gating, and ModConfig isolation.
 */
class SpatialPostEffectAssetsTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/templenihility");
    private static final Path JAVA = Path.of("src/main/java/com/templenihility");

    private static String read(Path path) throws Exception {
        assertTrue(Files.isRegularFile(path), "Expected file to exist: " + path);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    @Test
    void shaderAndThreePostEffectPresetsExist() {
        assertTrue(Files.isRegularFile(ASSETS.resolve("shaders/post/spatial_shear.fsh")));
        assertTrue(Files.isRegularFile(ASSETS.resolve("post_effect/spatial_shear_mild.json")));
        assertTrue(Files.isRegularFile(ASSETS.resolve("post_effect/spatial_shear_intense.json")));
        assertTrue(Files.isRegularFile(ASSETS.resolve("post_effect/spatial_collapse.json")));
    }

    @Test
    void spatialShearShaderDeclaresRequiredUniformsAlphaOneAndNoPurpleOrNeon() throws Exception {
        String fsh = read(ASSETS.resolve("shaders/post/spatial_shear.fsh"));
        assertTrue(fsh.contains("#version 330"), "Shader must target GLSL #version 330");
        assertTrue(fsh.contains("#moj_import <minecraft:globals.glsl>"), "Shader must import minecraft:globals.glsl");
        assertTrue(fsh.contains("uniform sampler2D InSampler;"), "Shader must declare InSampler");
        assertTrue(fsh.contains("uniform DistortionConfig"), "Shader must declare DistortionConfig UBO");
        assertTrue(fsh.contains("float LensStrength;"));
        assertTrue(fsh.contains("float ShearPixels;"));
        assertTrue(fsh.contains("float Desaturate;"));
        assertTrue(fsh.contains("float CollapseFactor;"));
        assertTrue(fsh.contains("fragColor = vec4(color, 1.0);"), "Shader must output alpha=1.0");

        String lower = fsh.toLowerCase(Locale.ROOT);
        assertFalse(lower.contains("purple") || lower.contains("magenta") || lower.contains("violet"),
            "Shader must remain strictly achromatic (no purple/magenta/violet)");
        assertFalse(lower.contains("chromatic") && lower.contains("texture(insampler, uv +"),
            "Shader must not apply colored RGB chromatic aberration");
        assertEquals(1, countOccurrences(fsh, "texture(InSampler,"),
            "Shader must sample InSampler once uniformly across RGB for zero color fringing");
    }

    @Test
    void postEffectPresetsWireShaderTargetsAndFourUniforms() throws Exception {
        assertPreset("post_effect/spatial_shear_mild.json", "0.35", "2.0", "0.3", "0.0");
        assertPreset("post_effect/spatial_shear_intense.json", "0.65", "3.0", "0.55", "0.35");
        assertPreset("post_effect/spatial_collapse.json", "0.9", "4.0", "0.85", "1.0");
    }

    private static void assertPreset(String rel, String lens, String shear, String desat, String collapse)
            throws Exception {
        String json = read(ASSETS.resolve(rel));
        assertTrue(json.contains("\"swap\""), rel + " must declare swap target");
        assertTrue(json.contains("\"templenihility:post/spatial_shear\""), rel + " must reference spatial_shear shader");
        assertTrue(json.contains("\"minecraft:main\""), rel + " must read/output minecraft:main");
        assertTrue(json.contains("\"DistortionConfig\""), rel + " must configure DistortionConfig UBO");
        assertTrue(json.contains("\"LensStrength\"") && json.contains(lens), rel + " LensStrength mismatch");
        assertTrue(json.contains("\"ShearPixels\"") && json.contains(shear), rel + " ShearPixels mismatch");
        assertTrue(json.contains("\"Desaturate\"") && json.contains(desat), rel + " Desaturate mismatch");
        assertTrue(json.contains("\"CollapseFactor\"") && json.contains(collapse), rel + " CollapseFactor mismatch");
    }

    @Test
    void policyEnforcesOffFallbackIntensityAndPresetSemantics() {
        assertEquals(Backend.DISABLED, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.OFF, false, false));
        assertEquals(Backend.DISABLED, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.OFF, true, false));
        assertEquals(Backend.DISABLED, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.OFF, false, true));
        assertEquals(Backend.DISABLED, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.OFF, true, true));

        assertEquals(Backend.POST_PROCESS, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.AUTO, false, false));
        assertEquals(Backend.GEOMETRY_FALLBACK, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.AUTO, true, false));
        assertEquals(Backend.GEOMETRY_FALLBACK, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.AUTO, false, true));

        assertEquals(Backend.POST_PROCESS, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.ON, true, false));
        assertEquals(Backend.GEOMETRY_FALLBACK, SpatialPostEffectPolicy.resolveBackend(SpatialPostMode.ON, false, true));

        assertEquals(0.0F, SpatialPostEffectPolicy.effectiveIntensity(0.02F, 1.0F), 1e-6F);
        assertEquals(0.0F, SpatialPostEffectPolicy.effectiveIntensity(0.80F, 0.0F), 1e-6F);
        assertEquals(0.75F, SpatialPostEffectPolicy.effectiveIntensity(0.50F, 2.5F), 1e-5F);
        assertEquals(1.0F, SpatialPostEffectPolicy.effectiveIntensity(0.90F, 1.5F), 1e-5F);

        assertEquals(0.50F, SpatialPostEffectPolicy.effectiveHudIntensity(0.50F, 1.0F, false), 1e-5F);
        assertEquals(0.575F, SpatialPostEffectPolicy.effectiveHudIntensity(0.50F, 1.0F, true), 1e-5F);
        assertEquals(1.0F, SpatialPostEffectPolicy.effectiveHudIntensity(0.95F, 1.0F, true), 1e-5F);
        assertEquals(0.0F, SpatialPostEffectPolicy.effectiveHudIntensity(0.01F, 1.0F, true), 1e-6F);

        assertEquals(Preset.NONE, SpatialPostEffectPolicy.selectPreset(0.02F, true));
        assertEquals(Preset.COLLAPSE, SpatialPostEffectPolicy.selectPreset(0.20F, true));
        assertEquals(Preset.INTENSE, SpatialPostEffectPolicy.selectPreset(0.55F, false));
        assertEquals(Preset.MILD, SpatialPostEffectPolicy.selectPreset(0.54F, false));
    }

    @Test
    void hudOverlayGatesOnlyRefractionFrameAndPreservesDomainAuthorityIndicator() throws Exception {
        String hud = read(JAVA.resolve("client/NihilityHudOverlay.java"));
        int postOffIdx = hud.indexOf("boolean postOff = ModConfig.SPATIAL_POST_MODE.get() == SpatialPostMode.OFF;");
        int frameIntensityIdx = hud.indexOf("SpatialPostEffectPolicy.effectiveHudIntensity(");
        int frameGateIdx = hud.indexOf("if (frameIntensity > SpatialPostEffectPolicy.ACTIVATION_THRESHOLD)");
        int veilIdx = hud.indexOf("int veilAlpha = (int) (frameIntensity *", frameGateIdx);
        int domainIdx = hud.indexOf("if (intensity >= 0.35F)", frameGateIdx);

        assertTrue(postOffIdx > 0, "HUD must compute postOff from ModConfig.SPATIAL_POST_MODE");
        assertTrue(frameIntensityIdx > postOffIdx, "HUD must compute frameIntensity via SpatialPostEffectPolicy");
        assertTrue(hud.contains("SpatialPostEffectRenderer.isFallbackActive()"),
            "HUD must query SpatialPostEffectRenderer.isFallbackActive()");
        assertTrue(frameGateIdx > frameIntensityIdx && veilIdx > frameGateIdx,
            "2D peripheral refraction frame must be gated by frameIntensity");
        assertTrue(domainIdx > veilIdx, "Domain/law/authority indicator must follow the gated refraction frame");

        // Verify the frameIntensity if-block closes before the intensity >= 0.35F domain indicator.
        String between = hud.substring(frameGateIdx, domainIdx);
        int depth = 0;
        boolean sawOpen = false;
        for (int i = 0; i < between.length(); i++) {
            char ch = between.charAt(i);
            if (ch == '{') {
                depth++;
                sawOpen = true;
            } else if (ch == '}') {
                depth--;
            }
        }
        assertTrue(sawOpen && depth == 0,
            "frameIntensity gate block must close BEFORE if (intensity >= 0.35F) so OFF never hides the Law/Authority HUD");
    }

    @Test
    void spatialDistortionRendererHonorsOffAndFallbackViaPolicy() throws Exception {
        String renderer = read(JAVA.resolve("client/renderer/SpatialDistortionRenderer.java"));
        int resolveIdx = renderer.indexOf("SpatialPostEffectPolicy.resolveBackend(");
        int disabledIdx = renderer.indexOf("if (backend == SpatialPostEffectPolicy.Backend.DISABLED)", resolveIdx);
        int zonesIdx = renderer.indexOf("ClientStasisZoneState.activeZones()", disabledIdx);

        assertTrue(resolveIdx > 0 && disabledIdx > resolveIdx && zonesIdx > disabledIdx,
            "SpatialDistortionRenderer must resolve backend via SpatialPostEffectPolicy and return early on DISABLED (OFF)");
    }

    @Test
    void modConfigClientSpecHasZeroClientImports() throws Exception {
        String cfg = read(JAVA.resolve("config/ModConfig.java"));
        assertTrue(cfg.contains("public static final ModConfigSpec CLIENT_SPEC;"));
        assertTrue(cfg.contains("SPATIAL_POST_MODE"));
        assertTrue(cfg.contains("SPATIAL_POST_STRENGTH"));
        assertTrue(cfg.contains("SpatialPostMode.AUTO"));
        assertFalse(cfg.contains("net.minecraft.client"));
        assertFalse(cfg.contains("com.mojang.blaze3d"));
        assertFalse(cfg.contains("org.lwjgl"));
        assertFalse(cfg.contains("com.templenihility.client"));

        String mode = read(JAVA.resolve("config/SpatialPostMode.java"));
        assertFalse(mode.contains("net.minecraft.client"));
        assertFalse(mode.contains("com.mojang.blaze3d"));
        assertFalse(mode.contains("com.templenihility.client"));
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }
}
