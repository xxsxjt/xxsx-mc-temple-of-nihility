package com.templenihility.mixin;

import com.templenihility.effect.VoidPhaseEvents;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

@Mixin(Player.class)
public abstract class PlayerVoidPhaseMixin {
    @Inject(
        method = "tick",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/entity/player/Player;noPhysics:Z",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER
        )
    )
    private void templenihility$applyVoidPhaseCollision(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (VoidPhaseEvents.hasFullPhase(self)) {
            self.noPhysics = true;
            self.setOnGround(false);
        }
    }

    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void templenihility$keepVoidPhaseStanding(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (VoidPhaseEvents.hasFullPhase(self)) {
            self.setPose(Pose.STANDING);
            ci.cancel();
        }
    }
}
