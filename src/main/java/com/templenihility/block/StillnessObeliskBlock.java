package com.templenihility.block;

import com.mojang.serialization.MapCodec;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModEffects;
import com.templenihility.init.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class StillnessObeliskBlock extends Block {
    public static final MapCodec<StillnessObeliskBlock> CODEC = simpleCodec(StillnessObeliskBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final int PULSE_INTERVAL = 100;
    private static final double FIELD_RADIUS_SQUARED = 12.0 * 12.0;

    public StillnessObeliskBlock(BlockBehaviour.Properties properties) {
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
        if (!level.isClientSide() && state.getValue(ACTIVE)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        for (Player player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= FIELD_RADIUS_SQUARED) {
                player.addEffect(new MobEffectInstance(ModEffects.STILLNESS, 15 * 20, 0));
                if (VoidPower.get(player) < 0) {
                    VoidPower.zeroOut(player);
                }
            }
        }
        level.scheduleTick(pos, this, PULSE_INTERVAL);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        return toggle(state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return toggle(state, level, pos, player);
    }

    private InteractionResult toggle(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            boolean active = !state.getValue(ACTIVE);
            level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, active ? 1.2f : 0.8f);
            player.sendOverlayMessage(Component.translatable("message.templenihility.stillness_obelisk_" + (active ? "on" : "off")));
            if (active) {
                level.scheduleTick(pos, this, 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) != 0) return;
        if (state.getValue(ACTIVE)) {
            level.addParticle(ModParticles.NIHILITY_RIPPLE.get(),
                pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.2,
                pos.getY() + 0.6 + random.nextDouble() * 0.8,
                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.2,
                0.0, 0.025, 0.0);
        }
    }
}
