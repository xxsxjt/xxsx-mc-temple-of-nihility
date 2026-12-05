package com.templenihility.block;

import com.mojang.serialization.MapCodec;
import com.templenihility.init.ModParticles;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 静滞锚柱 (Void Stasis Anchor) — Projects a 6-block timeless pure-space stasis field.
 *
 * <p>Toggleable by right-click or redstone signal. While active, projectiles, falling
 * blocks, item decay, fire timers, and non-boss mobs inside the radius freeze in place
 * and resume their preserved momentum the exact tick the anchor turns off.
 */
public class StasisAnchorBlock extends Block {
    public static final MapCodec<StasisAnchorBlock> CODEC = simpleCodec(StasisAnchorBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final int HEARTBEAT_TICKS = 40;

    public StasisAnchorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel) {
            if (state.getValue(ACTIVE)) {
                VoidStasisManager.registerAnchor(serverLevel, pos, VoidStasisPolicy.ANCHOR_RADIUS);
                level.scheduleTick(pos, this, HEARTBEAT_TICKS);
            } else {
                VoidStasisManager.unregisterAnchor(serverLevel, pos);
            }
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        VoidStasisManager.unregisterAnchor(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        // Redstone signal forces stasis OFF when powered (or allows clean automation toggle)
        boolean desiredActive = !powered;
        if (state.getValue(ACTIVE) != desiredActive) {
            level.setBlock(pos, state.setValue(ACTIVE, desiredActive), Block.UPDATE_ALL);
            if (desiredActive) {
                VoidStasisManager.registerAnchor(serverLevel, pos, VoidStasisPolicy.ANCHOR_RADIUS);
                level.scheduleTick(pos, this, HEARTBEAT_TICKS);
            } else {
                VoidStasisManager.unregisterAnchor(serverLevel, pos);
            }
            level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS,
                0.55F, desiredActive ? 0.55F : 1.15F);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            VoidStasisManager.unregisterAnchor(level, pos);
            return;
        }
        VoidStasisManager.registerAnchor(level, pos, VoidStasisPolicy.ANCHOR_RADIUS);
        level.scheduleTick(pos, this, HEARTBEAT_TICKS);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        return toggle(state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return toggle(state, level, pos, player);
    }

    private InteractionResult toggle(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            boolean active = !state.getValue(ACTIVE);
            level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
            if (active) {
                VoidStasisManager.registerAnchor(serverLevel, pos, VoidStasisPolicy.ANCHOR_RADIUS);
                level.scheduleTick(pos, this, HEARTBEAT_TICKS);
            } else {
                VoidStasisManager.unregisterAnchor(serverLevel, pos);
            }
            level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS,
                0.65F, active ? 0.52F : 1.20F);
            player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_anchor_" + (active ? "on" : "off")));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE) || random.nextInt(5) != 0) {
            return;
        }
        level.addParticle(ModParticles.NIHILITY_RIPPLE.get(),
            pos.getX() + 0.5,
            pos.getY() + 1.08,
            pos.getZ() + 0.5,
            0.0, 0.008, 0.0);
    }
}
