package com.templenihility.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.templenihility.TempleNihilityMod;
import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import com.templenihility.client.SpatialPostEffectPolicy.Backend;
import com.templenihility.client.SpatialPostEffectPolicy.Preset;
import com.templenihility.client.SpatialPostEffectPolicy.UniformState;
import com.templenihility.config.ModConfig;
import com.templenihility.config.SpatialPostMode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;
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
 * <p>Uses {@link SpatialPostEffectPolicy} for hysteresis-stabilized preset selection,
 * continuous uniform targeting, per-frame exponential damping, dynamic UBO updates on the
 * active {@link PostChain}, and pooled {@link CrossFrameResourcePool} target reuse to avoid
 * per-frame unpooled RenderTarget allocations.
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

    private static final int UNIFORM_BYTES = 4 * Float.BYTES;
    private static final int POOL_RETENTION_FRAMES = 3;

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

        public static UniformValues fromState(UniformState state) {
            if (state == null) {
                return ZERO;
            }
            return new UniformValues(
                state.lensStrength(),
                state.shearPixels(),
                state.desaturate(),
                state.collapseFactor());
        }
    }

    // Reused 16-byte direct std140 staging buffer (4 floats: LensStrength, ShearPixels, Desaturate, CollapseFactor).
    private static final ByteBuffer UNIFORM_STAGING =
        ByteBuffer.allocateDirect(UNIFORM_BYTES).order(ByteOrder.nativeOrder());

    private static volatile boolean runtimeFailed;
    private static volatile boolean resourcesValidated;
    private static volatile boolean fallbackActive;
    private static volatile boolean failureLogged;
    private static volatile boolean dynamicUniformPushFailed;
    private static volatile boolean dynamicUniformFailureLogged;
    private static volatile Backend activeBackend = Backend.DISABLED;
    private static volatile Preset activePreset = Preset.NONE;
    private static volatile UniformState smoothedUniforms = UniformState.ZERO;
    private static volatile UniformValues lastUniformValues = UniformValues.ZERO;
    private static volatile long lastRenderNanos = 0L;

    private static CrossFrameResourcePool resourcePool;
    private static volatile boolean poolNeedsClear;

    private static volatile Field postChainPassesField;
    private static volatile Field postPassUniformsField;
    private static volatile boolean reflectionInitialized;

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

    public static boolean isDynamicUniformPushActive() {
        return !dynamicUniformPushFailed;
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
        return UniformValues.fromState(SpatialPostEffectPolicy.anchorForPreset(preset));
    }

    public static void registerReloadListener(AddClientReloadListenersEvent event) {
        event.addListener(RELOAD_LISTENER_ID, (ResourceManagerReloadListener) SpatialPostEffectRenderer::onResourceManagerReload);
    }

    public static void onResourceManagerReload(ResourceManager resourceManager) {
        runtimeFailed = false;
        failureLogged = false;
        dynamicUniformPushFailed = false;
        dynamicUniformFailureLogged = false;
        resourcesValidated = true;
        activePreset = Preset.NONE;
        smoothedUniforms = UniformState.ZERO;
        lastUniformValues = UniformValues.ZERO;
        lastRenderNanos = 0L;
        schedulePoolClear();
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
        smoothedUniforms = UniformState.ZERO;
        lastUniformValues = UniformValues.ZERO;
        lastRenderNanos = 0L;
        schedulePoolClear();
        Backend backend = SpatialPostEffectPolicy.resolveBackend(configuredMode(), isShaderModActive(), runtimeFailed);
        activeBackend = backend;
        fallbackActive = backend == Backend.GEOMETRY_FALLBACK;
    }

    public static void onRenderLevelAfter(RenderLevelStageEvent.AfterLevel event) {
        drainPoolClear();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null || mc.player.isSpectator()) {
            clearActiveStateAndAgePool();
            return;
        }
        SpatialPostMode mode = configuredMode();
        float strength = configuredStrength();
        Backend backend = SpatialPostEffectPolicy.resolveBackend(mode, isShaderModActive(), runtimeFailed);
        activeBackend = backend;
        fallbackActive = backend == Backend.GEOMETRY_FALLBACK;
        if (backend != Backend.POST_PROCESS) {
            clearActiveStateAndAgePool();
            return;
        }

        float dtSeconds = computeFrameDeltaSeconds();
        List<ZoneView> zones = ClientStasisZoneState.activeZones();
        float effective = 0.0F;
        boolean nearCollapse = false;
        if (!zones.isEmpty()) {
            Vec3 eye = mc.player.getEyePosition();
            float rawIntensity = SpatialDistortionPolicy.computeProximityIntensity(eye.x, eye.y, eye.z, zones);
            nearCollapse = SpatialDistortionPolicy.isNearCollapseZone(eye.x, eye.y, eye.z, zones);
            effective = SpatialPostEffectPolicy.effectiveIntensity(rawIntensity, strength);
        }

        Preset targetPreset = SpatialPostEffectPolicy.selectPresetWithHysteresis(activePreset, effective, nearCollapse);
        UniformState targetUniforms = SpatialPostEffectPolicy.computeTargetUniforms(effective, nearCollapse);
        UniformState nextUniforms = SpatialPostEffectPolicy.dampUniforms(smoothedUniforms, targetUniforms, dtSeconds);
        smoothedUniforms = nextUniforms;

        if (!nextUniforms.isActive()) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            agePoolIfPresent();
            return;
        }

        Preset effectivePreset = targetPreset != Preset.NONE ? targetPreset : (activePreset != Preset.NONE ? activePreset : Preset.MILD);
        // When dynamic uniform push is active, reuse a single PostChain (PRESET_MILD) and stream
        // continuously damped uniforms into DistortionConfig so there is zero 3-tier hard switch.
        Identifier chainId = !dynamicUniformPushFailed ? PRESET_MILD : presetIdFor(effectivePreset);
        if (chainId == null) {
            activePreset = Preset.NONE;
            lastUniformValues = UniformValues.ZERO;
            agePoolIfPresent();
            return;
        }

        try {
            if (!resourcesValidated) {
                onResourceManagerReload(mc.getResourceManager());
                if (runtimeFailed) {
                    return;
                }
            }
            PostChain postChain = mc.getShaderManager().getPostChain(chainId, LevelTargetBundle.MAIN_TARGETS);
            if (postChain == null) {
                markRuntimeFailure("PostChain unavailable for preset " + chainId, null);
                return;
            }

            UniformValues pushedValues = UniformValues.fromState(nextUniforms);
            boolean pushed = !dynamicUniformPushFailed && pushDynamicUniforms(postChain, pushedValues);
            if (!pushed && !dynamicUniformPushFailed) {
                dynamicUniformPushFailed = true;
                if (!dynamicUniformFailureLogged) {
                    dynamicUniformFailureLogged = true;
                    TempleNihilityMod.LOGGER.warn(
                        "[SpatialPostEffect] Dynamic DistortionConfig UBO update unavailable; falling back to hysteresis presets");
                }
                Identifier fallbackId = presetIdFor(effectivePreset);
                if (fallbackId != null && !fallbackId.equals(chainId)) {
                    PostChain fallbackChain = mc.getShaderManager().getPostChain(fallbackId, LevelTargetBundle.MAIN_TARGETS);
                    if (fallbackChain != null) {
                        postChain = fallbackChain;
                    }
                }
                pushedValues = uniformsForPreset(effectivePreset);
            } else if (!pushed) {
                pushedValues = uniformsForPreset(effectivePreset);
            }

            GraphicsResourceAllocator allocator = obtainPooledAllocator();
            postChain.process(mc.getMainRenderTarget(), allocator);
            agePoolIfPresent();
            activePreset = effectivePreset;
            lastUniformValues = pushedValues;
        } catch (Throwable throwable) {
            markRuntimeFailure("Failed executing spatial_shear post-effect " + chainId, throwable);
        }
    }

    private static float computeFrameDeltaSeconds() {
        long now = System.nanoTime();
        long prev = lastRenderNanos;
        lastRenderNanos = now;
        if (prev == 0L || now <= prev) {
            return 0.016F;
        }
        float dt = (now - prev) * 1.0e-9F;
        return Math.max(0.001F, Math.min(0.1F, dt));
    }

    private static GraphicsResourceAllocator obtainPooledAllocator() {
        if (resourcePool == null) {
            resourcePool = new CrossFrameResourcePool(POOL_RETENTION_FRAMES);
        }
        return resourcePool;
    }

    private static void agePoolIfPresent() {
        if (resourcePool != null) {
            resourcePool.endFrame();
        }
    }

    private static void clearActiveStateAndAgePool() {
        activePreset = Preset.NONE;
        smoothedUniforms = UniformState.ZERO;
        lastUniformValues = UniformValues.ZERO;
        lastRenderNanos = 0L;
        agePoolIfPresent();
    }

    private static void schedulePoolClear() {
        poolNeedsClear = true;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                mc.execute(SpatialPostEffectRenderer::drainPoolClear);
            }
        } catch (Throwable ignored) {
            // Safe no-op in headless/unit-test environments.
        }
    }

    private static void drainPoolClear() {
        if (!poolNeedsClear) {
            return;
        }
        poolNeedsClear = false;
        if (resourcePool != null) {
            try {
                resourcePool.clear();
            } catch (Throwable ignored) {
                // Ignore if GL context is already torn down.
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static boolean pushDynamicUniforms(PostChain postChain, UniformValues values) {
        try {
            if (!reflectionInitialized) {
                reflectionInitialized = true;
                postChainPassesField = findField(PostChain.class, "passes", List.class);
            }
            if (postChainPassesField == null) {
                return false;
            }
            Object rawPasses = postChainPassesField.get(postChain);
            if (!(rawPasses instanceof List<?> passes) || passes.isEmpty()) {
                return false;
            }

            UNIFORM_STAGING.clear();
            UNIFORM_STAGING.putFloat(values.lensStrength());
            UNIFORM_STAGING.putFloat(values.shearPixels());
            UNIFORM_STAGING.putFloat(values.desaturate());
            UNIFORM_STAGING.putFloat(values.collapseFactor());
            UNIFORM_STAGING.flip();

            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            boolean updatedAny = false;

            for (Object pass : passes) {
                if (pass == null) {
                    continue;
                }
                if (postPassUniformsField == null) {
                    postPassUniformsField = findField(pass.getClass(), "customUniforms", Map.class);
                }
                if (postPassUniformsField == null) {
                    return false;
                }
                Object rawMap = postPassUniformsField.get(pass);
                if (!(rawMap instanceof Map<?, ?> uniformsMap)) {
                    continue;
                }
                Object entry = uniformsMap.get(UNIFORM_BLOCK);
                if (entry == null) {
                    continue;
                }
                if (entry instanceof GpuBuffer buf) {
                    if ((buf.usage() & GpuBuffer.USAGE_COPY_DST) != 0) {
                        UNIFORM_STAGING.rewind();
                        encoder.writeToBuffer(buf.slice(0, UNIFORM_BYTES), UNIFORM_STAGING);
                        updatedAny = true;
                    } else {
                        // One-time upgrade of a static UBO to a reusable COPY_DST UBO to avoid per-frame allocations.
                        UNIFORM_STAGING.rewind();
                        GpuBuffer writable = device.createBuffer(
                            () -> "templenihility:distortion_config",
                            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                            UNIFORM_STAGING);
                        try {
                            ((Map<String, Object>) uniformsMap).put(UNIFORM_BLOCK, writable);
                            buf.close();
                            updatedAny = true;
                        } catch (UnsupportedOperationException unsupported) {
                            writable.close();
                            return false;
                        }
                    }
                } else if (entry instanceof GpuBufferSlice slice) {
                    UNIFORM_STAGING.rewind();
                    encoder.writeToBuffer(slice, UNIFORM_STAGING);
                    updatedAny = true;
                }
            }
            return updatedAny;
        } catch (Throwable throwable) {
            if (!dynamicUniformFailureLogged) {
                dynamicUniformFailureLogged = true;
                TempleNihilityMod.LOGGER.warn(
                    "[SpatialPostEffect] Failed dynamic DistortionConfig UBO update; falling back to hysteresis presets",
                    throwable);
            }
            dynamicUniformPushFailed = true;
            return false;
        }
    }

    private static Field findField(Class<?> owner, String preferredName, Class<?> expectedType) {
        Class<?> current = owner;
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(preferredName);
                if (expectedType.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return f;
                }
            } catch (NoSuchFieldException ignored) {
                // Fallback to type scan below.
            }
            for (Field f : current.getDeclaredFields()) {
                if (expectedType.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return f;
                }
            }
            current = current.getSuperclass();
        }
        return null;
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
        smoothedUniforms = UniformState.ZERO;
        lastUniformValues = UniformValues.ZERO;
        lastRenderNanos = 0L;
        schedulePoolClear();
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
