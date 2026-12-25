package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.templenihility.client.ClientStasisZoneState;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import com.templenihility.client.SpatialPostEffectPolicy;
import com.templenihility.client.SpatialPostEffectRenderer;
import com.templenihility.config.SpatialPostMode;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Renders 8 distinct 3D world-space spatial architectures across Void Stasis fields,
 * Zeroing Altar rituals, and T4/T5 Boss domains.
 */
public final class SpatialDistortionRenderer {
    private static final int LON_SEGMENTS = 20;
    private static final int LAT_SEGMENTS = 12;
    private static final int RING_SEGMENTS = 48;
    private static final float TERMINUS_PILLAR_HEIGHT = 18.0F;

    private SpatialDistortionRenderer() {
    }

    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        SpatialPostMode postMode = SpatialPostEffectRenderer.configuredMode();
        SpatialPostEffectPolicy.Backend backend = SpatialPostEffectPolicy.resolveBackend(
            postMode,
            SpatialPostEffectRenderer.isShaderModActive(),
            SpatialPostEffectRenderer.isFallbackActive() || SpatialPostEffectRenderer.isRuntimeFailed());
        if (backend == SpatialPostEffectPolicy.Backend.DISABLED) {
            return;
        }
        List<ZoneView> zones = ClientStasisZoneState.activeZones();
        if (zones.isEmpty()) {
            return;
        }
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        if (camPos == null) {
            return;
        }
        double timeSeconds = (event.getLevelRenderState().gameTime % 24000L) / 20.0;
        PoseStack poseStack = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();

        for (ZoneView zone : zones) {
            if (zone.radius() <= 0.2F) {
                continue;
            }
            double relX = zone.x() - camPos.x;
            double relY = zone.y() - camPos.y;
            double relZ = zone.z() - camPos.z;
            if (relX * relX + relY * relY + relZ * relZ > 76.0 * 76.0) {
                continue;
            }

            final byte kind = zone.kind();
            final float radius = zone.radius() * SpatialDistortionPolicy.computeBreathingScale(timeSeconds, kind);
            final int[] shellRgb = SpatialDistortionPolicy.shellRgbForKind(kind);
            final int[] ringRgb = SpatialDistortionPolicy.ringRgbForKind(kind);
            final double localCamX = -relX;
            final double localCamY = -relY;
            final double localCamZ = -relZ;

            poseStack.pushPose();
            poseStack.translate(relX, relY, relZ);

            switch (kind) {
                case SpatialDistortionPolicy.KIND_MISSING_CUBE ->
                    renderMissingCutoutCube(poseStack, collector, radius, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_TERMINUS_RING ->
                    renderTerminusSkyCylinder(poseStack, collector, radius, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_ANCHOR ->
                    renderClockworkPrismCage(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_LENS ->
                    renderOpticalHexAperture(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_RITUAL ->
                    renderSanctuaryStrippingSpire(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_COLLAPSE ->
                    renderObsidianEclipseFracture(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_DOMAIN ->
                    renderArmillaryJudgmentDomain(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                case SpatialDistortionPolicy.KIND_BARRIER ->
                    renderDiamondGeodesicBarrier(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
                default ->
                    renderClockworkPrismCage(poseStack, collector, radius, localCamX, localCamY, localCamZ, timeSeconds, shellRgb, ringRgb);
            }

            poseStack.popPose();
        }
    }

    private static void renderClockworkPrismCage(PoseStack poseStack, SubmitNodeCollector collector,
                                                 float r, double camX, double camY, double camZ,
                                                 double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) -> {
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.045F, 0.30F);
            emitOctahedronPrismQuads(pose, consumer, r * 0.28F, t * 0.22, ringRgb[0], ringRgb[1], ringRgb[2], 56);
        });

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            emitShearRing(pose, consumer, r * 1.005F, 0.0, t * 0.08, ringRgb[0], ringRgb[1], ringRgb[2], 205, 2.2F);
            for (int i = 0; i < 12; i++) {
                double ang = (Math.PI * 2.0 * i) / 12.0;
                float len = (i % 3 == 0) ? r * 0.16F : r * 0.09F;
                float c = (float) Math.cos(ang);
                float s = (float) Math.sin(ang);
                emitLine(pose, consumer, c * (r - len), 0.0F, s * (r - len), c * (r + len * 0.35F), 0.0F, s * (r + len * 0.35F),
                    ringRgb[0], ringRgb[1], ringRgb[2], i % 3 == 0 ? 235 : 175, i % 3 == 0 ? 2.4F : 1.5F);
            }
            double minuteStep = Math.floor(t * 1.33) * (Math.PI / 6.0);
            double hourStep = Math.floor(t * 0.25) * (Math.PI / 6.0);
            emitLine(pose, consumer, 0.0F, 0.02F, 0.0F,
                (float) (Math.cos(minuteStep) * r * 0.80F), 0.02F, (float) (Math.sin(minuteStep) * r * 0.80F),
                240, 246, 255, 225, 2.4F);
            emitLine(pose, consumer, 0.0F, -0.02F, 0.0F,
                (float) (Math.cos(hourStep) * r * 0.50F), -0.02F, (float) (Math.sin(hourStep) * r * 0.50F),
                ringRgb[0], ringRgb[1], ringRgb[2], 210, 3.0F);
            emitOctahedronWireframe(pose, consumer, r * 0.96F, t * 0.14, ringRgb[0], ringRgb[1], ringRgb[2], 150, 1.5F);
            emitLine(pose, consumer, 0.0F, -r * 1.08F, 0.0F, 0.0F, r * 1.08F, 0.0F,
                ringRgb[0], ringRgb[1], ringRgb[2], 185, 1.8F);
        });
    }

    private static void renderOpticalHexAperture(PoseStack poseStack, SubmitNodeCollector collector,
                                                 float r, double camX, double camY, double camZ,
                                                 double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) -> {
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.048F, 0.34F);
            emitOctahedronPrismQuads(pose, consumer, r * 0.24F, -t * 0.35, ringRgb[0], ringRgb[1], ringRgb[2], 62);
        });

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            double spin = t * 0.34;
            emitShearRing(pose, consumer, r * 1.01F, 0.0, spin, ringRgb[0], ringRgb[1], ringRgb[2], 210, 2.2F);
            for (int layer = 0; layer < 2; layer++) {
                float yOff = layer == 0 ? 0.0F : r * 0.42F;
                float lr = layer == 0 ? r * 0.94F : r * 0.72F;
                double rot = layer == 0 ? spin : -spin * 1.25;
                for (int i = 0; i < 6; i++) {
                    double a0 = rot + (Math.PI * 2.0 * i) / 6.0;
                    double a1 = rot + (Math.PI * 2.0 * (i + 2)) / 6.0;
                    emitLine(pose, consumer,
                        (float) (Math.cos(a0) * lr), yOff, (float) (Math.sin(a0) * lr),
                        (float) (Math.cos(a1) * lr), yOff, (float) (Math.sin(a1) * lr),
                        ringRgb[0], ringRgb[1], ringRgb[2], layer == 0 ? 220 : 165, 2.0F);
                }
            }
            float c0 = r * 0.25F;
            float c1 = r * 1.08F;
            emitLine(pose, consumer, -c1, 0, 0, -c0, 0, 0, ringRgb[0], ringRgb[1], ringRgb[2], 200, 1.8F);
            emitLine(pose, consumer, c0, 0, 0, c1, 0, 0, ringRgb[0], ringRgb[1], ringRgb[2], 200, 1.8F);
            emitLine(pose, consumer, 0, 0, -c1, 0, 0, -c0, ringRgb[0], ringRgb[1], ringRgb[2], 200, 1.8F);
            emitLine(pose, consumer, 0, 0, c0, 0, 0, c1, ringRgb[0], ringRgb[1], ringRgb[2], 200, 1.8F);
            emitLine(pose, consumer, 0, -c1, 0, 0, -c0, 0, ringRgb[0], ringRgb[1], ringRgb[2], 185, 1.8F);
            emitLine(pose, consumer, 0, c0, 0, 0, c1, 0, ringRgb[0], ringRgb[1], ringRgb[2], 185, 1.8F);
        });
    }

    private static void renderSanctuaryStrippingSpire(PoseStack poseStack, SubmitNodeCollector collector,
                                                      float r, double camX, double camY, double camZ,
                                                      double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) -> {
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.052F, 0.34F);
            emitCylinderCurtain(pose, consumer, r * 0.86F, -0.65F, Math.max(3.2F, r * 1.1F), ringRgb[0], ringRgb[1], ringRgb[2], 42, 8);
        });

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            double spin = t * 0.42;
            float floorY = -0.65F;
            float spireH = Math.max(4.0F, r * 1.35F);
            for (int i = 0; i < 4; i++) {
                double ang = spin * 0.4 + i * (Math.PI * 0.5);
                float bx = (float) (Math.cos(ang) * r * 0.85F);
                float bz = (float) (Math.sin(ang) * r * 0.85F);
                emitLine(pose, consumer, bx, floorY, bz, bx * 0.18F, spireH, bz * 0.18F,
                    ringRgb[0], ringRgb[1], ringRgb[2], 225, 2.3F);
            }
            emitRegularPolygon(pose, consumer, r * 0.92F, floorY, 4, spin, ringRgb[0], ringRgb[1], ringRgb[2], 215, 2.1F);
            emitRegularPolygon(pose, consumer, r * 0.92F, floorY, 4, spin + Math.PI * 0.25, ringRgb[0], ringRgb[1], ringRgb[2], 215, 2.1F);
            emitRegularPolygon(pose, consumer, r * 0.58F, floorY + 0.06F, 4, -spin * 1.4, ringRgb[0], ringRgb[1], ringRgb[2], 175, 1.6F);
            emitLatitudeHalo(pose, consumer, r * 0.78F, 0.38, ringRgb[0], ringRgb[1], ringRgb[2], 180, 1.7F);
            emitLatitudeHalo(pose, consumer, r * 0.55F, 0.82, ringRgb[0], ringRgb[1], ringRgb[2], 165, 1.5F);
        });
    }

    private static void renderObsidianEclipseFracture(PoseStack poseStack, SubmitNodeCollector collector,
                                                      float r, double camX, double camY, double camZ,
                                                      double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) -> {
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.055F, 0.24F);
            float pulseCore = r * (0.20F + 0.05F * (float) Math.sin(t * 5.0));
            emitOctahedronPrismQuads(pose, consumer, pulseCore, t * 1.15, 16, 18, 22, 168);
        });

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            double spin = t * 0.46;
            emitShearRing(pose, consumer, r * 1.008F, 0.0, spin * 0.5, ringRgb[0], ringRgb[1], ringRgb[2], 240, 3.0F);
            emitShearRing(pose, consumer, r * 1.015F, Math.toRadians(44.0), spin, ringRgb[0], ringRgb[1], ringRgb[2], 205, 2.2F);
            emitShearRing(pose, consumer, r * 0.990F, Math.toRadians(-56.0), -spin * 1.15, ringRgb[0], ringRgb[1], ringRgb[2], 190, 2.0F);
            for (int i = 0; i < 6; i++) {
                double baseAng = spin * 0.25 + (Math.PI * 2.0 * i) / 6.0;
                double elev = ((i % 2 == 0) ? 0.32 : -0.28);
                float px = (float) (Math.cos(baseAng) * Math.cos(elev) * r * 1.05F);
                float py = (float) (Math.sin(elev) * r * 1.05F);
                float pz = (float) (Math.sin(baseAng) * Math.cos(elev) * r * 1.05F);
                for (int seg = 1; seg <= 3; seg++) {
                    float frac = 1.0F - seg * 0.26F;
                    double jitterA = baseAng + ((seg % 2 == 0) ? 0.16 : -0.14);
                    double jitterE = elev + ((seg == 2) ? 0.18 : -0.10);
                    float nx = (float) (Math.cos(jitterA) * Math.cos(jitterE) * r * frac);
                    float ny = (float) (Math.sin(jitterE) * r * frac);
                    float nz = (float) (Math.sin(jitterA) * Math.cos(jitterE) * r * frac);
                    emitLine(pose, consumer, px, py, pz, nx, ny, nz, ringRgb[0], ringRgb[1], ringRgb[2], 235 - seg * 25, 2.6F - seg * 0.35F);
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
            emitLine(pose, consumer, 0.0F, r * 0.92F, 0.0F, 0.0F, r * 1.48F, 0.0F, ringRgb[0], ringRgb[1], ringRgb[2], 235, 3.0F);
            emitLine(pose, consumer, 0.0F, -r * 0.92F, 0.0F, 0.0F, -r * 1.38F, 0.0F, ringRgb[0], ringRgb[1], ringRgb[2], 210, 2.6F);
        });
    }

    private static void renderArmillaryJudgmentDomain(PoseStack poseStack, SubmitNodeCollector collector,
                                                      float r, double camX, double camY, double camZ,
                                                      double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) ->
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.042F, 0.28F));

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            double spin = t * 0.28;
            emitShearRing(pose, consumer, r * 1.01F, 0.0, spin * 0.45, ringRgb[0], ringRgb[1], ringRgb[2], 225, 2.5F);
            emitShearRing(pose, consumer, r * 0.96F, Math.toRadians(60.0), spin * 0.85, ringRgb[0], ringRgb[1], ringRgb[2], 215, 2.3F);
            emitShearRing(pose, consumer, r * 0.91F, Math.toRadians(-60.0), -spin * 0.72 + 1.04, ringRgb[0], ringRgb[1], ringRgb[2], 205, 2.2F);
            emitShearRing(pose, consumer, r * 0.68F, Math.toRadians(90.0), spin * 0.55, ringRgb[0], ringRgb[1], ringRgb[2], 185, 1.9F);
            float gy = -1.05F;
            emitHorizontalCircle(pose, consumer, r * 0.98F, gy, ringRgb[0], ringRgb[1], ringRgb[2], 215, 2.2F);
            emitHorizontalCircle(pose, consumer, r * 0.52F, gy, ringRgb[0], ringRgb[1], ringRgb[2], 175, 1.6F);
            for (int i = 0; i < 8; i++) {
                double ang = spin * 0.15 + (Math.PI * 2.0 * i) / 8.0;
                float c = (float) Math.cos(ang);
                float s = (float) Math.sin(ang);
                emitLine(pose, consumer, c * r * 0.20F, gy, s * r * 0.20F, c * r * 0.98F, gy, s * r * 0.98F,
                    ringRgb[0], ringRgb[1], ringRgb[2], 185, 1.7F);
            }
        });
    }

    private static void renderDiamondGeodesicBarrier(PoseStack poseStack, SubmitNodeCollector collector,
                                                     float r, double camX, double camY, double camZ,
                                                     double t, int[] shellRgb, int[] ringRgb) {
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) -> {
            emitRefractionDome(pose, consumer, r, camX, camY, camZ, shellRgb[0], shellRgb[1], shellRgb[2], 0.068F, 0.42F);
            emitPerimeterWallFacets(pose, consumer, r * 0.96F, t * 0.20, ringRgb[0], ringRgb[1], ringRgb[2], 78);
        });

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            double spin = t * 0.30;
            emitOctahedronWireframe(pose, consumer, r * 1.04F, spin, ringRgb[0], ringRgb[1], ringRgb[2], 240, 2.5F);
            emitOctahedronWireframe(pose, consumer, r * 1.04F, spin + Math.PI * 0.25, ringRgb[0], ringRgb[1], ringRgb[2], 205, 1.9F);
            emitLatitudeHalo(pose, consumer, r * 1.01F, 0.0, ringRgb[0], ringRgb[1], ringRgb[2], 220, 2.0F);
            emitLatitudeHalo(pose, consumer, r * 1.01F, 0.58, ringRgb[0], ringRgb[1], ringRgb[2], 180, 1.6F);
            emitLatitudeHalo(pose, consumer, r * 1.01F, -0.58, ringRgb[0], ringRgb[1], ringRgb[2], 180, 1.6F);
        });
    }

    private static void renderMissingCutoutCube(PoseStack poseStack, SubmitNodeCollector collector,
                                                float half, double t, int[] shellRgb, int[] ringRgb) {
        final float h = Math.max(0.8F, half);
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) ->
            emitTranslucentCube(pose, consumer, h, shellRgb[0], shellRgb[1], shellRgb[2], 138));

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            emitCubeWireframeWithShearX(pose, consumer, h * 1.008F, ringRgb[0], ringRgb[1], ringRgb[2], 235, 2.5F);
            emitOctahedronWireframe(pose, consumer, h * 0.56F, -t * 1.15, ringRgb[0], ringRgb[1], ringRgb[2], 205, 1.9F);
        });
    }

    private static void renderTerminusSkyCylinder(PoseStack poseStack, SubmitNodeCollector collector,
                                                  float r, double t, int[] shellRgb, int[] ringRgb) {
        final float baseY = -1.0F;
        final float topY = baseY + TERMINUS_PILLAR_HEIGHT;
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) ->
            emitCylinderCurtain(pose, consumer, r, baseY, topY, shellRgb[0], shellRgb[1], shellRgb[2], 46, 12));

        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
            emitHorizontalCircle(pose, consumer, r, baseY + 0.08F, ringRgb[0], ringRgb[1], ringRgb[2], 250, 3.2F);
            emitHorizontalCircle(pose, consumer, Math.max(0.4F, r - 0.35F), baseY + 0.14F, ringRgb[0], ringRgb[1], ringRgb[2], 210, 2.0F);
            emitHorizontalCircle(pose, consumer, r, baseY + 6.5F, ringRgb[0], ringRgb[1], ringRgb[2], 160, 1.8F);
            emitHorizontalCircle(pose, consumer, r, topY, ringRgb[0], ringRgb[1], ringRgb[2], 225, 2.6F);
            int pillars = 12;
            double drift = t * 0.18;
            for (int i = 0; i < pillars; i++) {
                double ang = drift + (Math.PI * 2.0 * i) / pillars;
                float px = (float) (Math.cos(ang) * r);
                float pz = (float) (Math.sin(ang) * r);
                emitLine(pose, consumer, px, baseY, pz, px, topY, pz,
                    ringRgb[0], ringRgb[1], ringRgb[2], (i % 3 == 0) ? 235 : 165, (i % 3 == 0) ? 2.6F : 1.7F);
            }
        });
    }

    private static void emitRefractionDome(PoseStack.Pose pose, VertexConsumer consumer,
                                           float radius, double camX, double camY, double camZ,
                                           int r, int g, int b, float centerAlpha, float rimAlpha) {
        double camLen = Math.sqrt(camX * camX + camY * camY + camZ * camZ);
        double vx = camLen > 1e-4 ? camX / camLen : 0.0;
        double vy = camLen > 1e-4 ? camY / camLen : 1.0;
        double vz = camLen > 1e-4 ? camZ / camLen : 0.0;

        for (int lat = 0; lat < LAT_SEGMENTS; lat++) {
            double phi0 = -Math.PI * 0.5 + Math.PI * lat / LAT_SEGMENTS;
            double phi1 = -Math.PI * 0.5 + Math.PI * (lat + 1) / LAT_SEGMENTS;
            double cosP0 = Math.cos(phi0);
            double sinP0 = Math.sin(phi0);
            double cosP1 = Math.cos(phi1);
            double sinP1 = Math.sin(phi1);

            for (int lon = 0; lon < LON_SEGMENTS; lon++) {
                double th0 = (Math.PI * 2.0 * lon) / LON_SEGMENTS;
                double th1 = (Math.PI * 2.0 * (lon + 1)) / LON_SEGMENTS;
                double cosT0 = Math.cos(th0);
                double sinT0 = Math.sin(th0);
                double cosT1 = Math.cos(th1);
                double sinT1 = Math.sin(th1);

                double midPhi = 0.5 * (phi0 + phi1);
                double midTh = 0.5 * (th0 + th1);
                double nx = Math.cos(midPhi) * Math.cos(midTh);
                double ny = Math.sin(midPhi);
                double nz = Math.cos(midPhi) * Math.sin(midTh);
                double absDot = Math.abs(nx * vx + ny * vy + nz * vz);

                double equatorBoost = 1.0 + 0.25 * Math.exp(-ny * ny * 10.0);
                float alphaF = Math.min(0.56F,
                    SpatialDistortionPolicy.computeFresnelAlpha(absDot, centerAlpha, rimAlpha) * (float) equatorBoost);
                int a = Math.max(4, Math.min(255, (int) (alphaF * 255.0F)));

                consumer.addVertex(pose, (float) (radius * cosP0 * cosT0), (float) (radius * sinP0), (float) (radius * cosP0 * sinT0)).setColor(r, g, b, a);
                consumer.addVertex(pose, (float) (radius * cosP0 * cosT1), (float) (radius * sinP0), (float) (radius * cosP0 * sinT1)).setColor(r, g, b, a);
                consumer.addVertex(pose, (float) (radius * cosP1 * cosT1), (float) (radius * sinP1), (float) (radius * cosP1 * sinT1)).setColor(r, g, b, a);
                consumer.addVertex(pose, (float) (radius * cosP1 * cosT0), (float) (radius * sinP1), (float) (radius * cosP1 * sinT0)).setColor(r, g, b, a);
            }
        }
    }

    private static void emitOctahedronPrismQuads(PoseStack.Pose pose, VertexConsumer consumer,
                                                 float s, double rot, int r, int g, int b, int a) {
        float c0 = (float) Math.cos(rot) * s;
        float s0 = (float) Math.sin(rot) * s;
        float c1 = (float) Math.cos(rot + Math.PI * 0.5) * s;
        float s1 = (float) Math.sin(rot + Math.PI * 0.5) * s;
        float[][] eq = { { c0, s0 }, { c1, s1 }, { -c0, -s0 }, { -c1, -s1 } };
        float h = s * 1.38F;
        for (int i = 0; i < 4; i++) {
            float[] p0 = eq[i];
            float[] p1 = eq[(i + 1) % 4];
            emitQuadBothSides(pose, consumer, p0[0], 0.0F, p0[1], p1[0], 0.0F, p1[1], 0.0F, h, 0.0F, 0.0F, h, 0.0F, r, g, b, a);
            emitQuadBothSides(pose, consumer, p0[0], 0.0F, p0[1], p1[0], 0.0F, p1[1], 0.0F, -h, 0.0F, 0.0F, -h, 0.0F, r, g, b, a);
        }
    }

    private static void emitPerimeterWallFacets(PoseStack.Pose pose, VertexConsumer consumer,
                                                float r, double rot, int cr, int cg, int cb, int a) {
        int panels = 12;
        float halfH = Math.min(2.2F, r * 0.32F);
        for (int i = 0; i < panels; i++) {
            if (i % 2 != 0) continue;
            double a0 = rot + (Math.PI * 2.0 * i) / panels;
            double a1 = rot + (Math.PI * 2.0 * (i + 0.72)) / panels;
            float x0 = (float) (Math.cos(a0) * r);
            float z0 = (float) (Math.sin(a0) * r);
            float x1 = (float) (Math.cos(a1) * r);
            float z1 = (float) (Math.sin(a1) * r);
            emitQuadBothSides(pose, consumer, x0, -halfH, z0, x1, -halfH, z1, x1, halfH, z1, x0, halfH, z0, cr, cg, cb, a);
        }
    }

    private static void emitTranslucentCube(PoseStack.Pose pose, VertexConsumer consumer,
                                            float h, int r, int g, int b, int a) {
        emitQuadBothSides(pose, consumer, -h, h, -h,  h, h, -h,  h, h, h,  -h, h, h, r, g, b, a);
        emitQuadBothSides(pose, consumer, -h, -h, h,  h, -h, h,  h, -h, -h,  -h, -h, -h, r, g, b, a);
        emitQuadBothSides(pose, consumer, -h, -h, h,  -h, h, h,  h, h, h,  h, -h, h, r, g, b, a);
        emitQuadBothSides(pose, consumer, h, -h, -h,  h, h, -h,  -h, h, -h,  -h, -h, -h, r, g, b, a);
        emitQuadBothSides(pose, consumer, h, -h, h,  h, h, h,  h, h, -h,  h, -h, -h, r, g, b, a);
        emitQuadBothSides(pose, consumer, -h, -h, -h,  -h, h, -h,  -h, h, h,  -h, -h, h, r, g, b, a);
    }

    private static void emitQuadBothSides(PoseStack.Pose pose, VertexConsumer consumer,
                                          float x0, float y0, float z0,
                                          float x1, float y1, float z1,
                                          float x2, float y2, float z2,
                                          float x3, float y3, float z3,
                                          int r, int g, int b, int a) {
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        consumer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);

        consumer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a);
    }

    private static void emitCylinderCurtain(PoseStack.Pose pose, VertexConsumer consumer,
                                            float radius, float yBottom, float yTop,
                                            int r, int g, int b, int bottomAlpha, int topAlpha) {
        int segs = 32;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float x0 = (float) (Math.cos(a0) * radius);
            float z0 = (float) (Math.sin(a0) * radius);
            float x1 = (float) (Math.cos(a1) * radius);
            float z1 = (float) (Math.sin(a1) * radius);

            consumer.addVertex(pose, x0, yBottom, z0).setColor(r, g, b, bottomAlpha);
            consumer.addVertex(pose, x1, yBottom, z1).setColor(r, g, b, bottomAlpha);
            consumer.addVertex(pose, x1, yTop, z1).setColor(r, g, b, topAlpha);
            consumer.addVertex(pose, x0, yTop, z0).setColor(r, g, b, topAlpha);

            consumer.addVertex(pose, x0, yTop, z0).setColor(r, g, b, topAlpha);
            consumer.addVertex(pose, x1, yTop, z1).setColor(r, g, b, topAlpha);
            consumer.addVertex(pose, x1, yBottom, z1).setColor(r, g, b, bottomAlpha);
            consumer.addVertex(pose, x0, yBottom, z0).setColor(r, g, b, bottomAlpha);
        }
    }

    private static void emitCubeWireframeWithShearX(PoseStack.Pose pose, VertexConsumer consumer,
                                                    float h, int r, int g, int b, int a, float lw) {
        emitLine(pose, consumer, -h, -h, -h,  h, -h, -h, r, g, b, a, lw);
        emitLine(pose, consumer,  h, -h, -h,  h, -h,  h, r, g, b, a, lw);
        emitLine(pose, consumer,  h, -h,  h, -h, -h,  h, r, g, b, a, lw);
        emitLine(pose, consumer, -h, -h,  h, -h, -h, -h, r, g, b, a, lw);
        emitLine(pose, consumer, -h,  h, -h,  h,  h, -h, r, g, b, a, lw);
        emitLine(pose, consumer,  h,  h, -h,  h,  h,  h, r, g, b, a, lw);
        emitLine(pose, consumer,  h,  h,  h, -h,  h,  h, r, g, b, a, lw);
        emitLine(pose, consumer, -h,  h,  h, -h,  h, -h, r, g, b, a, lw);
        emitLine(pose, consumer, -h, -h, -h, -h,  h, -h, r, g, b, a, lw);
        emitLine(pose, consumer,  h, -h, -h,  h,  h, -h, r, g, b, a, lw);
        emitLine(pose, consumer,  h, -h,  h,  h,  h,  h, r, g, b, a, lw);
        emitLine(pose, consumer, -h, -h,  h, -h,  h,  h, r, g, b, a, lw);
        int da = (int) (a * 0.58F);
        float dlw = lw * 0.65F;
        emitLine(pose, consumer, -h, -h,  h,  h,  h,  h, r, g, b, da, dlw);
        emitLine(pose, consumer,  h, -h,  h, -h,  h,  h, r, g, b, da, dlw);
        emitLine(pose, consumer, -h, -h, -h,  h,  h, -h, r, g, b, da, dlw);
        emitLine(pose, consumer,  h, -h, -h, -h,  h, -h, r, g, b, da, dlw);
        emitLine(pose, consumer,  h, -h, -h,  h,  h,  h, r, g, b, da, dlw);
        emitLine(pose, consumer,  h, -h,  h,  h,  h, -h, r, g, b, da, dlw);
        emitLine(pose, consumer, -h, -h, -h, -h,  h,  h, r, g, b, da, dlw);
        emitLine(pose, consumer, -h, -h,  h, -h,  h, -h, r, g, b, da, dlw);
    }

    private static void emitOctahedronWireframe(PoseStack.Pose pose, VertexConsumer consumer,
                                                float r, double spinY, int cr, int cg, int cb, int a, float lw) {
        float[] ex = new float[4];
        float[] ez = new float[4];
        for (int i = 0; i < 4; i++) {
            double ang = spinY + i * (Math.PI * 0.5);
            ex[i] = (float) (Math.cos(ang) * r);
            ez[i] = (float) (Math.sin(ang) * r);
        }
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) & 3;
            emitLine(pose, consumer, ex[i], 0.0F, ez[i], ex[next], 0.0F, ez[next], cr, cg, cb, a, lw);
            emitLine(pose, consumer, ex[i], 0.0F, ez[i], 0.0F, r, 0.0F, cr, cg, cb, a, lw);
            emitLine(pose, consumer, ex[i], 0.0F, ez[i], 0.0F, -r, 0.0F, cr, cg, cb, a, lw);
        }
    }

    private static void emitRegularPolygon(PoseStack.Pose pose, VertexConsumer consumer,
                                           float radius, float y, int sides, double spinY,
                                           int r, int g, int b, int a, float lw) {
        for (int i = 0; i < sides; i++) {
            double a0 = spinY + (Math.PI * 2.0 * i) / sides;
            double a1 = spinY + (Math.PI * 2.0 * (i + 1)) / sides;
            emitLine(pose, consumer,
                (float) (Math.cos(a0) * radius), y, (float) (Math.sin(a0) * radius),
                (float) (Math.cos(a1) * radius), y, (float) (Math.sin(a1) * radius),
                r, g, b, a, lw);
        }
    }

    private static void emitHorizontalCircle(PoseStack.Pose pose, VertexConsumer consumer,
                                             float radius, float y, int r, int g, int b, int a, float lw) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
            emitLine(pose, consumer,
                (float) (Math.cos(a0) * radius), y, (float) (Math.sin(a0) * radius),
                (float) (Math.cos(a1) * radius), y, (float) (Math.sin(a1) * radius),
                r, g, b, a, lw);
        }
    }

    private static void emitShearRing(PoseStack.Pose pose, VertexConsumer consumer,
                                      float radius, double tiltXRad, double spinYRad,
                                      int r, int g, int b, int a, float lineWidth) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
            float[] p0 = SpatialDistortionPolicy.computeTiltedRingPoint(a0, radius, tiltXRad, spinYRad);
            float[] p1 = SpatialDistortionPolicy.computeTiltedRingPoint(a1, radius, tiltXRad, spinYRad);
            emitLine(pose, consumer, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], r, g, b, a, lineWidth);
        }
    }

    private static void emitLatitudeHalo(PoseStack.Pose pose, VertexConsumer consumer,
                                         float radius, double latRad,
                                         int r, int g, int b, int a, float lineWidth) {
        float y = (float) (radius * Math.sin(latRad));
        float ringR = (float) (radius * Math.cos(latRad));
        emitHorizontalCircle(pose, consumer, ringR, y, r, g, b, a, lineWidth);
    }

    private static void emitLine(PoseStack.Pose pose, VertexConsumer consumer,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 int r, int g, int b, int a, float lineWidth) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float nx = len > 1e-5F ? dx / len : 0.0F;
        float ny = len > 1e-5F ? dy / len : 1.0F;
        float nz = len > 1e-5F ? dz / len : 0.0F;
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
    }
}
