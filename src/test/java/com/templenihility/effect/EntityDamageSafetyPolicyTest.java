package com.templenihility.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EntityDamageSafetyPolicyTest {
    @Test
    void rejectsAlreadyDeadFlaggedEntitiesEvenWhenHealthStillPositive() {
        // Reproduces Creeper.explodeCreeper(): dead == true while alive == true and deadOrDying == false.
        assertFalse(EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(true, false, false, true));
        assertFalse(EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(false, false, false, false));
        assertFalse(EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(true, true, false, false));
        assertFalse(EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(true, false, true, false));
        assertTrue(EntityDamageSafetyPolicy.canSafelyReceiveSecondaryDamage(true, false, false, false));
    }

    @Test
    void blocksExplosionThornsAndInvalidDamageReflections() {
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(true, false, false, false, true, 5.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, true, false, false, true, 5.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, true, false, true, 5.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, false, true, true, 5.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, false, false, false, 5.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, false, false, true, 0.0F));
        assertFalse(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, false, false, true, Float.NaN));
        assertTrue(EntityDamageSafetyPolicy.shouldReflectIncomingDamage(false, false, false, false, true, 4.5F));
    }

    @Test
    void clampsNegativeAndNonFiniteDamageCleanlyToZero() {
        assertEquals(0.0F, EntityDamageSafetyPolicy.clampNonNegativeDamage(-0.001F), 1e-6F);
        assertEquals(0.0F, EntityDamageSafetyPolicy.clampNonNegativeDamage(Float.NaN), 1e-6F);
        assertEquals(0.0F, EntityDamageSafetyPolicy.clampNonNegativeDamage(Float.POSITIVE_INFINITY), 1e-6F);
        assertEquals(6.25F, EntityDamageSafetyPolicy.clampNonNegativeDamage(6.25F), 1e-6F);
    }
}
