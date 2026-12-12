package com.templenihility.item;

import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class AshenSword extends Item {
    public AshenSword(Item.Properties properties) {
        super(properties.sword(NihilityMaterials.STILLSTONE_TOOL, 3.5f, -2.35f));
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level().isClientSide()) {
            return;
        }
        boolean alreadyDebuffed = target.getActiveEffects().stream()
            .anyMatch(effect -> !effect.getEffect().value().isBeneficial());
        boolean vulnerable = alreadyDebuffed
            || target.is(EntityTypeTags.UNDEAD)
            || target.getHealth() <= target.getMaxHealth() * 0.5F;
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
        if (vulnerable && attacker instanceof Player player && target.level() instanceof ServerLevel serverLevel) {
            target.invulnerableTime = 0;
            target.hurtServer(serverLevel, player.damageSources().magic(), 2.5F);
            double cy = target.getY() + target.getBbHeight() * 0.55;
            NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_ZERO_EXECUTE,
                target.getX(), cy, target.getZ(), target.getX(), cy, target.getZ(), 0.72F, 9, (byte) 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.templenihility.tier_1_badge").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.templenihility.ashen_sword_desc").withStyle(ChatFormatting.GRAY));
    }
}
