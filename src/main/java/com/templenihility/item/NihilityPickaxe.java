package com.templenihility.item;

import com.templenihility.energy.VoidPower;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class NihilityPickaxe extends Item {
    public NihilityPickaxe(Item.Properties properties) {
        super(properties.pickaxe(NihilityMaterials.TOOL, 4.5f, -2.55f));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player && state.getDestroySpeed(level, pos) > 0.0F) {
            String blockName = state.getBlock().getDescriptionId();
            boolean isOre = state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
                || blockName.contains("ore")
                || blockName.contains("nihility")
                || blockName.contains("stillness");
            if (isOre) {
                VoidPower.add(player, 5);
                player.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 1));
                if (level instanceof ServerLevel sl) {
                    NihilityNetwork.broadcastLineVfx(sl, LineVfxPayload.KIND_ZERO_EXECUTE,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.55F, 8, (byte) 0);
                }
            } else if (level.getRandom().nextFloat() < 0.50F) {
                VoidPower.add(player, 2);
            }
        }
        return super.mineBlock(stack, level, state, pos, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.NIHILITY.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_pickaxe_desc").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_gear").withStyle(ChatFormatting.DARK_GRAY));
    }
}
