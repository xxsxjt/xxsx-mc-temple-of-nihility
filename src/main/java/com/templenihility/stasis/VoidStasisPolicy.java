package com.templenihility.stasis;

/**
 * Pure deterministic policy for Temple of Nihility's multi-type, multi-tier spatial domains:
 *  - DomainType.TIME_STASIS (Lens / Anchor / Missing Cutout): true internal clock freeze
 *    (immune to sunlight/fire/poison/drown ticks, frozen potion timers, frozen TNT/Creeper fuses,
 *    and banked combat damage unleashed all at once upon thaw) + item stasis transmutation.
 *  - DomainType.EXISTENCE_ERASURE (Saint Spatial Collapse / Altar Stripping): strips beneficial
 *    buffs, suppresses vitality, and compresses lower-tier entities.
 *  - DomainType.ORDER_VISCOSITY (Grand Envoy Domain / Barrier): locks projectiles & falling blocks
 *    while imposing tier-scaled physical viscosity on living entities and players.
 *
 * All living entities — including vanilla mobs, T1..T5 Nihility creatures, and Survival players —
 * participate in the unified 0..5 Authority Tier matrix instead of flat blanket immunities.
 */
public final class VoidStasisPolicy {
    public static final double ANCHOR_RADIUS = 6.0;
    public static final double LENS_RADIUS = 4.5;
    public static final double LENS_OVERDRAFT_RADIUS = 6.0;
    public static final int LENS_DURATION_TICKS = 100;
    public static final int LENS_OVERDRAFT_DURATION_TICKS = 130;
    public static final int LENS_COOLDOWN_TICKS = 160;
    public static final int LENS_ENERGY_COST = 16;
    public static final double LENS_MAX_CAST_RANGE = 18.0;
    public static final double LENS_SKY_FALLBACK_RANGE = 10.0;
    public static final double SAINT_COLLAPSE_RADIUS = 9.0;
    public static final int SAINT_COLLAPSE_DURATION_TICKS = 60;
    public static final double ENVOY_STASIS_RADIUS = 3.5;
    public static final int ENVOY_STASIS_DURATION_TICKS = 45;
    public static final double GRAND_ENVOY_DOMAIN_RADIUS = 7.5;
    public static final int GRAND_ENVOY_DOMAIN_DURATION_TICKS = 160;
    public static final int ANCHOR_DISCOVERY_XZ = 14;
    public static final int ANCHOR_DISCOVERY_MIN_Y = -5;
    public static final int ANCHOR_DISCOVERY_MAX_Y = 10;
    public static final double MAX_RESTORED_SPEED = 4.5;
    public static final double DOMAIN_MOB_DRAG_FACTOR = 0.72;
    public static final double COLLAPSE_MOB_DRAG_FACTOR = 0.56;
    public static final double SAME_TIER_VISCOSITY_DRAG = 0.82;
    public static final int MAX_ZONES_PER_LEVEL = 48;
    public static final int STASIS_IMPRINT_ENERGY_COST = 40;
    public static final double STASIS_IMPRINT_SEARCH_RADIUS = 10.0;
    public static final float MAX_BANKED_DAMAGE = 240.0F;
    public static final float MAX_BANKED_STASIS_DAMAGE = MAX_BANKED_DAMAGE;
    public static final float EXISTENCE_ERASURE_COMBAT_BONUS = 1.15F;
    public static final double DEFLECT_MIN_SPEED = 1.85;
    public static final double DEFLECT_SPEED_MULTIPLIER = 1.45;
    public static final double DEFLECT_REACH_BLOCKS = 4.2;

    public enum DomainType {
        TIME_STASIS,
        EXISTENCE_ERASURE,
        ORDER_VISCOSITY
    }

    public enum AuthorityOutcome {
        HARD_FREEZE,
        VISCOSITY,
        IMMUNE
    }

    public enum StasisImprintResult {
        SUCCESS,
        NOT_IN_STASIS,
        NO_FROZEN_ENTITY,
        INSUFFICIENT_ENERGY
    }

    private VoidStasisPolicy() {
    }

    public static DomainType domainTypeForKind(byte kind) {
        return switch (kind) {
            case 3, 5 -> DomainType.EXISTENCE_ERASURE; // KIND_COLLAPSE, KIND_RITUAL
            case 4, 6 -> DomainType.ORDER_VISCOSITY;   // KIND_DOMAIN, KIND_BARRIER
            default -> DomainType.TIME_STASIS;         // KIND_ANCHOR (1), KIND_LENS (2), KIND_MISSING_CUBE (7)
        };
    }

    public static int defaultDomainTierForKind(byte kind, boolean overdraft) {
        return switch (kind) {
            case 2 -> overdraft ? 3 : 2; // Stasis Lens: T2 normal, T3 Negative-Existence Overdraft
            case 1, 7 -> 3;              // Stasis Anchor / Missing Cutout: T3
            case 4, 5, 6 -> 4;           // Grand Envoy Domain / Altar Stripping / Barrier: T4
            case 3 -> 5;                 // Saint Spatial Collapse / Collapse Sigil: T5
            default -> 2;
        };
    }

    /**
     * Computes a Survival/Adventure player's spatial authority tier (0..5) from real gear & state.
     *  - 0: unarmored / non-Nihility gear
     *  - 1: T1 Stillstone 4pc (or carrying a core Nihility stasis/phase charm)
     *  - 2: T2 Shade 4pc
     *  - 3: T3 Nihility 4pc
     *  - 4: T3 Nihility 4pc + endgame relic (Abyss Mantle / Collapse Sigil) OR Weak Void Phase
     *  - 5: Full Void Phase (INTO_NIHILITY / MELT_INTO_NIHILITY) or Creative/Spectator
     */
    public static int playerAuthorityTier(int fourPieceTier, boolean hasEndgameRelic,
                                          boolean hasWeakPhase, boolean hasFullPhase,
                                          boolean creativeOrSpectator) {
        if (creativeOrSpectator || hasFullPhase) {
            return 5;
        }
        int tier = Math.max(0, Math.min(3, fourPieceTier));
        if (tier >= 3 && hasEndgameRelic) {
            tier = 4;
        } else if (tier == 0 && hasEndgameRelic) {
            tier = 1;
        }
        if (hasWeakPhase) {
            tier = Math.max(tier, 4);
        }
        return tier;
    }

    /**
     * Evaluates how a domain of (type, domainTier) acts on a non-player living entity of entityTier (0..5).
     *  - domainTier < entityTier -> IMMUNE (higher authority walks freely)
     *  - domainTier == entityTier -> VISCOSITY (same-tier spatial resistance — no blanket immunity!)
     *  - domainTier > entityTier -> HARD_FREEZE in TIME_STASIS, strong VISCOSITY/ERASURE in other domains
     */
    public static AuthorityOutcome evaluateLivingOutcome(DomainType type, int domainTier, int entityTier) {
        if (domainTier < entityTier) {
            return AuthorityOutcome.IMMUNE;
        }
        if (domainTier == entityTier) {
            return AuthorityOutcome.VISCOSITY;
        }
        return type == DomainType.TIME_STASIS ? AuthorityOutcome.HARD_FREEZE : AuthorityOutcome.VISCOSITY;
    }

    /**
     * True when a TIME_STASIS frozen entity should ignore time-dependent environmental damage
     * (sunlight burn, fire tick, lava tick, poison, wither, drowning, suffocation, starvation).
     */
    public static boolean shouldBlockEnvironmentalTimeDamage(boolean frozenInTimeStasis, boolean isTimeBasedEnvironmental) {
        return frozenInTimeStasis && isTimeBasedEnvironmental;
    }

    /**
     * True when direct/projectile combat damage against a TIME_STASIS frozen entity should be banked
     * in the frozen timeline and unleashed all at once upon thaw.
     */
    public static boolean shouldBankCombatDamage(boolean frozenInTimeStasis, boolean isCombatAttack,
                                                 boolean currentlyReleasingBanked) {
        return frozenInTimeStasis && isCombatAttack && !currentlyReleasingBanked;
    }

    public static float accumulateBankedDamage(float currentBanked, float incoming) {
        if (!Float.isFinite(incoming) || incoming <= 0.0F) {
            return Math.max(0.0F, currentBanked);
        }
        return Math.min(MAX_BANKED_DAMAGE, Math.max(0.0F, currentBanked) + incoming);
    }

    /**
     * Tier-gap movement speed modifier for a player standing inside a domain.
     * Caster affinity grants +1 effective tier inside their own lens/anchor, so low-tier players
     * still feel resistance in wild/boss domains and high-tier gear grants earned mastery.
     */
    public static double playerTieredMoveModifier(int domainTier, int effectivePlayerTier) {
        int gap = domainTier - effectivePlayerTier;
        if (gap < 0) return 0.0;
        if (gap == 0) return -0.20;
        if (gap == 1) return -0.45;
        return -0.72;
    }

    public static double playerTieredJumpModifier(int domainTier, int effectivePlayerTier) {
        int gap = domainTier - effectivePlayerTier;
        if (gap < 0) return 0.0;
        if (gap == 0) return -0.14;
        if (gap == 1) return -0.34;
        return -0.58;
    }

    public static double playerTieredActionModifier(int domainTier, int effectivePlayerTier) {
        int gap = domainTier - effectivePlayerTier;
        if (gap < 0) return 0.0;
        if (gap == 0) return -0.15;
        if (gap == 1) return -0.32;
        return -0.55;
    }

    public static double playerTieredGravityModifier(int domainTier, int effectivePlayerTier) {
        int gap = domainTier - effectivePlayerTier;
        if (gap < 0) return 0.0;
        if (gap == 0) return -0.12;
        if (gap == 1) return -0.28;
        return -0.48;
    }

    public static int playerTieredSlownessAmplifier(int domainTier, int effectivePlayerTier) {
        int gap = domainTier - effectivePlayerTier;
        if (gap < 0) return -1;
        if (gap == 0) return 0;
        if (gap == 1) return 1;
        return 3;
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

    public static double interpolateRadius(double startRadius, double endRadius,
                                           long createdAt, long expiresAt, long now) {
        if (Double.compare(startRadius, endRadius) == 0 || expiresAt <= createdAt) {
            return Math.max(0.25, endRadius);
        }
        double t = (double) (now - createdAt) / (double) (expiresAt - createdAt);
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return Math.max(0.25, startRadius + (endRadius - startRadius) * clamped);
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

    public static boolean shouldApplyDomainViscosity(byte zoneKind, boolean isMob, boolean isNihilityBoss) {
        return (zoneKind == 4 || zoneKind == 3) && isMob && !isNihilityBoss;
    }

    public static double viscosityDragForZone(byte zoneKind) {
        return zoneKind == 3 ? COLLAPSE_MOB_DRAG_FACTOR : DOMAIN_MOB_DRAG_FACTOR;
    }

    public static boolean shouldAffectPlayerInStasis(boolean isCreative, boolean isSpectator,
                                                     boolean hasFullVoidPhase) {
        return !isCreative && !isSpectator && !hasFullVoidPhase;
    }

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

    public static double[] computeDeflectedVelocity(double oldVx, double oldVy, double oldVz,
                                                    double lookX, double lookY, double lookZ) {
        double lookLenSq = lookX * lookX + lookY * lookY + lookZ * lookZ;
        if (!Double.isFinite(lookLenSq) || lookLenSq < 1e-6) {
            return new double[]{0.0, 0.0, DEFLECT_MIN_SPEED};
        }
        double invLook = 1.0 / Math.sqrt(lookLenSq);
        double oldSpeed = (Double.isFinite(oldVx) && Double.isFinite(oldVy) && Double.isFinite(oldVz))
            ? Math.sqrt(oldVx * oldVx + oldVy * oldVy + oldVz * oldVz)
            : 0.0;
        double speed = Math.max(DEFLECT_MIN_SPEED, Math.min(MAX_RESTORED_SPEED, oldSpeed * DEFLECT_SPEED_MULTIPLIER));
        return new double[]{lookX * invLook * speed, lookY * invLook * speed, lookZ * invLook * speed};
    }

    public static String domainLawSubtitleKey(DomainType type) {
        if (type == null) {
            return "hud.templenihility.law.time_stasis";
        }
        return switch (type) {
            case TIME_STASIS -> "hud.templenihility.law.time_stasis";
            case EXISTENCE_ERASURE -> "hud.templenihility.law.existence_erasure";
            case ORDER_VISCOSITY -> "hud.templenihility.law.order_viscosity";
        };
    }
}
