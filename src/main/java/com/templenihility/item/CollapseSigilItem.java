package com.templenihility.item;

import com.templenihility.world.NihilityVisualEffects;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.entity.BossProgressionPolicy;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.SpatialSeveringManager;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 坍缩印玺 (Collapse Sigil) — Endgame active conceptual relic forged from T5 Nihility Saint's
 * Terminus Halo Shard and T4 Grand Envoy's Order Astrolabe Core.
 */
public class CollapseSigilItem extends Item {
    public CollapseSigilItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.NIHILITY.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.collapse_sigil")
            .withStyle(NihilityAspect.NIHILITY.detailStyle()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            PlayerWeaponActions.notifyClientSkillStart(player, hand, "ARTIFACT_CAST");
            return InteractionResult.SUCCESS;
        }

        if (!player.getAbilities().instabuild && !VoidPower.tryConsume(player, BossProgressionPolicy.COLLAPSE_SIGIL_ENERGY_COST)) {
            player.sendOverlayMessage(Component.translatable(
                "message.templenihility.not_enough_void_power",
                BossProgressionPolicy.COLLAPSE_SIGIL_ENERGY_COST,
                VoidPower.get(player),
                VoidPower.getMax(player)));
            return InteractionResult.FAIL;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(14.0));
        HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() == HitResult.Type.MISS
            ? eye.add(look.scale(BossProgressionPolicy.COLLAPSE_SIGIL_CAST_DISTANCE))
            : hit.getLocation().add(0.0, 0.8, 0.0);

        int postPower = VoidPower.get(player);
        boolean overdraft = postPower < 0;
        float damage = BossProgressionPolicy.collapseSigilDamage(postPower);

        VoidStasisManager.addDynamicTimedZone(
            serverLevel,
            center,
            BossProgressionPolicy.COLLAPSE_SIGIL_START_RADIUS,
            BossProgressionPolicy.COLLAPSE_SIGIL_END_RADIUS,
            BossProgressionPolicy.COLLAPSE_SIGIL_DURATION_TICKS,
            SpatialDistortionPolicy.KIND_COLLAPSE
        );

        double radius = BossProgressionPolicy.COLLAPSE_SIGIL_START_RADIUS;
        AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
            center.x + radius, center.y + radius, center.z + radius);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
            e -> e != player && !(e instanceof Player) && e.isAlive());
        int hitCount = 0;
        for (LivingEntity victim : victims) {
            if (victim.position().distanceToSqr(center) > radius * radius) {
                continue;
            }
            Vec3 pull = center.subtract(victim.position());
            if (pull.lengthSqr() > 0.04) {
                victim.setDeltaMovement(victim.getDeltaMovement().scale(0.35).add(pull.normalize().scale(0.68)).add(0.0, 0.14, 0.0));
                victim.hurtMarked = true;
            }
            victim.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player), damage);
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 90, 2, true, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 90, 1, true, false, true));
            hitCount++;
        }

        SpatialSeveringManager.tryTriggerZeroFracture(serverLevel, player, player.position().add(0.0, 1.0, 0.0), 8.0);
        SpatialSeveringManager.forceDetonateOwnerCuts(serverLevel, player, center, BossProgressionPolicy.COLLAPSE_SIGIL_START_RADIUS + 4.5);
        NihilityVisualEffects.saintCollapse(serverLevel, center, BossProgressionPolicy.COLLAPSE_SIGIL_START_RADIUS);
        serverLevel.playSound(null, center.x, center.y, center.z,
            ModSounds.VOID_COLLAPSE.get(), SoundSource.PLAYERS, 1.0F, overdraft ? 0.82F : 0.98F);

        String detail = hitCount > 0 ? "×" + hitCount : (overdraft ? "14.0" : "");
        NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.SPATIAL_COLLAPSE,
            -BossProgressionPolicy.COLLAPSE_SIGIL_ENERGY_COST, detail);
        player.sendOverlayMessage(Component.translatable(
            overdraft ? "message.templenihility.collapse_sigil_overdraft" : "message.templenihility.collapse_sigil_cast"));
        player.getCooldowns().addCooldown(stack, BossProgressionPolicy.COLLAPSE_SIGIL_COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }
}
