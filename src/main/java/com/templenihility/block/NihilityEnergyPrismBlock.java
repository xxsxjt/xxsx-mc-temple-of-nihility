package com.templenihility.block;

import com.mojang.serialization.MapCodec;
import com.templenihility.blockentity.NihilityEnergyPrismBlockEntity;
import com.templenihility.init.ModBlockEntities;
import com.templenihility.init.ModParticles;
import com.templenihility.menu.NihilityEnergyMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public class NihilityEnergyPrismBlock extends BaseEntityBlock {
    public static final MapCodec<NihilityEnergyPrismBlock> CODEC = simpleCodec(NihilityEnergyPrismBlock::new);
    public static final IntegerProperty CHARGE_LEVEL = IntegerProperty.create("charge_level", 0, 3);

    public NihilityEnergyPrismBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGE_LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE_LEVEL);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NihilityEnergyPrismBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
            ? null
            : createTickerHelper(type, ModBlockEntities.NIHILITY_ENERGY_PRISM.get(), NihilityEnergyPrismBlockEntity::serverTick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        return openConsole(level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return openConsole(level, pos, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int charge = state.getValue(CHARGE_LEVEL);
        int chance = Math.max(2, 7 - charge);
        if (random.nextInt(chance) != 0) {
            return;
        }
        level.addParticle(random.nextBoolean() ? ModParticles.CHAOS_GLINT.get() : ModParticles.NIHILITY_RIPPLE.get(),
            pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
            pos.getY() + 1.02 + random.nextDouble() * 0.22,
            pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
            0.0, 0.015 + charge * 0.005, 0.0);
    }

    private InteractionResult openConsole(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel) || !(level.getBlockEntity(pos) instanceof NihilityEnergyPrismBlockEntity prism)) {
            return InteractionResult.PASS;
        }
        MenuProvider provider = new SimpleMenuProvider(
            (id, inventory, p) -> new NihilityEnergyMenu(id, inventory, prism),
            Component.translatable("container.templenihility.nihility_energy_prism"));
        player.openMenu(provider);
        return InteractionResult.SUCCESS;
    }
}
