package com.templenihility.action;

/**
 * Combat durability, poise, and bounded Void Erosion policy for Temple of Nihility guardians (T1..T5).
 * Calibrated directly against Vanilla bosses (Iron Golem 100 / Wither 300 / Warden 500) and
 * Earth: Xuanxue Astral Sovereign (450 HP, 10 armor, 14 base ATK) so fights are dramatic, skill-driven,
 * and free of percent-HP one-shots or unkillable damage-cap bloat.
 */
public final class CreatureCombatPolicy {
    public static final float MAX_MOB_VOID_EROSION_PER_HIT = 8.0F;
    public static final float MAX_PLAYER_VOID_EROSION_PER_HIT = 3.5F;

    private static int clampTier(int tier) {
        return Math.max(1, Math.min(5, tier));
    }

    /** Single-hit damage cap as a fraction of max HP (prevents extreme modded one-shots only). */
    public static float singleHitDamageCap(int tier, float maxHealth) {
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return 1.0F;
        }
        float fraction = switch (clampTier(tier)) {
            case 1 -> 0.50F;
            case 2 -> 0.40F;
            case 3 -> 0.30F;
            case 4 -> 0.22F;
            default -> 0.15F;
        };
        return Math.max(6.0F, maxHealth * fraction);
    }

    /** Modest Void Phase mitigation multiplier (lower = stronger defense). */
    public static float incomingDamageMultiplier(int tier, double healthFraction) {
        int t = clampTier(tier);
        double hp = Double.isFinite(healthFraction) ? Math.max(0.0, Math.min(1.0, healthFraction)) : 1.0;
        return switch (t) {
            case 1, 2 -> 1.00F;
            case 3 -> 0.92F;
            case 4 -> hp <= 0.50 ? 0.82F : 0.88F;
            default -> hp <= 0.45 ? 0.84F : 0.90F;
        };
    }

    /** Computes final incoming damage after Void Phase mitigation and single-hit cap. */
    public static float mitigatedDamage(int tier, float incomingDamage, float maxHealth, double healthFraction) {
        if (!Float.isFinite(incomingDamage) || incomingDamage <= 0.0F) {
            return 0.0F;
        }
        float reduced = incomingDamage * incomingDamageMultiplier(tier, healthFraction);
        float cap = singleHitDamageCap(tier, maxHealth);
        return Math.min(reduced, cap);
    }

    /**
     * Super-armor poise check during skill windup:
     * Tier 3+ (Envoy / Grand Envoy / Saint) keep full casting poise during windups.
     * Tier 1-2 require a heavy blow (>= 35% max HP) to interrupt.
     */
    public static boolean canInterruptWindup(int tier, float mitigatedDamage, float maxHealth) {
        if (clampTier(tier) >= 3) {
            return false;
        }
        if (!Float.isFinite(mitigatedDamage) || !Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return false;
        }
        return mitigatedDamage >= maxHealth * 0.35F;
    }

    /**
     * Bounded armor-piercing Void Erosion bonus damage (NO percent-max-HP boss deletion!).
     * Adds a modest flat magic chip on major signature skills (gated by per-target cooldown).
     */
    public static float voidErosionBonus(int tier, float targetMaxHealth, boolean targetIsPlayer,
                                         float skillMultiplier) {
        int t = clampTier(tier);
        float mult = Float.isFinite(skillMultiplier) ? Math.max(0.0F, Math.min(2.0F, skillMultiplier)) : 0.0F;
        if (mult <= 0.01F) {
            return 0.0F;
        }
        if (targetIsPlayer) {
            float base = switch (t) {
                case 1 -> 0.5F;
                case 2 -> 1.0F;
                case 3 -> 1.5F;
                case 4 -> 2.0F;
                default -> 2.5F;
            };
            return Math.min(MAX_PLAYER_VOID_EROSION_PER_HIT, base * mult);
        }
        float base = switch (t) {
            case 1 -> 1.0F;
            case 2 -> 1.5F;
            case 3 -> 2.0F;
            case 4 -> 2.8F;
            default -> 3.0F;
        };
        return Math.min(MAX_MOB_VOID_EROSION_PER_HIT, base * mult);
    }

    /** Light defensive shove damage (kept low so close-range shoves create space, not free burst). */
    public static float retaliationBurstDamage(int tier, float attackDamage) {
        float atk = Float.isFinite(attackDamage) ? Math.max(4.0F, attackDamage) : 8.0F;
        return atk * 0.35F;
    }

    private CreatureCombatPolicy() {
    }
}
