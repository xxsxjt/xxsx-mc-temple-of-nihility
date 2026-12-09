package com.templenihility.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes vanilla LivingEntity#dead so secondary/reflected damage handlers never call
 * hurtServer() on an already-dead entity (e.g., an exploding Creeper whose dead flag is
 * set to true before ServerExplosion.hurtEntities runs, while health is still > 0).
 */
@Mixin(LivingEntity.class)
public interface LivingEntityDeadAccessor {
    @Accessor("dead")
    boolean templenihility$isDeadFlag();
}
