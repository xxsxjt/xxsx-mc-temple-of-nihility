package com.templenihility.client;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.templenihility.TempleNihilityMod;
import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import com.templenihility.client.SpatialPostEffectPolicy.Backend;
import com.templenihility.client.SpatialPostEffectPolicy.Preset;
import com.templenihility.config.ModConfig;
import com.templenihility.config.SpatialPostMode;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Client-side post-processing renderer for Nihility spatial-shear & collapse distortion.
 *
 * <p>Uses {@link SpatialPostEffectPolicy} with {@link ModConfig#SPATIAL_POST_MODE} /
 * {@link ModConfig#SPATIAL_POST_STRENGTH}, Iris/Oculus detection, and runtime failure tracking.
 * When disabled ({@link SpatialPostMode#OFF}) it stays completely inert; when missing resources
 * or runtime errors occur it degrades safely to {@link Backend#GEOMETRY_FALLBACK} without crashing.
 */
public final class SpatialPostEffectRenderer {
    public static final Identifier RELOAD_LISTENER_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "spatial_post_effect");
    public static final Identifier SHADER_LOCATION =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "post/spatial_shear");
    public static final Identifier PRESET_MILD =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "spatial_shear_mild");
    public static final Identifier PRESET_INTENSE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "spatial_shear_intense");
    public static final Identifier PRESET_COLLAPSE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "spatial_collapse");

    public static final String UNIFORM_BLOCK = "DistortionConfig";
    public static final String UNIFORM_LENS_STRENGTH = "LensStrength";
    public static final String UNIFORM_SHEAR_PIXELS = "ShearPixels";
    public static final String UNIFORM_DESATURATE = "Desaturate";
    public static final String UNIFORM_COLLAPSE_FACTOR = "CollapseFactor";

    private static final Identifier SHADER_RESOURCE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "shaders/post/spatial_shear.fsh");
    private static final Identifier MILD_RESOURCE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "post_effect/spatial_shear_mild.json");
    private static final Identifier INTENSE_RESOURCE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "post_effect/spatial_shear_intense.json");
    private static final Identifier COLLAPSE_RESOURCE =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "post_effect/spatial_collapse.json");

    public record UniformValues(float lensStrength, float shearPixels, float desaturate, float collapseFactor) {
        public static final UniformValues ZERO = new UniformValues(0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static volatile boolean runtimeFailed;
    private static volatile boolean resourcesValidated;
    private static volatile boolean fallbackActive;
    private static volatile boolean failureLogged;
    private static volatile Backend activeBackend = Backend.DISABLED;
    private static volatile Preset activePreset = Preset.NONE;
    private static volatile UniformValues lastUniformValues = UniformValues.ZERO;

    private static volatile boolean irisChecked;
    private static volatile Method irisGetInstanceMethod;
    private static volatile Method irisIsShaderPackInUseMethod;

    private SpatialPostEffectRenderer() {
    }

    public static boolean isFallbackActive() {
        return fallbackActive;
    }

    public static boolean isRuntimeFailed() {
        return runtimeFailed;
    }

    public static Backend activeBackend() {
        return activeBackend;
    }

    public static Preset activePreset() {
        return activePreset;
    }

    public static UniformValues lastUniformValues() {
        return lastUniformValues;
    }

    public static Identifier presetIdFor(Preset preset) {
        if (preset == null) {
            return null;
        }
        return switch (preset) {
            case MILD -> PRESET_MILD;
            case INTENSE -> PRESET_INTENSE;
            case COLLAPSE -> PRESET_COLLAPSE;
            case NONE -> null;
        };
    }

    public static UniformValues uniformsForPreset(Preset preset) {
        if (preset == null) {
            return UniformValues.ZERO;
        }
        return switch (preset) {
            case MILD -> new UniformValues(0.35F, 2.0F, 0.30F, 0.0F);
            case INTENSE -> new UniformValues(0.65F, 3.0F, 0.55F, 0.35F);
            case COLLAPSE -> new UniformValues(0.90F, 4.0F, 0.85F, 1.0F);
            case NONE -> UniformValues.ZERO;
        };
    }

    public static void registerReloadListener(AddClientReloadListenersEvent event) {
        event.addListener(RELOAD_LISTENER_ID, (ResourceManagerReloadListener) SpatialPostEffectRenderer::onResourceManagerReload);
    }

    public static void onResourceManagerReload(ResourceManager resourceManager) {
        runtimeFailed = false;
        failureLogged = false;
        resourcesValidated = true;
        activePreset = Preset.NONE;
        lastUniformValues = UniformValues.ZERO;

        if (resourceManager == null) {
            markRuntimeFailure("ResourceManager unavailable during spatial_shear reload", null);
            return;
        }
        boolean allPresent = resourceManager.getResource(SHADER_RESOURCE).isPresent()
            && resourceManager.getResource(MILD_RESOURCE).isPresent()
            && resourceManager.getResource(INTENSE_RESOURCE).isPresent()
            && resourceManager.getResource(COLLAPSE_RESOURCE).isPresent();
        if (!allPresent) {
            markRuntimeFailure("Missing spatial_shear shader or post_effect preset resources", null);
            return;
        }
        Backend backend = SpatialPostEffectPolicy.resolveBackend(configuredMode(), isShaderModActive(), false);
        activeBackend = backend;
        fallbackActive = backend == Backend.GEOMETRY_FALLBACK;
    }

    public static void reset() {
        activePreset = Preset.NONE;
        lastUniformValues = UniformValues.ZERO;
        Backend backend = SpatialPostEffectPolicy.resolveBackend(configuredMode(), isShaderModActive(), runtimeFailed);
        activeBackend = backend;
        fallbackActive = backend == Backend.GEOMETRY_FALLBACK;
    }

    public static void onRenderLevelAfter(RenderLevelStageEvent.AfterLevel event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null || mc.player.isSpectator()) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            return;
        }

        SpatialPostMode mode = configuredMode();
        float strength = configuredStrength();
        Backend backend = SpatialPostEffectPolicy.resolveBackend(mode, isShaderModActive(), runtimeFailed);
        activeBackend = backend;
        fallbackActive = backend == Backend.GEOMETRY_FALLBACK;

        if (backend != Backend.POST_PROCESS) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            return;
        }

        List<ZoneView> zones = ClientStasisZoneState.activeZones();
        if (zones.isEmpty()) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            return;
        }

        Vec3 eye = mc.player.getEyePosition();
        float rawIntensity = SpatialDistortionPolicy.computeProximityIntensity(eye.x, eye.y, eye.z, zones);
        boolean nearCollapse = SpatialDistortionPolicy.isNearCollapseZone(eye.x, eye.y, eye.z, zones);
        float effective = SpatialPostEffectPolicy.effectiveIntensity(rawIntensity, strength);
        Preset preset = SpatialPostEffectPolicy.selectPreset(effective, nearCollapse);

        if (preset == Preset.NONE) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            return;
        }

        Identifier presetId = presetIdFor(preset);
        UniformValues uniforms = uniformsForPreset(preset);
        if (presetId == null) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            return;
        }

        try {
            if (!resourcesValidated) {
                onResourceManagerReload(mc.getResourceManager());
                if (runtimeFailed) {
                    return;
                }
            }
            PostChain postChain = mc.getShaderManager().getPostChain(presetId, LevelTargetBundle.MAIN_TARGETS);
            if (postChain == null) {
                markRuntimeFailure("PostChain unavailable for preset " + presetId, null);
                return;
            }
            postChain.process(mc.getMainRenderTarget(), GraphicsResourceAllocator.UNPOOLED);
            activePreset = preset;
            lastUniformValues = uniforms;
        } catch (Throwable throwable) {
            markRuntimeFailure("Failed executing spatial_shear post-effect " + presetId, throwable);
        }
    }

    public static SpatialPostMode configuredMode() {
        try {
            SpatialPostMode mode = ModConfig.SPATIAL_POST_MODE.get();
            return mode == null ? SpatialPostMode.AUTO : mode;
        } catch (IllegalStateException ignored) {
            return SpatialPostMode.AUTO;
        }
    }

    public static float configuredStrength() {
        try {
            Double value = ModConfig.SPATIAL_POST_STRENGTH.get();
            return value == null ? 1.0F : value.floatValue();
        } catch (IllegalStateException ignored) {
            return 1.0F;
        }
    }

    public static boolean isShaderModActive() {
        boolean irisLoaded = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        if (!irisLoaded) {
            return false;
        }
        try {
            if (!irisChecked) {
                irisChecked = true;
                Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisGetInstanceMethod = apiClass.getMethod("getInstance");
                irisIsShaderPackInUseMethod = apiClass.getMethod("isShaderPackInUse");
            }
            if (irisGetInstanceMethod != null && irisIsShaderPackInUseMethod != null) {
                Object api = irisGetInstanceMethod.invoke(null);
                Object result = irisIsShaderPackInUseMethod.invoke(api);
                return Boolean.TRUE.equals(result);
            }
        } catch (Throwable ignored) {
            return true;
        }
        return true;
    }

    private static void markRuntimeFailure(String reason, Throwable cause) {
        runtimeFailed = true;
        fallbackActive = true;
        activeBackend = Backend.GEOMETRY_FALLBACK;
        activePreset = Preset.NONE;
        lastUniformValues = UniformValues.ZERO;
        if (!failureLogged) {
            failureLogged = true;
            if (cause != null) {
                TempleNihilityMod.LOGGER.warn("[SpatialPostEffect] {} — falling back to geometry cues", reason, cause);
            } else {
                TempleNihilityMod.LOGGER.warn("[SpatialPostEffect] {} — falling back to geometry cues", reason);
            }
        }
    }
}
