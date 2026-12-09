package com.templenihility.effect;

import com.templenihility.mixin.LivingEntityDeadAccessor;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Runtime entity damage safety helper bridging vanilla LivingEntity#dead state
 * with {@link EntityDamageSafetyPolicy}.
 */
public final class EntityDamageSafety {
    private EntityDamageSafety() {
    }

    public static boolean canSafelyHurt(LivingEntity target) {
        if (target == null) {
            return false;
        }
        boolean deadFlag = target instanceof LivingEntityDeadAccessor accessor
            && accessor.templenihility$isDeadFlag();
        return EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(
            target.isAlive(),
            target.isRemoved(),
            target.isDeadOrDying(),
            deadFlag
        );
    }

    public static boolean canReflectDamage(DamageSource source, LivingEntity victim,
                                           LivingEntity attacker, float reflectAmount) {
        if (source == null || victim == null || attacker == null) {
            return false;
        }
        return EntityDamageSafetyPolicy.shouldReflectIncomingDamage(
            source.is(DamageTypeTags.IS_EXPLOSION),
            source.is(DamageTypes.THORNS),
            source.is(DamageTypeTags.BYPASSES_INVULNERABILITY),
            attacker == victim,
            canSafelyHurt(attacker),
            reflectAmount
        );
    }
}
