package com.templenihility.item;

import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.rewind.EventRewindManager;
import com.templenihility.rewind.EventRewindPolicy;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * 归零摆 (Zero Pendulum) — Arms a 6-second Event-Rewind window that erases the next
 * heavy or lethal incoming hit as if it never happened, shifting the wielder's
 * Existence Scale downward (even into Negative Existence debt).
 */
public class ZeroPendulumItem extends Item {

    public ZeroPendulumItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.NIHILITY.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.zero_pendulum")
            .withStyle(NihilityAspect.NIHILITY.detailStyle()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (EventRewindManager.isArmed(serverPlayer)) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.templenihility.zero_pendulum_already_armed"));
            return InteractionResult.FAIL;
        }
        EventRewindManager.armWindow(serverPlayer);
        player.getCooldowns().addCooldown(stack, EventRewindPolicy.COOLDOWN_TICKS);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.VOID_COLLAPSE.get(), SoundSource.PLAYERS, 0.80F, 1.12F);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.35, 0.35, 0.35, 0.01);
        serverLevel.sendParticles(ModParticles.ZERO_SIGIL.get(),
            player.getX(), player.getY() + 1.2, player.getZ(), 2, 0.25, 0.25, 0.25, 0.0);
        serverPlayer.sendOverlayMessage(Component.translatable("message.templenihility.zero_pendulum_armed"));
        return InteractionResult.SUCCESS;
    }
}
