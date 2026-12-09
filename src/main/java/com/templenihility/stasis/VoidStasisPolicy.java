package com.templenihility.stasis;

/**
 * Pure deterministic policy for Void Stasis (timeless pure space).
 *
 * <p>Void possesses space without time: projectiles, falling blocks, item decay,
 * combustion timers, and mob momentum halt cleanly inside a stasis boundary and
 * resume their exact prior velocity the moment stasis ends.
 */
public final class VoidStasisPolicy {
    public static final double ANCHOR_RADIUS = 6.0;
    public static final double LENS_RADIUS = 4.5;
    public static final int LENS_DURATION_TICKS = 100; // 5s
    public static final double LENS_OVERDRAFT_RADIUS = 6.0;
    public static final int LENS_OVERDRAFT_DURATION_TICKS = 130; // 6.5s
    public static final int ANCHOR_DISCOVERY_XZ = 14;
    public static final int ANCHOR_DISCOVERY_MIN_Y = -5;
    public static final int ANCHOR_DISCOVERY_MAX_Y = 10;
    public static final int LENS_COOLDOWN_TICKS = 160; // 8s
    public static final int LENS_ENERGY_COST = 16;
    public static final double LENS_MAX_CAST_RANGE = 14.0;
    public static final double LENS_SKY_FALLBACK_RANGE = 6.5;

    public static final double SAINT_COLLAPSE_RADIUS = 9.0;
    public static final int SAINT_COLLAPSE_DURATION_TICKS = 60; // 3s
    public static final double ENVOY_STASIS_RADIUS = 3.5;
    public static final int ENVOY_STASIS_DURATION_TICKS = 45;
    public static final double GRAND_ENVOY_DOMAIN_RADIUS = 7.5;
    public static final int GRAND_ENVOY_DOMAIN_DURATION_TICKS = 160; // 8s tactical window
    public static final double DOMAIN_MOB_DRAG_FACTOR = 0.84;
    public static final double COLLAPSE_MOB_DRAG_FACTOR = 0.72;

    public static final double MAX_RESTORED_SPEED = 4.0;
    public static final int MAX_ZONES_PER_LEVEL = 48;
    public static final int STASIS_IMPRINT_ENERGY_COST = 40;
    public static final double STASIS_IMPRINT_SEARCH_RADIUS = 10.0;

    public enum StasisImprintResult {
        SUCCESS,
        NOT_IN_STASIS,
        NO_FROZEN_ENTITY,
        INSUFFICIENT_ENERGY
    }

    public static StasisImprintResult evaluateStasisImprint(boolean insideActiveStasisField,
                                                            int frozenEntitiesInField,
                                                            boolean canPayEnergy) {
        if (!insideActiveStasisField) {
            return StasisImprintResult.NOT_IN_STASIS;
        }
        if (frozenEntitiesInField <= 0) {
            return StasisImprintResult.NO_FROZEN_ENTITY;
        }
        if (!canPayEnergy) {
            return StasisImprintResult.INSUFFICIENT_ENERGY;
        }
        return StasisImprintResult.SUCCESS;
    }

    /**
     * Smoothly interpolates a dynamic 3D spatial shell radius from startRadius to endRadius
     * over [createdAt, expiresAt]. Static zones (start == end) return startRadius directly.
     */
    public static double interpolateRadius(double startRadius, double endRadius,
                                           long createdAt, long expiresAt, long now) {
        if (Double.compare(startRadius, endRadius) == 0 || expiresAt <= createdAt) {
            return Math.max(0.25, endRadius);
        }
        double t = (double) (now - createdAt) / (double) (expiresAt - createdAt);
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return Math.max(0.25, startRadius + (endRadius - startRadius) * clamped);
    }

    private VoidStasisPolicy() {
    }

    public static boolean isInsideSphere(double cx, double cy, double cz,
                                         double x, double y, double z, double radius) {
        if (radius <= 0.0) {
            return false;
        }
        double dx = x - cx;
        double dy = y - cy;
        double dz = z - cz;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    public static boolean shouldFreezeEntityType(boolean isPlayer, boolean isSpectator,
                                                 boolean isProjectile, boolean isFallingBlock,
                                                 boolean isItemEntity, boolean isMob,
                                                 boolean isNihilityBoss) {
        if (isPlayer || isSpectator || isNihilityBoss) {
            return false;
        }
        return isProjectile || isFallingBlock || isItemEntity || isMob;
    }


    /**
     * In a T4 Grand Envoy combat domain (KIND_DOMAIN = 4), projectiles, falling blocks,
     * and dropped items still hard-freeze mid-air, whereas living mobs receive tactical
     * spatial viscosity drag instead of zero-counterplay complete paralysis.
     */
    /**
     * T3 Envoys, T4 Grand Envoys, and T5 Saints natively inhabit spatial refraction domains
     * and must never freeze themselves inside their own stasis pockets or combat domains.
     */
    /**
     * Casting Stasis Lens while in Negative Existence resonates into an expanded 6.0m / 6.5s stasis sphere.
     */
    public static double lensRadiusForPower(int postCastPower) {
        return postCastPower < 0 ? LENS_OVERDRAFT_RADIUS : LENS_RADIUS;
    }

    public static int lensDurationForPower(int postCastPower) {
        return postCastPower < 0 ? LENS_OVERDRAFT_DURATION_TICKS : LENS_DURATION_TICKS;
    }

    public static boolean isStasisImmuneNihilityEntity(boolean isBoss, boolean isEnvoy) {
        return isBoss || isEnvoy;
    }

    public static boolean shouldHardFreezeMobInZone(byte zoneKind, boolean isNihilityBoss) {
        if (isNihilityBoss) {
            return false;
        }
        return zoneKind != 4 && zoneKind != 3;
    }

    /**
     * Returns true when a mob inside a KIND_DOMAIN combat zone should receive fair
     * spatial viscosity drag (slowed but still able to lunge and fight back).
     */
    public static boolean shouldApplyDomainViscosity(byte zoneKind, boolean isMob, boolean isNihilityBoss) {
        return (zoneKind == 4 || zoneKind == 3) && isMob && !isNihilityBoss;
    }


    public static double viscosityDragForZone(byte zoneKind) {
        return zoneKind == 3 ? COLLAPSE_MOB_DRAG_FACTOR : DOMAIN_MOB_DRAG_FACTOR;
    }

    /**
     * Survival and Adventure players are genuinely affected by Void Stasis fields unless they
     * are in Creative/Spectator mode or actively phased outside spatial collision (Full Void Phase).
     */
    public static boolean shouldAffectPlayerInStasis(boolean isCreative, boolean isSpectator,
                                                     boolean hasFullVoidPhase) {
        return !isCreative && !isSpectator && !hasFullVoidPhase;
    }

    /**
     * Resolves the highest-severity stasis zone kind when overlapping fields affect a player.
     * Priority: Full Stasis (Anchor/Lens/Ritual) > Saint Collapse > Grand Envoy Domain.
     */
    public static int playerZoneSeverity(byte zoneKind) {
        if (zoneKind == 1 || zoneKind == 2 || zoneKind == 5) {
            return 3;
        }
        if (zoneKind == 3) {
            return 2;
        }
        return 1;
    }

    public static double playerMoveSpeedModifier(byte zoneKind, boolean hasTier3FourPiece) {
        double base = switch (playerZoneSeverity(zoneKind)) {
            case 3 -> -0.55;
            case 2 -> -0.48;
            default -> -0.35;
        };
        return hasTier3FourPiece ? base * 0.5 : base;
    }

    public static double playerJumpStrengthModifier(byte zoneKind, boolean hasTier3FourPiece) {
        double base = switch (playerZoneSeverity(zoneKind)) {
            case 3 -> -0.40;
            case 2 -> -0.35;
            default -> -0.22;
        };
        return hasTier3FourPiece ? base * 0.5 : base;
    }

    public static double playerActionSpeedModifier(byte zoneKind, boolean hasTier3FourPiece) {
        double base = switch (playerZoneSeverity(zoneKind)) {
            case 3 -> -0.40;
            case 2 -> -0.32;
            default -> -0.22;
        };
        return hasTier3FourPiece ? base * 0.5 : base;
    }

    public static double playerGravityModifier(byte zoneKind, boolean hasTier3FourPiece) {
        double base = switch (playerZoneSeverity(zoneKind)) {
            case 3 -> -0.45;
            case 2 -> -0.28;
            default -> -0.18;
        };
        return hasTier3FourPiece ? base * 0.5 : base;
    }

    public static int playerSlownessAmplifier(byte zoneKind, boolean hasTier3FourPiece) {
        if (hasTier3FourPiece) {
            return 0;
        }
        return playerZoneSeverity(zoneKind) >= 3 ? 2 : 1;
    }

    public static boolean shouldDampPlayerEntryBurst(double speedSqr) {
        return Double.isFinite(speedSqr) && speedSqr > 0.16;
    }

    public static float sanitizeFrozenRotation(float angle) {
        return Float.isFinite(angle) ? angle : 0.0F;
    }

    /**
     * Clamps a saved velocity vector so restoring momentum after stasis can never
     * launch an entity at invalid or NaN speeds.
     */
    public static double[] clampStoredVelocity(double vx, double vy, double vz) {
        if (!Double.isFinite(vx) || !Double.isFinite(vy) || !Double.isFinite(vz)) {
            return new double[]{0.0, 0.0, 0.0};
        }
        double lenSq = vx * vx + vy * vy + vz * vz;
        double maxSq = MAX_RESTORED_SPEED * MAX_RESTORED_SPEED;
        if (lenSq <= maxSq) {
            return new double[]{vx, vy, vz};
        }
        double scale = MAX_RESTORED_SPEED / Math.sqrt(lenSq);
        return new double[]{vx * scale, vy * scale, vz * scale};
    }

    /**
     * Returns a unit-circle coordinate offset (dx, dy, dz) on a sparse spatial-refraction
     * ring around a stasis zone boundary.
     */
    public static double[] computeBoundaryRingOffset(int index, int total, double radius, double phaseRadians) {
        if (total <= 0 || radius <= 0.0) {
            return new double[]{0.0, 0.0, 0.0};
        }
        double angle = phaseRadians + (Math.PI * 2.0 * index) / total;
        double dx = Math.cos(angle) * radius;
        double dz = Math.sin(angle) * radius;
        double dy = Math.sin(angle * 2.0 + phaseRadians) * Math.min(0.65, radius * 0.12);
        return new double[]{dx, dy, dz};
    }
}
