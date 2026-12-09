package com.templenihility.effect;

/**
 * Pure deterministic safety guards for secondary/reflected damage calls.
 *
 * <p>Prevents NeoForge's LivingEntity#actuallyHurt dead-flag precondition crash when
 * an exploding entity (such as a Creeper setting {@code this.dead = true} prior to
 * {@code ServerExplosion.hurtEntities}) triggers damage reflection or death-save AoE,
 * and prevents infinite thorns reflection loops or NaN/negative damage values.
 */
public final class EntityDamageSafetyPolicy {
    private EntityDamageSafetyPolicy() {
    }

    public static boolean canSafelyReceiveSecondaryDamage(boolean alive, boolean removed,
                                                          boolean deadOrDying, boolean deadFlag) {
        return alive && !removed && !deadOrDying && !deadFlag;
    }

    public static boolean shouldReflectIncomingDamage(boolean isExplosion, boolean isThorns,
                                                      boolean bypassesInvulnerability,
                                                      boolean sameEntity, boolean targetSafe,
                                                      float reflectAmount) {
        if (isExplosion || isThorns || bypassesInvulnerability || sameEntity || !targetSafe) {
            return false;
        }
        return Float.isFinite(reflectAmount) && reflectAmount > 0.0F;
    }

    public static float clampNonNegativeDamage(float amount) {
        if (!Float.isFinite(amount) || amount <= 0.0F) {
            return 0.0F;
        }
        return amount;
    }
}
