package com.templenihility.effect;

/**
 * Pure gameplay calculation policy for Four-Aspect weapons, Nihility Armor set tiers,
 * and Curios accessory build synergies. Kept free of Minecraft runtime dependencies so
 * every build formula is verified by unit tests.
 */
public final class RelicBuildPolicy {

    public enum DeathSaveChoice {
        NONE,
        CHAOS_CROWN,
        SOUL_ANCHOR
    }

    public static final int CHAOS_CROWN_ENERGY_COST = 60;
    public static final int CHAOS_GAUNTLET_MAX_STACKS = 5;
    public static final long CHAOS_GAUNTLET_WINDOW_TICKS = 100L;
    public static final float SIPHON_SHIELD_CAP = 0.25F;
    public static final float MAX_CURIO_OFFENSIVE_BONUS = 0.65F;
    public static final long ECLIPSE_IDLE_PHASE_TICKS = 100L;
    public static final long ECLIPSE_AMBUSH_WINDOW_TICKS = 60L;

    public static boolean shouldEnterEclipsePhase(long gameTime, long lastCombatTick) {
        return lastCombatTick > 0L && (gameTime - lastCombatTick) >= ECLIPSE_IDLE_PHASE_TICKS;
    }

    /**
     * Resolves lethal-save priority so the shorter-cooldown Chaos Crown (120s + 60 VoidPower)
     * always triggers before the 10-minute Soul Anchor, preventing double consumption.
     */
    public static DeathSaveChoice resolveDeathSave(boolean hasCrown, boolean crownReady, int voidPower,
                                                   boolean hasSoulAnchor, boolean soulAnchorReady) {
        if (hasCrown && crownReady && voidPower >= CHAOS_CROWN_ENERGY_COST) {
            return DeathSaveChoice.CHAOS_CROWN;
        }
        if (hasSoulAnchor && soulAnchorReady) {
            return DeathSaveChoice.SOUL_ANCHOR;
        }
        return DeathSaveChoice.NONE;
    }

    /**
     * Combines additive Curios offensive damage bonuses with a strict +65% (1.65x) cap
     * so stacked accessories never explode multiplicatively.
     */
    public static float combineAdditiveCurioBonus(float additiveBonusPct) {
        if (!Float.isFinite(additiveBonusPct) || additiveBonusPct <= 0.0F) {
            return 1.0F;
        }
        return 1.0F + Math.min(MAX_CURIO_OFFENSIVE_BONUS, additiveBonusPct);
    }

    /**
     * Chaos Blood Ring: +5% damage per 10% missing HP, capped at +35% (1.35x).
     */
    public static float chaosBloodDamageMultiplier(float currentHealth, float maxHealth) {
        if (maxHealth <= 0.0F) {
            return 1.0F;
        }
        float clampedFraction = Math.max(0.0F, Math.min(1.0F, currentHealth / maxHealth));
        float missingFraction = 1.0F - clampedFraction;
        int steps = Math.min(7, (int) Math.floor(missingFraction * 10.0F));
        return 1.0F + steps * 0.05F;
    }

    /**
     * Chaos Gauntlet: builds 1..5 consecutive combo stacks within 5s (100 ticks).
     */
    public static int nextChaosGauntletStacks(int previousStacks, long ticksSinceLastHit) {
        if (ticksSinceLastHit > CHAOS_GAUNTLET_WINDOW_TICKS || ticksSinceLastHit < 0L) {
            return 1;
        }
        int clamped = Math.max(0, previousStacks);
        return clamped >= CHAOS_GAUNTLET_MAX_STACKS ? 1 : clamped + 1;
    }

    /**
     * Siphon Ring: 10% lifesteal, capped at 12% player max HP per hit;
     * overheal converts into Soul Shield capped at 25% player max HP.
     */
    public static float[] computeSiphonHealAndShield(float realHealthDamage, float currentHealth,
                                                     float maxHealth, float currentShield) {
        if (realHealthDamage <= 0.0F || maxHealth <= 0.0F) {
            return new float[] { 0.0F, 0.0F };
        }
        float rawHeal = Math.min(maxHealth * 0.12F, realHealthDamage * 0.10F);
        float missingHp = Math.max(0.0F, maxHealth - currentHealth);
        float directHeal = Math.min(rawHeal, missingHp);
        float overflow = Math.max(0.0F, rawHeal - directHeal);
        float shieldGain = Math.max(0.0F, Math.min(maxHealth * SIPHON_SHIELD_CAP - Math.max(0.0F, currentShield), overflow));
        return new float[] { directHeal, shieldGain };
    }

    /**
     * Rift Dagger: rear 120-degree sector check (dot >= 0.5 between target look and attack vector).
     */
    public static boolean isBackstab(double attackerX, double attackerZ,
                                     double targetX, double targetZ,
                                     double targetLookX, double targetLookZ) {
        double toTargetX = targetX - attackerX;
        double toTargetZ = targetZ - attackerZ;
        double attackLenSq = toTargetX * toTargetX + toTargetZ * toTargetZ;
        double lookLenSq = targetLookX * targetLookX + targetLookZ * targetLookZ;
        if (attackLenSq <= 1.0E-6 || lookLenSq <= 1.0E-6) {
            return false;
        }
        double invAttack = 1.0 / Math.sqrt(attackLenSq);
        double invLook = 1.0 / Math.sqrt(lookLenSq);
        double dot = (toTargetX * invAttack) * (targetLookX * invLook)
            + (toTargetZ * invAttack) * (targetLookZ * invLook);
        return dot >= 0.5;
    }

    /**
     * Blade of Zero: Execute bonus triggers when target has 3 Existence stacks OR <= 35% HP.
     */
    public static float zeroSlashExecuteBonus(float currentHealth, float maxHealth, int existenceStacks) {
        if (maxHealth <= 0.0F) {
            return 0.0F;
        }
        boolean thresholdMet = existenceStacks >= 3 || (currentHealth / maxHealth) <= 0.35F;
        if (!thresholdMet) {
            return 0.0F;
        }
        float missing = Math.max(0.0F, maxHealth - currentHealth);
        return Math.min(maxHealth * 0.15F, missing * 0.18F);
    }

    /**
     * True lethal execute finisher for Blade of Zero against non-boss targets:
     * triggers at <= 25% remaining HP (or <= 35% with 3 Existence Reduction stacks).
     */
    public static boolean shouldLethalZeroExecute(float remainingHealth, float maxHealth,
                                                  int existenceStacks, boolean interruptImmune) {
        if (interruptImmune || maxHealth <= 0.0F || remainingHealth <= 0.0F) {
            return false;
        }
        float threshold = existenceStacks >= 3 ? 0.35F : 0.25F;
        return (remainingHealth / maxHealth) <= threshold;
    }

    /**
     * Boundary Greatsword 3-wave escalating ATK multipliers plus target max-HP damage.
     */
    public static float boundaryWaveDamageMultiplier(int wave) {
        return switch (wave) {
            case 0 -> 1.10F;
            case 1 -> 1.40F;
            default -> 1.85F;
        };
    }

    public static float boundaryWavePercentMaxHpBonus(int wave) {
        return switch (wave) {
            case 0 -> 0.04F;
            case 1 -> 0.06F;
            default -> 0.10F;
        };
    }

    public static float missingMarkExecuteBonus(float targetMaxHealth) {
        return Math.max(0.0F, targetMaxHealth) * 0.12F;
    }

    /**
     * Nihility Armor set VoidPower capacity bonus: +30 for 2-piece, +50 for 4-piece.
     */
    public static int armorSetVoidPowerBonus(int equippedPieces) {
        if (equippedPieces >= 4) {
            return 50;
        }
        if (equippedPieces >= 2) {
            return 30;
        }
        return 0;
    }

    /**
     * Tiered Void armor set bonus snapshot supporting Tier 1 (Stillstone), Tier 2 (Shade),
     * Tier 3 (Nihility) and smooth piece-by-piece upgrades across tiers.
     */
    public record ArmorSetBonus(
        int twoPieceTier,
        int fourPieceTier,
        int vpMaxBonus,
        int vpRegenPerTwoSeconds,
        double dodgeChance,
        int dodgeRefund,
        int autoRepairIntervalSeconds,
        boolean hasZeroCounter,
        boolean hasDebuffDecay,
        boolean hasShockwave
    ) {
        public static final ArmorSetBonus NONE = new ArmorSetBonus(0, 0, 0, 0, 0.0, 0, 0, false, false, false);

        public double maxHealthBonus() {
            return fourPieceTier == 3 ? 0.15 : (twoPieceTier == 3 ? 0.08 : 0.0);
        }

        public double armorBonus() {
            return twoPieceTier == 3 ? 0.10 : 0.0;
        }

        public int voidPowerRegen(int maxVoidPower) {
            return vpRegenPerTwoSeconds;
        }

        public int phaseDodgeRefund(int maxVoidPower) {
            return dodgeRefund;
        }

        public int durabilityRepairAmount(int maxDamage) {
            if (maxDamage <= 0) {
                return 0;
            }
            if (fourPieceTier == 3) {
                return Math.max(45, Math.round(maxDamage * 0.05F));
            }
            if (twoPieceTier == 3) {
                return Math.max(25, Math.round(maxDamage * 0.03F));
            }
            if (fourPieceTier == 2) {
                return Math.max(20, Math.round(maxDamage * 0.025F));
            }
            if (twoPieceTier == 2) {
                return Math.max(12, Math.round(maxDamage * 0.015F));
            }
            if (fourPieceTier == 1) {
                return Math.max(8, Math.round(maxDamage * 0.015F));
            }
            if (twoPieceTier == 1) {
                return Math.max(4, Math.round(maxDamage * 0.01F));
            }
            return 0;
        }
    }

    public static ArmorSetBonus tieredArmorSetBonus(int tier1Pieces, int tier2Pieces, int tier3Pieces) {
        int t1 = Math.max(0, tier1Pieces);
        int t2 = Math.max(0, tier2Pieces);
        int t3 = Math.max(0, tier3Pieces);
        int total = t1 + t2 + t3;
        if (total < 2) {
            return ArmorSetBonus.NONE;
        }
        int twoPieceTier = t3 >= 2 ? 3 : (t3 + t2 >= 2 ? 2 : 1);
        int fourPieceTier = total < 4 ? 0 : (t3 >= 4 ? 3 : (t3 + t2 >= 4 ? 2 : 1));

        int vpMaxBonus;
        if (fourPieceTier == 3) {
            vpMaxBonus = 50;
        } else if (fourPieceTier == 2) {
            vpMaxBonus = 35;
        } else if (fourPieceTier == 1) {
            vpMaxBonus = 20;
        } else if (twoPieceTier == 3) {
            vpMaxBonus = 30;
        } else if (twoPieceTier == 2) {
            vpMaxBonus = 20;
        } else {
            vpMaxBonus = 10;
        }

        int vpRegenPerTwoSeconds = switch (twoPieceTier) {
            case 3 -> 3; // +3 VP / 2s (tight economy, no infinite % scaling)
            case 2 -> 2; // +2 VP / 2s
            case 1 -> 1; // +1 VP / 2s
            default -> 0;
        };
        double dodgeChance = switch (fourPieceTier) {
            case 3 -> 0.16;
            case 2 -> 0.12;
            case 1 -> 0.08;
            default -> 0.0;
        };
        int dodgeRefund = switch (fourPieceTier) {
            case 3 -> 10;
            case 2 -> 6;
            case 1 -> 4;
            default -> 0;
        };
        int autoRepairIntervalSeconds;
        if (twoPieceTier == 0) {
            autoRepairIntervalSeconds = 0;
        } else if (fourPieceTier >= 1 || twoPieceTier >= 2) {
            autoRepairIntervalSeconds = 1;
        } else {
            autoRepairIntervalSeconds = 2;
        }
        return new ArmorSetBonus(
            twoPieceTier,
            fourPieceTier,
            vpMaxBonus,
            vpRegenPerTwoSeconds,
            dodgeChance,
            dodgeRefund,
            autoRepairIntervalSeconds,
            fourPieceTier == 3,
            twoPieceTier == 3,
            fourPieceTier >= 2
        );
    }

    private RelicBuildPolicy() {
    }
}
