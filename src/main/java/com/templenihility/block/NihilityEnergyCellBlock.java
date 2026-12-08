package com.templenihility.block;

import com.mojang.serialization.MapCodec;
import com.templenihility.blockentity.NihilityEnergyCellBlockEntity;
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

public class NihilityEnergyCellBlock extends BaseEntityBlock {
    public static final MapCodec<NihilityEnergyCellBlock> CODEC = simpleCodec(NihilityEnergyCellBlock::new);
    public static final IntegerProperty CHARGE_LEVEL = IntegerProperty.create("charge_level", 0, 3);

    public NihilityEnergyCellBlock(BlockBehaviour.Properties properties) {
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
        return new NihilityEnergyCellBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
            ? null
            : createTickerHelper(type, ModBlockEntities.NIHILITY_ENERGY_CELL.get(), NihilityEnergyCellBlockEntity::serverTick);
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
        int chance = Math.max(2, 8 - charge * 2);
        if (random.nextInt(chance) != 0) {
            return;
        }
        level.addParticle(charge >= 2 ? ModParticles.NIHILITY_MOTE.get() : ModParticles.ABYSS_EMBER.get(),
            pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.55,
            pos.getY() + 0.68 + random.nextDouble() * 0.24,
            pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.55,
            0.0, 0.008 + charge * 0.004, 0.0);
    }

    private InteractionResult openConsole(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel) || !(level.getBlockEntity(pos) instanceof NihilityEnergyCellBlockEntity cell)) {
            return InteractionResult.PASS;
        }
        MenuProvider provider = new SimpleMenuProvider(
            (id, inventory, p) -> new NihilityEnergyMenu(id, inventory, cell),
            Component.translatable("container.templenihility.nihility_energy_cell"));
        player.openMenu(provider);
        return InteractionResult.SUCCESS;
    }
}
