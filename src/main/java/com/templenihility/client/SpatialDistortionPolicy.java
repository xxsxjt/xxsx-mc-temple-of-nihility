package com.templenihility.client;

import java.util.List;

/**
 * Pure deterministic geometry and optical-refraction math for 3D Void Stasis
 * and T5 Saint Phase 2 Spatial Collapse rendering.
 *
 * <p>Strictly achromatic (silver-white, cold slate, obsidian void) — communicates
 * spatial shear and lensing distortion rather than colored magic glow.
 */
public final class SpatialDistortionPolicy {
    public static final byte KIND_ANCHOR = 0;
    public static final byte KIND_LENS = 1;
    public static final byte KIND_RITUAL = 2;
    public static final byte KIND_DOMAIN = 4;
    public static final byte KIND_COLLAPSE = 3;
    public static final byte KIND_BARRIER = 5;

    public static final double SYNC_RANGE_BLOCKS = 64.0;
    public static final int MAX_SYNCED_ZONES = 16;
    public static final double PROXIMITY_FALLOFF_MARGIN = 2.5;

    public record ZoneView(double x, double y, double z, float radius, byte kind) {
    }

    private SpatialDistortionPolicy() {
    }

    /**
     * Computes Fresnel-style optical rim opacity for a geodesic refraction shell quad.
     * Looking straight through the sphere (|dot| -> 1) yields whisper-thin glass;
     * grazing the silhouette rim (|dot| -> 0) sharpens into a refractive silver-slate lens.
     */
    public static float computeFresnelAlpha(double absNormalDotView, float centerAlpha, float rimAlpha) {
        double clamped = Math.max(0.0, Math.min(1.0, absNormalDotView));
        double fresnel = Math.pow(1.0 - clamped, 2.2);
        return (float) (centerAlpha + (rimAlpha - centerAlpha) * fresnel);
    }

    /**
     * Computes a gentle breathing radius multiplier so spatial shells feel alive yet restrained.
     */
    public static float computeBreathingScale(double timeSeconds, byte kind) {
        double freq = kind == KIND_COLLAPSE ? 2.6 : 1.35;
        double amp = kind == KIND_COLLAPSE ? 0.018 : 0.010;
        return (float) (1.0 + Math.sin(timeSeconds * freq) * amp);
    }

    /**
     * Computes a 3D point on a tilted rotating great-circle spatial-shear ring.
     *
     * @param angleRad   position along the circle [0, 2pi)
     * @param radius     sphere radius
     * @param tiltXRad   inclination around X axis
     * @param spinYRad   precession angle around Y axis
     * @return float[3] {x, y, z} relative to zone center
     */
    public static float[] computeTiltedRingPoint(double angleRad, double radius, double tiltXRad, double spinYRad) {
        double cx = Math.cos(angleRad) * radius;
        double cz = Math.sin(angleRad) * radius;

        // Tilt around X axis
        double cosT = Math.cos(tiltXRad);
        double sinT = Math.sin(tiltXRad);
        double ty = -cz * sinT;
        double tz = cz * cosT;

        // Precess around Y axis
        double cosS = Math.cos(spinYRad);
        double sinS = Math.sin(spinYRad);
        double rx = cx * cosS + tz * sinS;
        double rz = -cx * sinS + tz * cosS;

        return new float[] { (float) rx, (float) ty, (float) rz };
    }

    /**
     * Computes screen-edge spatial-shear HUD intensity in [0.0, 1.0] based on the
     * player's eye position relative to all active synced zones.
     * Inside any zone -> 1.0 (or 0.85..1.0 near boundary); smoothly falls off over
     * PROXIMITY_FALLOFF_MARGIN blocks outside the shell.
     */
    public static float computeProximityIntensity(double eyeX, double eyeY, double eyeZ, List<ZoneView> zones) {
        if (zones == null || zones.isEmpty()) {
            return 0.0F;
        }
        float strongest = 0.0F;
        for (ZoneView zone : zones) {
            if (zone.radius() <= 0.0F) {
                continue;
            }
            double dx = eyeX - zone.x();
            double dy = eyeY - zone.y();
            double dz = eyeZ - zone.z();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float intensity;
            if (dist <= zone.radius()) {
                double edgeProximity = dist / Math.max(0.001, zone.radius());
                // Subtle peak right as you cross the boundary membrane, steady inside
                intensity = (float) Math.min(1.0, 0.72 + 0.28 * edgeProximity);
            } else if (dist < zone.radius() + PROXIMITY_FALLOFF_MARGIN) {
                double t = 1.0 - (dist - zone.radius()) / PROXIMITY_FALLOFF_MARGIN;
                intensity = (float) (t * t * 0.55);
            } else {
                intensity = 0.0F;
            }
            if (zone.kind() == KIND_COLLAPSE) {
                intensity = Math.min(1.0F, intensity * 1.18F);
            }
            if (intensity > strongest) {
                strongest = intensity;
            }
        }
        return Math.max(0.0F, Math.min(1.0F, strongest));
    }

    /**
     * Checks whether the player eye is currently inside at least one T5 Saint Collapse zone.
     */
    public static boolean isNearCollapseZone(double eyeX, double eyeY, double eyeZ, List<ZoneView> zones) {
        if (zones == null || zones.isEmpty()) {
            return false;
        }
        for (ZoneView zone : zones) {
            if (zone.kind() != KIND_COLLAPSE) {
                continue;
            }
            double dx = eyeX - zone.x();
            double dy = eyeY - zone.y();
            double dz = eyeZ - zone.z();
            double limit = zone.radius() + PROXIMITY_FALLOFF_MARGIN;
            if (dx * dx + dy * dy + dz * dz <= limit * limit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns strictly achromatic RGB triple {r, g, b} (0..255) for the shell tint by zone kind.
     */
    public static int[] shellRgbForKind(byte kind) {
        return switch (kind) {
            case KIND_COLLAPSE -> new int[] { 20, 24, 30 };   // Deep vacuum obsidian-glass
            case KIND_RITUAL -> new int[] { 196, 204, 214 };  // Pale alabaster-silver
            case KIND_LENS -> new int[] { 184, 194, 206 };    // Frosted optical slate
            case KIND_DOMAIN -> new int[] { 160, 174, 190 };  // Grand Envoy spatial refraction domain
            case KIND_BARRIER -> new int[] { 216, 224, 234 }; // Crisp alabaster refractive barrier
            default -> new int[] { 172, 184, 196 };           // Stasis Anchor refractive quartz
        };
    }

    /**
     * Returns strictly achromatic RGB triple {r, g, b} (0..255) for the sharp shear rings.
     */
    public static int[] ringRgbForKind(byte kind) {
        return switch (kind) {
            case KIND_COLLAPSE -> new int[] { 236, 242, 248 }; // Stark white-silver fracture against dark dome
            case KIND_RITUAL -> new int[] { 228, 234, 242 };
            case KIND_DOMAIN -> new int[] { 226, 234, 244 };
            case KIND_BARRIER -> new int[] { 244, 248, 252 };
            default -> new int[] { 214, 224, 236 };
        };
    }

    /**
     * Computes acoustic vacuum volume multiplier in [0.18, 1.0] when standing inside or near
     * a Void Stasis dome or T5 Saint Phase 2 Spatial Collapse ("不是更吵，而是骤然变静").
     */
    public static float computeAcousticDampening(float proximityIntensity, boolean collapse) {
        float clamped = Math.max(0.0F, Math.min(1.0F, proximityIntensity));
        if (clamped <= 0.10F) {
            return 1.0F;
        }
        float floor = collapse ? 0.18F : 0.42F;
        float t = (clamped - 0.10F) / 0.90F;
        return 1.0F - t * (1.0F - floor);
    }

    /**
     * Computes subtle vacuum pitch drop in [0.86, 1.0] inside stasis/collapse domains.
     */
    public static float computeAcousticPitchScale(float proximityIntensity, boolean collapse) {
        float clamped = Math.max(0.0F, Math.min(1.0F, proximityIntensity));
        if (clamped <= 0.15F) {
            return 1.0F;
        }
        float floor = collapse ? 0.86F : 0.93F;
        return 1.0F - clamped * (1.0F - floor);
    }

    /**
     * Never dampen UI or MASTER channels so menus and key cues remain crisp.
     */
    /**
     * Returns the dominant overlapping zone kind at the player's eye position, or -1 if outside all zones.
     */
    public static byte dominantZoneKind(double eyeX, double eyeY, double eyeZ, List<ZoneView> zones) {
        if (zones == null || zones.isEmpty()) {
            return -1;
        }
        float strongest = 0.0F;
        byte dominant = -1;
        for (ZoneView zone : zones) {
            if (zone.radius() <= 0.0F) {
                continue;
            }
            double dx = eyeX - zone.x();
            double dy = eyeY - zone.y();
            double dz = eyeZ - zone.z();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float intensity;
            if (dist <= zone.radius()) {
                double edgeProximity = dist / Math.max(0.001, zone.radius());
                intensity = (float) Math.min(1.0, 0.72 + 0.28 * edgeProximity);
            } else if (dist < zone.radius() + PROXIMITY_FALLOFF_MARGIN) {
                double t = 1.0 - (dist - zone.radius()) / PROXIMITY_FALLOFF_MARGIN;
                intensity = (float) (t * t * 0.55);
            } else {
                intensity = 0.0F;
            }
            if (zone.kind() == KIND_COLLAPSE) {
                intensity = Math.min(1.0F, intensity * 1.18F);
            }
            if (intensity > strongest) {
                strongest = intensity;
                dominant = zone.kind();
            }
        }
        return strongest > 0.02F ? dominant : -1;
    }

    /**
     * Localized achromatic micro-tag key displayed at the viewport corner when standing inside a dome.
     */
    public static String domainTagKey(byte kind) {
        return switch (kind) {
            case KIND_COLLAPSE -> "hud.templenihility.domain.collapse";
            case KIND_DOMAIN -> "hud.templenihility.domain.grand_envoy";
            case KIND_BARRIER -> "hud.templenihility.domain.barrier";
            case KIND_RITUAL -> "hud.templenihility.domain.ritual";
            default -> "hud.templenihility.domain.stasis";
        };
    }

    public static boolean shouldDampenSoundSource(String sourceName) {
        if (sourceName == null) {
            return false;
        }
        return !("UI".equals(sourceName) || "MASTER".equals(sourceName) || "VOICE".equals(sourceName));
    }
}
