package com.templenihility.item;

import com.templenihility.energy.VoidPower;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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

public class AshenPickaxe extends Item {
    public AshenPickaxe(Item.Properties properties) {
        super(properties.pickaxe(NihilityMaterials.STILLSTONE_TOOL, 1.0f, -2.8f));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player && state.getDestroySpeed(level, pos) > 0.0F) {
            String blockName = state.getBlock().getDescriptionId();
            boolean isOre = state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
                || blockName.contains("ore")
                || blockName.contains("nihility");
            if (isOre) {
                VoidPower.add(player, 2);
                player.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 0));
            } else if (level.getRandom().nextFloat() < 0.15F) {
                VoidPower.add(player, 1);
            }
        }
        return super.mineBlock(stack, level, state, pos, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.templenihility.tier_1_badge").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.templenihility.ashen_pickaxe_desc").withStyle(ChatFormatting.DARK_AQUA));
    }
}
