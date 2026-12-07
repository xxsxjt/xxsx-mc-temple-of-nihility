package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.templenihility.client.ClientStasisZoneState;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Renders 3D world-space spatial distortion, optical-refraction geodesic glass domes,
 * and counter-rotating spatial-shear fracture rings around every active Void Stasis zone
 * and T5 Nihility Saint Phase 2 Spatial Collapse.
 *
 * <p>Strictly achromatic (silver-white, cold slate, vacuum obsidian) with depth-tested
 * translucent quads (depth-write disabled) so solid terrain occludes shells cleanly while
 * frozen arrows, sand, and entities inside remain razor-sharp.
 */
public final class SpatialDistortionRenderer {
    private static final int LON_SEGMENTS = 20;
    private static final int LAT_SEGMENTS = 12;
    private static final int RING_SEGMENTS = 48;

    private SpatialDistortionRenderer() {
    }

    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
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
            if (relX * relX + relY * relY + relZ * relZ > 72.0 * 72.0) {
                continue;
            }

            float radius = zone.radius() * SpatialDistortionPolicy.computeBreathingScale(timeSeconds, zone.kind());
            boolean collapse = zone.kind() == SpatialDistortionPolicy.KIND_COLLAPSE;
            boolean orderDomain = zone.kind() == SpatialDistortionPolicy.KIND_DOMAIN;
            boolean barrier = zone.kind() == SpatialDistortionPolicy.KIND_BARRIER;
            int[] shellRgb = SpatialDistortionPolicy.shellRgbForKind(zone.kind());
            int[] ringRgb = SpatialDistortionPolicy.ringRgbForKind(zone.kind());

            poseStack.pushPose();
            poseStack.translate(relX, relY, relZ);

            // 1. Fresnel-shaded translucent refractive glass sphere shell
            final float shellRadius = radius;
            final double localCamX = -relX;
            final double localCamY = -relY;
            final double localCamZ = -relZ;
            final float centerAlpha = collapse ? 0.13F : 0.052F;
            final float rimAlpha = collapse ? 0.50F : 0.34F;

            collector.order(2).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, consumer) ->
                emitRefractionDome(pose, consumer, shellRadius, localCamX, localCamY, localCamZ,
                    shellRgb[0], shellRgb[1], shellRgb[2], centerAlpha, rimAlpha));

            // 2. Crisp counter-rotating 3D spatial-shear fracture rings + horizon ticks
            final float lineWidth = collapse ? 2.8F : 2.1F;
            final double spin = timeSeconds * (collapse ? 0.42 : 0.22);
            collector.order(3).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
                // Equatorial refraction horizon ring
                emitShearRing(pose, consumer, shellRadius * 1.004F, 0.0, spin * 0.5,
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 225 : 195, lineWidth);
                // Primary oblique spatial-shear ring (+38 deg)
                emitShearRing(pose, consumer, shellRadius * 1.012F, Math.toRadians(38.0), spin,
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 210 : 170, lineWidth * 0.85F);
                // Counter-rotating secondary spatial-shear ring (-52 deg)
                emitShearRing(pose, consumer, shellRadius * 0.992F, Math.toRadians(-52.0), -spin * 1.15 + 1.1,
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 190 : 145, lineWidth * 0.78F);
                // Vertical meridian refraction seam
                emitShearRing(pose, consumer, shellRadius * 1.008F, Math.toRadians(84.0), spin * 0.35 + 0.6,
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 165 : 120, lineWidth * 0.72F);
                // Upper & lower refraction latitude halos (+32 deg / -32 deg)
                emitLatitudeHalo(pose, consumer, shellRadius, Math.toRadians(32.0),
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 150 : 115, lineWidth * 0.72F);
                emitLatitudeHalo(pose, consumer, shellRadius, Math.toRadians(-32.0),
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 150 : 115, lineWidth * 0.72F);
                // Counter-meridian architectural seam for Boss Order Domains & Spatial Collapse
                if (collapse || orderDomain) {
                    emitShearRing(pose, consumer, shellRadius * 1.015F, Math.toRadians(-82.0), -spin * 0.45 + 2.1,
                        ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 175 : 148, lineWidth * 0.78F);
                }
                if (orderDomain) {
                    // Twin parallel equatorial order ring framing T4 Grand Envoy & Gravity Sigil domains
                    emitLatitudeHalo(pose, consumer, shellRadius * 1.006F, Math.toRadians(6.5),
                        ringRgb[0], ringRgb[1], ringRgb[2], 185, lineWidth * 0.85F);
                }
                if (barrier) {
                    emitLatitudeHalo(pose, consumer, shellRadius * 0.992F, Math.toRadians(14.0),
                        ringRgb[0], ringRgb[1], ringRgb[2], 195, lineWidth * 0.82F);
                    emitLatitudeHalo(pose, consumer, shellRadius * 0.992F, Math.toRadians(-14.0),
                        ringRgb[0], ringRgb[1], ringRgb[2], 195, lineWidth * 0.82F);
                }
                // Equatorial spatial-fracture ticks (8 crisp radial needles along the boundary)
                emitHorizonTicks(pose, consumer, shellRadius, spin * 0.5,
                    ringRgb[0], ringRgb[1], ringRgb[2], collapse ? 230 : 195, lineWidth);
            });

            poseStack.popPose();
        }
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

                // Midpoint unit normal for Fresnel shading
                double midPhi = 0.5 * (phi0 + phi1);
                double midTh = 0.5 * (th0 + th1);
                double nx = Math.cos(midPhi) * Math.cos(midTh);
                double ny = Math.sin(midPhi);
                double nz = Math.cos(midPhi) * Math.sin(midTh);
                double absDot = Math.abs(nx * vx + ny * vy + nz * vz);

                // Faint equatorial refraction band emphasis
                double equatorBoost = 1.0 + 0.25 * Math.exp(-ny * ny * 10.0);
                float alphaF = Math.min(0.56F,
                    SpatialDistortionPolicy.computeFresnelAlpha(absDot, centerAlpha, rimAlpha) * (float) equatorBoost);
                int a = Math.max(4, Math.min(255, (int) (alphaF * 255.0F)));

                float x00 = (float) (radius * cosP0 * cosT0);
                float y00 = (float) (radius * sinP0);
                float z00 = (float) (radius * cosP0 * sinT0);

                float x10 = (float) (radius * cosP0 * cosT1);
                float y10 = (float) (radius * sinP0);
                float z10 = (float) (radius * cosP0 * sinT1);

                float x11 = (float) (radius * cosP1 * cosT1);
                float y11 = (float) (radius * sinP1);
                float z11 = (float) (radius * cosP1 * sinT1);

                float x01 = (float) (radius * cosP1 * cosT0);
                float y01 = (float) (radius * sinP1);
                float z01 = (float) (radius * cosP1 * sinT0);

                consumer.addVertex(pose, x00, y00, z00).setColor(r, g, b, a);
                consumer.addVertex(pose, x10, y10, z10).setColor(r, g, b, a);
                consumer.addVertex(pose, x11, y11, z11).setColor(r, g, b, a);
                consumer.addVertex(pose, x01, y01, z01).setColor(r, g, b, a);
            }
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
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
            emitLine(pose, consumer,
                (float) (Math.cos(a0) * ringR), y, (float) (Math.sin(a0) * ringR),
                (float) (Math.cos(a1) * ringR), y, (float) (Math.sin(a1) * ringR),
                r, g, b, a, lineWidth);
        }
    }

    private static void emitHorizonTicks(PoseStack.Pose pose, VertexConsumer consumer,
                                         float radius, double spinYRad,
                                         int r, int g, int b, int a, float lineWidth) {
        int ticks = 8;
        float tickLen = Math.min(0.65F, radius * 0.11F);
        for (int i = 0; i < ticks; i++) {
            double ang = spinYRad + (Math.PI * 2.0 * i) / ticks;
            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);
            float inner = radius - tickLen;
            float outer = radius + tickLen * 0.55F;
            emitLine(pose, consumer, cos * inner, 0.0F, sin * inner, cos * outer, 0.0F, sin * outer,
                r, g, b, a, lineWidth);
            emitLine(pose, consumer, cos * radius, -tickLen * 0.55F, sin * radius,
                cos * radius, tickLen * 0.55F, sin * radius, r, g, b, (int) (a * 0.78F), lineWidth * 0.85F);
        }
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
