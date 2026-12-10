package com.templenihility.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MobEffectInstance.class)
public interface MobEffectInstanceDurationAccessor {
    @Accessor("duration")
    int templenihility$getDuration();

    @Accessor("duration")
    void templenihility$setDuration(int duration);
}
