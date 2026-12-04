package com.templenihility.item;

import java.util.function.Consumer;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import static com.templenihility.item.StarCompassPolicy.ProximityBand;

public class NihilityStarCompassItem extends NihilityTooltipItem {
    public NihilityStarCompassItem(Properties properties, boolean foil, String tooltipKey) {
        super(properties, foil, tooltipKey);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.star_compass.wrong_dimension")
                .withStyle(ChatFormatting.GRAY));
            player.getCooldowns().addCooldown(stack, StarCompassPolicy.COOLDOWN_NOT_FOUND_TICKS);
            return InteractionResult.SUCCESS_SERVER;
        }

        BlockPos found = serverLevel.findNearestMapStructure(ModTags.Structures.NIHILITY_LANDMARKS,
            player.blockPosition(), StarCompassPolicy.SEARCH_RADIUS_CHUNKS, false);
        if (found == null) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.star_compass.not_found")
                .withStyle(ChatFormatting.GRAY));
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK,
                SoundSource.PLAYERS, 0.7F, 0.65F);
            player.getCooldowns().addCooldown(stack, StarCompassPolicy.COOLDOWN_NOT_FOUND_TICKS);
            return InteractionResult.SUCCESS_SERVER;
        }

        StarCompassPolicy.BearingResult br = StarCompassPolicy.resolveBearing(
            player.getBlockX(), player.getBlockZ(), found.getX(), found.getZ());
        if (br.band() == ProximityBand.ARRIVED) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.star_compass.arrived",
                br.horizontalDistance()).withStyle(ChatFormatting.WHITE));
        } else {
            Component direction = Component.translatable(br.direction().getTranslationKey());
            boolean near = br.band() == ProximityBand.NEAR;
            String messageKey = near ? "message.templenihility.star_compass.near"
                : "message.templenihility.star_compass.found";
            ChatFormatting color = near ? ChatFormatting.WHITE : ChatFormatting.GRAY;
            player.sendOverlayMessage(Component.translatable(messageKey, direction, br.horizontalDistance())
                .withStyle(color));
        }

        double startX = player.getX();
        double startY = player.getEyeY() - 0.3;
        double startZ = player.getZ();
        for (double[] offset : StarCompassPolicy.sampleTrailOffsets(br.unitDx(), br.unitDz(), 12, 1.2, 0.75)) {
            double x = startX + offset[0];
            double y = startY + offset[1];
            double z = startZ + offset[2];
            serverLevel.sendParticles(ModParticles.NIHILITY_MOTE.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 0.9F, 1.15F);
        player.getCooldowns().addCooldown(stack, StarCompassPolicy.COOLDOWN_FOUND_TICKS);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_star_compass_use")
            .withStyle(ChatFormatting.GRAY));
    }
}
