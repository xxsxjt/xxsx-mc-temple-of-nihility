package com.templenihility.blockentity;

import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.block.NihilityEnergyPrismBlock;
import com.templenihility.energy.VoidEnergyBlockHandler;
import com.templenihility.energy.VoidEnergyStation;
import com.templenihility.energy.VoidEnergyUiPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModBlockEntities;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

public class NihilityEnergyPrismBlockEntity extends BlockEntity implements VoidEnergyStation {
    public static final int MAX_BUFFER = 1_200;
    public static final int MAX_TRANSFER = 128;
    private static final int ENERGY_PER_OPEN_FACE = 2;
    private static final int CELL_TRANSFER_PER_SECOND = 32;
    private static final int PLAYER_CHARGE_PER_SECOND = 2;
    private static final double PLAYER_CHARGE_RANGE = 8.0;

    private final VoidEnergyBlockHandler energyHandler = new VoidEnergyBlockHandler(
        this::getEnergy,
        this::setEnergyDirect,
        () -> MAX_BUFFER,
        MAX_TRANSFER,
        MAX_TRANSFER,
        this::onEnergyMutated);

    private int energy;
    private boolean autoCharge = true;

    public NihilityEnergyPrismBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NIHILITY_ENERGY_PRISM.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NihilityEnergyPrismBlockEntity prism) {
        if (level.isClientSide() || level.getGameTime() % 20 != 0) {
            return;
        }
        int before = prism.energy;
        int generation = prism.getGenerationPerSecond(level, pos);
        prism.energy = Math.min(MAX_BUFFER, prism.energy + generation);
        prism.pushToAdjacentCells(level, pos);
        if (prism.autoCharge) {
            prism.chargeNearbyPlayers(level, pos);
        }
        if (prism.energy != before) {
            prism.onEnergyMutated();
        } else {
            prism.syncBlockState(level, pos, state);
        }
        if (generation > 0 && level instanceof ServerLevel serverLevel && level.getGameTime() % 40 == 0) {
            NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_STASIS_LOCK_BOX,
                pos.getX() + 0.5, pos.getY() + 1.08, pos.getZ() + 0.5,
                pos.getX() + 0.5, pos.getY() + 1.08, pos.getZ() + 0.5, 0.72F, 18, (byte) 0);
            level.playSound(null, pos, ModSounds.PRISM_PULSE.get(), SoundSource.BLOCKS, 0.22F, 1.05F);
        }
    }

    @Override
    public int getEnergy() {
        return energy;
    }

    @Override
    public int getMaxEnergy() {
        return MAX_BUFFER;
    }

    @Override
    public int addEnergy(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = energy;
        energy = Math.min(MAX_BUFFER, energy + amount);
        int accepted = energy - before;
        if (accepted > 0) {
            onEnergyMutated();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int extracted = Math.min(amount, energy);
        energy -= extracted;
        if (extracted > 0) {
            onEnergyMutated();
        }
        return extracted;
    }

    public EnergyHandler getEnergyHandler() {
        return energyHandler;
    }

    @Override
    public boolean isPrism() {
        return true;
    }

    @Override
    public int getOpenFaceCount() {
        return level == null ? 0 : getOpenFaceCount(level, worldPosition);
    }

    @Override
    public int getGenerationPerSecond() {
        return level == null ? 0 : getGenerationPerSecond(level, worldPosition);
    }

    @Override
    public boolean isAutoChargeEnabled() {
        return autoCharge;
    }

    @Override
    public void toggleAutoCharge() {
        autoCharge = !autoCharge;
        syncToClient();
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    public int getOpenFaceCount(Level level, BlockPos pos) {
        int openFaces = 0;
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).isAir()) {
                openFaces++;
            }
        }
        return openFaces;
    }

    public int getGenerationPerSecond(Level level, BlockPos pos) {
        return getOpenFaceCount(level, pos) * ENERGY_PER_OPEN_FACE;
    }

    private void pushToAdjacentCells(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (energy <= 0) {
                return;
            }
            if (level.getBlockEntity(pos.relative(direction)) instanceof NihilityEnergyCellBlockEntity cell) {
                int accepted = cell.addEnergy(Math.min(CELL_TRANSFER_PER_SECOND, energy));
                energy -= accepted;
            }
        }
    }

    private void chargeNearbyPlayers(Level level, BlockPos pos) {
        for (Player player : level.players()) {
            if (energy <= 0) {
                return;
            }
            if (!VoidPower.canStore(player)
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                    > PLAYER_CHARGE_RANGE * PLAYER_CHARGE_RANGE) {
                continue;
            }
            int playerBefore = VoidPower.get(player);
            int playerAfter = VoidPower.add(player, Math.min(PLAYER_CHARGE_PER_SECOND, energy));
            energy -= Math.max(0, playerAfter - playerBefore);
        }
    }

    private void setEnergyDirect(int amount) {
        energy = Math.max(0, Math.min(MAX_BUFFER, amount));
    }

    private void onEnergyMutated() {
        if (level != null && !level.isClientSide()) {
            syncBlockState(level, worldPosition, getBlockState());
        }
        syncToClient();
    }

    private void syncToClient() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncBlockState(Level level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(NihilityEnergyPrismBlock.CHARGE_LEVEL)) {
            return;
        }
        int target = VoidEnergyUiPolicy.chargeLevelFor(energy, MAX_BUFFER);
        if (state.getValue(NihilityEnergyPrismBlock.CHARGE_LEVEL) != target) {
            level.setBlock(pos, state.setValue(NihilityEnergyPrismBlock.CHARGE_LEVEL, target), 3);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setEnergyDirect(input.getIntOr("VoidEnergy", 0));
        autoCharge = input.getBooleanOr("AutoCharge", true);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("VoidEnergy", energy);
        output.putBoolean("AutoCharge", autoCharge);
    }
}
