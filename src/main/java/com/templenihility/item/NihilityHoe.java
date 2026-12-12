package com.templenihility.item;

import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModSounds;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

public class NihilityHoe extends Item {
    public NihilityHoe(Item.Properties properties) {
        super(properties.hoe(NihilityMaterials.TOOL, 0.0f, -0.5f));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos origin = context.getClickedPos();
        BlockState clicked = level.getBlockState(origin);
        Player player = context.getPlayer();
        if (clicked.getBlock() instanceof CropBlock crop && crop.isMaxAge(clicked)) {
            if (level instanceof ServerLevel sl && player != null) {
                int harvested = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = origin.offset(dx, 0, dz);
                        BlockState st = sl.getBlockState(p);
                        if (st.getBlock() instanceof CropBlock c && c.isMaxAge(st)) {
                            Block.dropResources(st, sl, p, null, player, context.getItemInHand());
                            sl.setBlock(p, c.getStateForAge(0), Block.UPDATE_ALL);
                            harvested++;
                        }
                    }
                }
                if (harvested > 0) {
                    VoidPower.add(player, Math.min(9, harvested));
                    if (!player.getAbilities().instabuild) {
                        context.getItemInHand().hurtAndBreak(1, player, context.getHand());
                    }
                    sl.playSound(null, origin, ModSounds.SANCTUARY_CHIME.get(), SoundSource.PLAYERS, 0.65F, 1.25F);
                    NihilityNetwork.broadcastLineVfx(sl, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
                        origin.getX() + 0.5, origin.getY() + 0.25, origin.getZ() + 0.5,
                        origin.getX() + 0.5, origin.getY() + 0.25, origin.getZ() + 0.5, 1.55F, 12, (byte) 0);
                }
            }
            return InteractionResult.SUCCESS;
        }
        InteractionResult res = super.useOn(context);
        if (!level.isClientSide() && res.consumesAction() && player != null) {
            VoidPower.add(player, 2);
        }
        return res;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(NihilityAspect.NIHILITY.line());
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_hoe_desc").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.templenihility.nihility_gear").withStyle(ChatFormatting.DARK_GRAY));
    }
}
