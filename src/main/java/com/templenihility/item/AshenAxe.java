package com.templenihility.item;

import com.templenihility.effect.NihilityRelicEffects;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;

public class AshenAxe extends Item {
    public AshenAxe(Item.Properties properties) {
        super(properties.axe(NihilityMaterials.STILLSTONE_TOOL, 5.5f, -3.05f));
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level().isClientSide()) {
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 0));
        if (target.getArmorValue() > 0 && attacker instanceof Player player
                && target.level() instanceof ServerLevel serverLevel) {
            NihilityRelicEffects.applyArmorShatter(target, 40);
            target.invulnerableTime = 0;
            target.hurtServer(serverLevel, player.damageSources().magic(), 2.5F);
            Vec3 pos = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            Vec3 look = player.getLookAngle();
            NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_AXE_SHATTER,
                pos.x, pos.y, pos.z, pos.x + look.x, pos.y + look.y, pos.z + look.z, 0.95F, 9, (byte) 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.templenihility.tier_1_badge").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.templenihility.ashen_axe_desc").withStyle(ChatFormatting.GRAY));
    }
}
