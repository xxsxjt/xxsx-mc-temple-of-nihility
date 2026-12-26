package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.SpatialPostEffectPolicy.Backend;
import com.templenihility.client.SpatialPostEffectPolicy.Preset;
import com.templenihility.client.SpatialPostEffectPolicy.UniformState;
import com.templenihility.config.SpatialPostMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Pure-JDK verification for M4 spatial-shear shader assets, post_effect JSON presets,
 * policy semantics (AUTO/ON/OFF + fallback, hysteresis, continuous damping),
 * HUD feathered vignette / smooth fade-in / flash ease-out gating, and ModConfig isolation.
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
        int sampleCount = countOccurrences(fsh, "texture(InSampler,");
        assertTrue(sampleCount >= 1 && sampleCount <= 3,
            "Shader must keep InSampler texture reads minimal (1..3), found " + sampleCount);
        assertEquals(1, sampleCount,
            "Shader must sample InSampler once uniformly across RGB for zero color fringing");
    }

    @Test
    void spatialShearShaderRemovesBandFlickerAndEnforcesCenterProtectionAndCaps() throws Exception {
        String fsh = read(ASSETS.resolve("shaders/post/spatial_shear.fsh"));
        assertFalse(fsh.contains("bandHash"), "Shader must not use horizontal bandHash flicker");
        assertFalse(fsh.contains("bandId"), "Shader must not slice horizontal screen bands");
        assertFalse(fsh.contains("bandActive"), "Shader must not toggle binary horizontal bands");
        assertFalse(fsh.contains("shearDir"), "Shader must not randomly flip horizontal shear direction");
        assertFalse(fsh.contains("seamMix"), "Shader must not draw hard white horizontal seam bars");
        assertFalse(fsh.contains("floor(GameTime"), "Shader must not quantize GameTime with floor()");
        assertFalse(Pattern.compile("(?<![A-Za-z0-9_])step\\s*\\(").matcher(fsh).find(),
            "Shader must not use discontinuous step() band thresholds");

        assertTrue(fsh.contains("GameTime *"), "Shader must animate smoothly with continuous GameTime");
        assertTrue(fsh.contains("sin(") && fsh.contains("cos("),
            "Shader must use continuous low-frequency sin/cos domain warp");
        assertTrue(fsh.contains("length(centered * 2.0)"),
            "Shader must compute normalized radial distance from screen center");
        assertTrue(fsh.contains("smoothstep(0.32, 0.92, dist)"),
            "Shader must enforce smoothstep(0.32, 0.92, dist) center protection zone");
        assertTrue(fsh.contains("vec3(0.2126, 0.7152, 0.0722)"),
            "Shader must use Rec.709 luminance for strictly achromatic edge desaturation");
        assertTrue(fsh.contains("clamp(Desaturate, 0.0, 0.62) * edgeMask"),
            "Shader must cap edge-only desaturation at 0.62 with zero center desaturation");
        assertTrue(fsh.contains("0.26"), "Shader must cap peripheral vignette darkening at 0.26");
        assertTrue(fsh.contains("0.04"), "Shader must cap continuous rim micro-highlight at <= 0.04");
    }

    @Test
    void postEffectPresetsWireShaderTargetsAndFourUniforms() throws Exception {
        assertPreset("post_effect/spatial_shear_mild.json", "0.12", "0.5", "0.18", "0.0");
        assertPreset("post_effect/spatial_shear_intense.json", "0.26", "1.1", "0.38", "0.35");
        assertPreset("post_effect/spatial_collapse.json", "0.42", "1.8", "0.62", "1.0");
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

        assertEquals(new UniformState(0.12F, 0.5F, 0.18F, 0.0F), SpatialPostEffectPolicy.anchorForPreset(Preset.MILD));
        assertEquals(new UniformState(0.26F, 1.1F, 0.38F, 0.35F), SpatialPostEffectPolicy.anchorForPreset(Preset.INTENSE));
        assertEquals(new UniformState(0.42F, 1.8F, 0.62F, 1.0F), SpatialPostEffectPolicy.anchorForPreset(Preset.COLLAPSE));
        assertEquals(UniformState.ZERO, SpatialPostEffectPolicy.anchorForPreset(Preset.NONE));
    }

    @Test
    void policyEnforcesHysteresisContinuousTargetsAndExponentialDamping() {
        // Activation hysteresis: stays active at 0.015F if already active, does not activate from NONE at 0.015F.
        assertEquals(Preset.NONE, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.NONE, 0.015F, false));
        assertEquals(Preset.MILD, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.MILD, 0.015F, false));
        assertEquals(Preset.NONE, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.MILD, 0.010F, false));

        // MILD <-> INTENSE hysteresis band [0.46, 0.55).
        assertEquals(Preset.MILD, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.MILD, 0.50F, false));
        assertEquals(Preset.INTENSE, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.MILD, 0.55F, false));
        assertEquals(Preset.INTENSE, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.INTENSE, 0.50F, false));
        assertEquals(Preset.MILD, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.INTENSE, 0.45F, false));
        assertEquals(Preset.COLLAPSE, SpatialPostEffectPolicy.selectPresetWithHysteresis(Preset.MILD, 0.30F, true));

        // Continuous target uniforms without 3-tier jumps and respecting desaturation cap <= 0.62.
        assertEquals(UniformState.ZERO, SpatialPostEffectPolicy.computeTargetUniforms(0.0F, false));
        UniformState mildMid = SpatialPostEffectPolicy.computeTargetUniforms(0.35F, false);
        assertEquals(0.12F, mildMid.lensStrength(), 1e-4F);
        assertEquals(0.5F, mildMid.shearPixels(), 1e-4F);
        assertEquals(0.18F, mildMid.desaturate(), 1e-4F);
        assertEquals(0.0F, mildMid.collapseFactor(), 1e-4F);

        UniformState intenseMax = SpatialPostEffectPolicy.computeTargetUniforms(1.0F, false);
        assertEquals(0.26F, intenseMax.lensStrength(), 1e-4F);
        assertEquals(1.1F, intenseMax.shearPixels(), 1e-4F);
        assertEquals(0.38F, intenseMax.desaturate(), 1e-4F);
        assertEquals(0.35F, intenseMax.collapseFactor(), 1e-4F);

        UniformState collapseMax = SpatialPostEffectPolicy.computeTargetUniforms(1.0F, true);
        assertEquals(0.42F, collapseMax.lensStrength(), 1e-4F);
        assertEquals(1.8F, collapseMax.shearPixels(), 1e-4F);
        assertEquals(0.62F, collapseMax.desaturate(), 1e-4F);
        assertEquals(1.0F, collapseMax.collapseFactor(), 1e-4F);

        UniformState prev = UniformState.ZERO;
        for (int i = 1; i <= 20; i++) {
            UniformState cur = SpatialPostEffectPolicy.computeTargetUniforms(i / 20.0F, true);
            assertTrue(cur.desaturate() <= SpatialPostEffectPolicy.MAX_DESATURATE + 1e-5F,
                "Target desaturation must never exceed 0.62");
            assertTrue(cur.lensStrength() >= prev.lensStrength() - 1e-5F,
                "Target lensStrength must rise monotonically");
            prev = cur;
        }

        // Per-frame exponential damping lerp (attack rises smoothly, release fades cleanly to ZERO).
        UniformState step1 = SpatialPostEffectPolicy.dampUniforms(UniformState.ZERO, UniformState.INTENSE_ANCHOR, 1.0F / 60.0F);
        assertTrue(step1.lensStrength() > 0.0F && step1.lensStrength() < UniformState.INTENSE_ANCHOR.lensStrength(),
            "Single frame attack must ease in smoothly rather than hard-snapping");
        UniformState settled = step1;
        for (int i = 0; i < 120; i++) {
            settled = SpatialPostEffectPolicy.dampUniforms(settled, UniformState.INTENSE_ANCHOR, 1.0F / 60.0F);
        }
        assertEquals(UniformState.INTENSE_ANCHOR.lensStrength(), settled.lensStrength(), 0.005F);

        UniformState fading = settled;
        for (int i = 0; i < 180; i++) {
            fading = SpatialPostEffectPolicy.dampUniforms(fading, UniformState.ZERO, 1.0F / 60.0F);
        }
        assertEquals(UniformState.ZERO, fading, "Release damping must eventually settle cleanly to ZERO");
    }

    @Test
    void policyEnforcesFeatheredVignetteSmoothVacuumTagAndEnergyFlashEaseOut() {
        // Multi-layer feathered vignette must decay monotonically from outer to inner layers.
        int prevNormal = Integer.MAX_VALUE;
        int prevCollapse = Integer.MAX_VALUE;
        for (int layer = 0; layer < 6; layer++) {
            int normalA = SpatialPostEffectPolicy.featheredVignetteLayerAlpha(1.0F, false, layer, 6);
            int collapseA = SpatialPostEffectPolicy.featheredVignetteLayerAlpha(1.0F, true, layer, 6);
            assertTrue(normalA < prevNormal && normalA <= 16, "Normal feather alpha must decrease smoothly");
            assertTrue(collapseA < prevCollapse && collapseA <= 28, "Collapse feather alpha must decrease smoothly");
            prevNormal = normalA;
            prevCollapse = collapseA;
        }
        assertEquals(0, SpatialPostEffectPolicy.featheredVignetteLayerAlpha(0.01F, true, 0, 6));

        // Vacuum tag must fade smoothly from 0 (no 56% hard pop at 0.35).
        assertEquals(0.0F, SpatialPostEffectPolicy.vacuumTagAlpha(0.0F), 1e-6F);
        assertEquals(0.0F, SpatialPostEffectPolicy.vacuumTagAlpha(0.22F), 1e-6F);
        float at035 = SpatialPostEffectPolicy.vacuumTagAlpha(0.35F);
        assertTrue(at035 > 0.05F && at035 < 0.30F,
            "Vacuum tag at intensity=0.35 must be gently faded in (<0.30), not 56% hard pop; got " + at035);
        assertTrue(SpatialPostEffectPolicy.vacuumTagAlpha(0.50F) > at035);
        assertEquals(1.0F, SpatialPostEffectPolicy.vacuumTagAlpha(0.68F), 1e-5F);

        // Energy flash must ease out smoothly over 4 ticks with sub-tick interpolation.
        float f4 = SpatialPostEffectPolicy.energyFlashEaseOut(4, 0.0F, 4);
        float f35 = SpatialPostEffectPolicy.energyFlashEaseOut(4, 0.5F, 4);
        float f2 = SpatialPostEffectPolicy.energyFlashEaseOut(2, 0.0F, 4);
        float f1 = SpatialPostEffectPolicy.energyFlashEaseOut(1, 0.0F, 4);
        float f0 = SpatialPostEffectPolicy.energyFlashEaseOut(0, 0.0F, 4);
        assertEquals(1.0F, f4, 1e-5F);
        assertTrue(f4 > f35 && f35 > f2 && f2 > f1 && f1 > 0.0F);
        assertEquals(0.0F, f0, 1e-6F);
    }

    @Test
    void rendererStreamsDynamicUniformsAndUsesCrossFrameResourcePool() throws Exception {
        String renderer = read(JAVA.resolve("client/SpatialPostEffectRenderer.java"));
        assertTrue(renderer.contains("SpatialPostEffectPolicy.selectPresetWithHysteresis("),
            "Renderer must stabilize presets with hysteresis");
        assertTrue(renderer.contains("SpatialPostEffectPolicy.computeTargetUniforms("),
            "Renderer must compute continuous target uniforms");
        assertTrue(renderer.contains("SpatialPostEffectPolicy.dampUniforms("),
            "Renderer must apply per-frame exponential damping lerp");
        assertTrue(renderer.contains("pushDynamicUniforms(") && renderer.contains("writeToBuffer("),
            "Renderer must actually push dynamic DistortionConfig uniforms to PostChain");
        assertTrue(renderer.contains("CrossFrameResourcePool") && renderer.contains(".endFrame()"),
            "Renderer must reuse RenderTargets via CrossFrameResourcePool");
        assertFalse(renderer.contains("GraphicsResourceAllocator.UNPOOLED"),
            "Renderer must not allocate unpooled RenderTargets every frame");
    }

    @Test
    void hudOverlayGatesOnlyRefractionFrameAndPreservesDomainAuthorityIndicator() throws Exception {
        String hud = read(JAVA.resolve("client/NihilityHudOverlay.java"));
        int postOffIdx = hud.indexOf("boolean postOff = ModConfig.SPATIAL_POST_MODE.get() == SpatialPostMode.OFF;");
        int frameIntensityIdx = hud.indexOf("SpatialPostEffectPolicy.effectiveHudIntensity(");
        int frameGateIdx = hud.indexOf("if (frameIntensity > SpatialPostEffectPolicy.ACTIVATION_THRESHOLD)");
        int featherIdx = hud.indexOf("SpatialPostEffectPolicy.featheredVignetteLayerAlpha(", frameGateIdx);
        int domainIdx = hud.indexOf("float tagAlpha = SpatialPostEffectPolicy.vacuumTagAlpha(intensity);", frameGateIdx);

        assertTrue(postOffIdx > 0, "HUD must compute postOff from ModConfig.SPATIAL_POST_MODE");
        assertTrue(frameIntensityIdx > postOffIdx, "HUD must compute frameIntensity via SpatialPostEffectPolicy");
        assertTrue(hud.contains("SpatialPostEffectRenderer.isFallbackActive()"),
            "HUD must query SpatialPostEffectRenderer.isFallbackActive()");
        assertTrue(frameGateIdx > frameIntensityIdx && featherIdx > frameGateIdx,
            "2D feathered vignette frame must be gated by frameIntensity");
        assertTrue(domainIdx > featherIdx, "Domain/law/authority indicator must follow the gated feathered vignette");
        assertFalse(hud.contains("Math.max(0.56F"), "Vacuum HUD tag must not hard-pop at 56% opacity");
        assertTrue(hud.contains("SpatialPostEffectPolicy.energyFlashEaseOut("),
            "HUD energy flash must use smooth 3-4 frame ease-out instead of hard white cut");
        assertFalse(hud.contains("boolean flashing = NihilityHudState.energyFlashTicks() > 0;"),
            "HUD must not use binary hard-white flashing toggle");

        // Verify the frameIntensity if-block closes before the vacuumTagAlpha domain indicator.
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
            "frameIntensity gate block must close BEFORE vacuumTagAlpha so OFF never hides the Law/Authority HUD");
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
