package com.templenihility.mixin;

import com.templenihility.client.ClientStasisZoneState;
import com.templenihility.stasis.VoidStasisManager;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suspends ThrownTrident#tick() (including Loyalty return acceleration and rotation)
 * while the trident is frozen inside a Void Stasis field so it never turns or breaks
 * stasis early, and resumes its exact original trajectory when released.
 */
@Mixin(ThrownTrident.class)
public abstract class ThrownTridentStasisMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void templenihility$freezeTridentInStasis(CallbackInfo ci) {
        ThrownTrident self = (ThrownTrident) (Object) this;
        boolean frozen = !self.level().isClientSide()
            ? VoidStasisManager.isEntityFrozen(self)
            : (self.getDeltaMovement().lengthSqr() < 1.0E-5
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
