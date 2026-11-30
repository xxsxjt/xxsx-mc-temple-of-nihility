package com.templenihility.item;

import com.templenihility.TempleNihilityMod;
import com.templenihility.energy.NegativeEntropyPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModEffects;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class NihilityZeroingSealItem extends Item {
    public static final Identifier SHIELD_CAPACITY_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "zeroing_debt_shield");
    private static final double PULSE_RADIUS = 8.0;

    public NihilityZeroingSealItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.NIHILITY.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_zeroing_seal")
            .withStyle(NihilityAspect.NIHILITY.detailStyle()));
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

        player.getCooldowns().addCooldown(stack, 20 * 10);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(PULSE_RADIUS), living -> living.isAlive()
                    && !(living instanceof Player)
                    && living.getType().getCategory() == MobCategory.MONSTER
                    && living.distanceToSqr(player) <= PULSE_RADIUS * PULSE_RADIUS)) {
            for (MobEffectInstance effect : List.copyOf(target.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
                    target.removeEffect(effect.getEffect());
                }
            }
            target.setAbsorptionAmount(0.0F);
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            target.addEffect(new MobEffectInstance(ModEffects.ZEROED, 160));
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                target.getX(), target.getY() + 0.8, target.getZ(), 16, 0.35, 0.5, 0.35, 0.02);
        }

        int maxPower = VoidPower.getMax(player);
        int clearedDebt = VoidPower.zeroOut(player);
        float shield = NegativeEntropyPolicy.zeroingDebtShieldFraction(clearedDebt, maxPower)
            * player.getMaxHealth();
        if (shield > 0.0F) {
            // Vanilla clamps absorption to MAX_ABSORPTION (normally zero).
            // Reserve capacity before granting the exact percentage shield.
            var capacity = player.getAttribute(Attributes.MAX_ABSORPTION);
            if (capacity != null) {
                float current = player.getAbsorptionAmount();
                var existing = capacity.getModifier(SHIELD_CAPACITY_ID);
                double amount = Math.max(shield, existing == null ? 0.0 : existing.amount());
                capacity.removeModifier(SHIELD_CAPACITY_ID);
                capacity.addTransientModifier(new AttributeModifier(SHIELD_CAPACITY_ID, amount,
                    AttributeModifier.Operation.ADD_VALUE));
                player.setAbsorptionAmount(Math.max(current, shield));
            }
        }
        player.addEffect(new MobEffectInstance(ModEffects.STILLNESS, 120));
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI * 2.0 / 48.0;
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                player.getX() + Math.cos(angle) * PULSE_RADIUS, player.getY() + 0.3,
                player.getZ() + Math.sin(angle) * PULSE_RADIUS, 1, 0.0, 0.1, 0.0, 0.01);
        }
        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
            player.getX(), player.getY() + 0.8, player.getZ(), 40, 1.0, 0.6, 1.0, 0.04);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 1.0F, 0.65F);
        player.swing(hand, true);
        return InteractionResult.SUCCESS_SERVER;
    }
}
