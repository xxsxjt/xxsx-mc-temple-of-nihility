package com.templenihility.item;

import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 静滞折镜 (Void Stasis Lens) — Projects a 5-second, 4.5-block timeless Void Stasis field
 * at the aimed coordinate, freezing incoming projectiles, falling blocks, and nearby mobs
 * before releasing their preserved momentum when the field dissolves.
 */
public class StasisLensItem extends Item {
    public StasisLensItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.VOID.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.stasis_lens")
            .withStyle(NihilityAspect.VOID.detailStyle()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild && !VoidPower.tryConsume(player, VoidStasisPolicy.LENS_ENERGY_COST)) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_lens_no_energy",
                VoidStasisPolicy.LENS_ENERGY_COST));
            return InteractionResult.FAIL;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(VoidStasisPolicy.LENS_MAX_CAST_RANGE));
        HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() == HitResult.Type.MISS
            ? eye.add(look.scale(VoidStasisPolicy.LENS_SKY_FALLBACK_RANGE))
            : hit.getLocation().add(0.0, 0.8, 0.0);

        int postPower = VoidPower.get(player);
        double radius = VoidStasisPolicy.lensRadiusForPower(postPower);
        int duration = VoidStasisPolicy.lensDurationForPower(postPower);
        boolean overdraftResonance = postPower < 0;
        int domainTier = VoidStasisPolicy.defaultDomainTierForKind(SpatialDistortionPolicy.KIND_LENS, overdraftResonance);
        VoidStasisManager.addTimedZone(serverLevel, center, radius, duration, SpatialDistortionPolicy.KIND_LENS, player.getUUID(), domainTier);
        player.getCooldowns().addCooldown(stack, VoidStasisPolicy.LENS_COOLDOWN_TICKS);

        serverLevel.playSound(null, center.x, center.y, center.z,
            ModSounds.VOID_COLLAPSE.get(), SoundSource.PLAYERS, 0.88F, overdraftResonance ? 0.90F : 1.08F);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            center.x, center.y, center.z, 6, 0.8, 0.6, 0.8, 0.01);
        if (overdraftResonance) {
            serverLevel.sendParticles(ModParticles.ZERO_SIGIL.get(),
                center.x, center.y + 0.4, center.z, 4, 0.5, 0.4, 0.5, 0.0);
        }
        NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.STASIS_FIELD,
            -VoidStasisPolicy.LENS_ENERGY_COST, overdraftResonance ? "6.0m" : "");
        player.sendOverlayMessage(Component.translatable(
            overdraftResonance ? "message.templenihility.stasis_lens_overdraft_cast" : "message.templenihility.stasis_lens_cast"));
        return InteractionResult.SUCCESS;
    }
}
