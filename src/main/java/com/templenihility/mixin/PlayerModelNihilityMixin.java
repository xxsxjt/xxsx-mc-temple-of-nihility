package com.templenihility.mixin;

import com.templenihility.client.NihilityPlayerAnimator;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives genuine 6-bone full-body martial skeletal poses on players wielding Nihility weapons & artifacts.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelNihilityMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void templenihility$applyFullBodyCombatPose(AvatarRenderState state, CallbackInfo ci) {
        NihilityPlayerAnimator.applyFullBodyPose((PlayerModel) (Object) this, state);
    }
}
