package com.templenihility.mixin;

import com.templenihility.client.ClientStasisZoneState;
import com.templenihility.stasis.VoidStasisManager;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents vanilla AbstractArrow#tick() from recomputing atan2(0, 0) rotation while
 * frozen inside a Void Stasis field on both server and client, preserving the exact
 * visual flight angle of suspended arrows and tridents until release.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowStasisMixin {
    @Shadow
    protected abstract boolean isInGround();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void templenihility$freezeArrowInStasis(CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        boolean frozen = !self.level().isClientSide()
            ? VoidStasisManager.isEntityFrozen(self)
            : (!this.isInGround()
                && self.getDeltaMovement().lengthSqr() < 1.0E-5
                && ClientStasisZoneState.isPointInStasis(
                    self.getX(), self.getY() + self.getBbHeight() * 0.5, self.getZ()));
        if (!frozen) {
            return;
        }
        self.xo = self.getX();
        self.yo = self.getY();
        self.zo = self.getZ();
        self.yRotO = self.getYRot();
        self.xRotO = self.getXRot();
        ci.cancel();
    }
}
