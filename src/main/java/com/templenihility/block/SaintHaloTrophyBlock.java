package com.templenihility.block;

import com.mojang.serialization.MapCodec;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.entity.BossProgressionPolicy;
import com.templenihility.init.ModParticles;
import com.templenihility.stasis.VoidStasisManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 圣者星环碑 (Saint's Halo Trophy) — Placeable endgame monument forged from T5 Nihility Saint's
 * Terminus Halo Shard.
 */
public class SaintHaloTrophyBlock extends Block {
    public static final MapCodec<SaintHaloTrophyBlock> CODEC = simpleCodec(SaintHaloTrophyBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public SaintHaloTrophyBlock(BlockBehaviour.Properties properties) {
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
        if (level instanceof ServerLevel serverLevel && state.getValue(ACTIVE)) {
            pulseSanctuary(serverLevel, pos);
            level.scheduleTick(pos, this, BossProgressionPolicy.TROPHY_PULSE_INTERVAL_TICKS);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean desired = !level.hasNeighborSignal(pos);
        if (state.getValue(ACTIVE) != desired) {
            level.setBlock(pos, state.setValue(ACTIVE, desired), Block.UPDATE_ALL);
            if (desired) {
                pulseSanctuary(serverLevel, pos);
                level.scheduleTick(pos, this, BossProgressionPolicy.TROPHY_PULSE_INTERVAL_TICKS);
            }
            level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.55F, desired ? 0.72F : 1.15F);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        pulseSanctuary(level, pos);
        level.scheduleTick(pos, this, BossProgressionPolicy.TROPHY_PULSE_INTERVAL_TICKS);
    }

    private void pulseSanctuary(ServerLevel level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        VoidStasisManager.addTimedZone(
            level,
            center,
            BossProgressionPolicy.TROPHY_DOME_RADIUS,
            BossProgressionPolicy.TROPHY_PULSE_INTERVAL_TICKS + 12,
            SpatialDistortionPolicy.KIND_RITUAL
        );
        double r = BossProgressionPolicy.TROPHY_SANCTUARY_RADIUS;
        AABB area = new AABB(pos).inflate(r);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, ServerPlayer::isAlive)) {
            int current = VoidPower.get(player);
            int max = VoidPower.getMax(player);
            int next = BossProgressionPolicy.trophyNextPower(current, max);
            if (next != current) {
                VoidPower.set(player, next);
            }
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 65, 0, true, false, true));
        }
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
                pulseSanctuary(serverLevel, pos);
                level.scheduleTick(pos, this, BossProgressionPolicy.TROPHY_PULSE_INTERVAL_TICKS);
            }
            level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.65F, active ? 0.68F : 1.15F);
            player.sendOverlayMessage(Component.translatable("message.templenihility.saint_halo_trophy_" + (active ? "on" : "off")));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE) || random.nextInt(5) != 0) {
            return;
        }
        level.addParticle(ModParticles.ZERO_SIGIL.get(),
            pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5,
            0.0, 0.008, 0.0);
    }
}
