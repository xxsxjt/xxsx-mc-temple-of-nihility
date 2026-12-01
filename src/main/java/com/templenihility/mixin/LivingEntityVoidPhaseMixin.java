package com.templenihility.mixin;

import com.templenihility.effect.VoidPhaseEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityVoidPhaseMixin {
    @Inject(method = "updateInvisibilityStatus", at = @At("HEAD"))
    private void templenihility$rememberPhaseVisibility(CallbackInfo ci) {
        if ((Object) this instanceof Player player && !player.level().isClientSide()) {
            VoidPhaseEvents.rememberPhaseInvisibility(player);
        }
    }

    @Inject(method = "updateInvisibilityStatus", at = @At("TAIL"))
    private void templenihility$keepPhaseInvisible(CallbackInfo ci) {
        if ((Object) this instanceof Player player && VoidPhaseEvents.hasAnyPhase(player)) {
            player.setInvisible(true);
        }
    }

    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void templenihility$hidePhaseFromMobs(Entity targetingEntity, CallbackInfoReturnable<Double> cir) {
        if ((Object) this instanceof Player player) {
            if (VoidPhaseEvents.hasFullPhase(player)) {
                cir.setReturnValue(0.0D);
            } else if (VoidPhaseEvents.hasWeakPhase(player)) {
                cir.setReturnValue(Math.min(cir.getReturnValueD(), 0.05D));
            }
        }
    }
}
