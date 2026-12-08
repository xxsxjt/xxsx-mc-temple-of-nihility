package com.templenihility.menu;

import com.templenihility.energy.VoidEnergyStation;
import com.templenihility.energy.VoidEnergyUiPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class NihilityEnergyMenu extends AbstractContainerMenu {
    public static final int BUTTON_ABSORB_TO_PLAYER = 0;
    public static final int BUTTON_STORE_FROM_PLAYER = 1;
    public static final int BUTTON_TOGGLE_AUTO_CHARGE = 2;

    private final VoidEnergyStation station;
    private final Player player;
    private final Level level;
    private final int[] data = new int[8];
    private long lastSyncTick = Long.MIN_VALUE;

    public NihilityEnergyMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, (VoidEnergyStation) null);
    }

    public NihilityEnergyMenu(int id, Inventory inventory, VoidEnergyStation station) {
        super(ModMenus.NIHILITY_ENERGY.get(), id);
        this.station = station;
        this.player = inventory.player;
        this.level = inventory.player.level();
        refreshData();
        for (int i = 0; i < data.length; i++) {
            addDataSlot(DataSlot.shared(data, i));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (station == null) {
            return false;
        }
        if (buttonId == BUTTON_ABSORB_TO_PLAYER) {
            int transferable = VoidEnergyUiPolicy.computeExtractToPlayer(
                station.getEnergy(), VoidPower.get(player), VoidPower.getMax(player), VoidEnergyUiPolicy.TRANSFER_STEP);
            if (transferable <= 0) {
                return false;
            }
            int extracted = station.extractEnergy(transferable);
            if (extracted > 0) {
                int before = VoidPower.get(player);
                int after = VoidPower.add(player, extracted);
                int unused = extracted - Math.max(0, after - before);
                if (unused > 0) {
                    station.addEnergy(unused);
                }
                level.playSound(null, station.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, 0.55F, 1.25F);
                refreshData();
                broadcastChanges();
                return true;
            }
            return false;
        }
        if (buttonId == BUTTON_STORE_FROM_PLAYER) {
            int transferable = VoidEnergyUiPolicy.computeDepositFromPlayer(
                station.getEnergy(), station.getMaxEnergy(), VoidPower.get(player), VoidEnergyUiPolicy.TRANSFER_STEP);
            if (transferable <= 0 || !VoidPower.tryConsume(player, transferable)) {
                return false;
            }
            int accepted = station.addEnergy(transferable);
            int refund = transferable - accepted;
            if (refund > 0) {
                VoidPower.add(player, refund);
            }
            if (accepted > 0) {
                level.playSound(null, station.getBlockPos(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.BLOCKS, 0.55F, 0.90F);
                refreshData();
                broadcastChanges();
                return true;
            }
            return false;
        }
        if (buttonId == BUTTON_TOGGLE_AUTO_CHARGE) {
            station.toggleAutoCharge();
            level.playSound(null, station.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(),
                SoundSource.BLOCKS, 0.45F, station.isAutoChargeEnabled() ? 1.15F : 0.85F);
            refreshData();
            broadcastChanges();
            return true;
        }
        return false;
    }

    @Override
    public void broadcastChanges() {
        long tick = level.getGameTime();
        if (station != null && (tick - lastSyncTick >= 5L || tick < lastSyncTick)) {
            lastSyncTick = tick;
            refreshData();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return station == null || station.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public int getEnergy() {
        return data[0];
    }

    public int getMaxEnergy() {
        return Math.max(1, data[1]);
    }

    public boolean isPrism() {
        return data[2] != 0;
    }

    public int getOpenFaces() {
        return data[3];
    }

    public int getGenerationPerSecond() {
        return data[4];
    }

    public boolean isAutoChargeEnabled() {
        return data[5] != 0;
    }

    public int getPlayerVoidPower() {
        return data[6];
    }

    public int getPlayerMaxVoidPower() {
        return Math.max(1, data[7]);
    }

    private void refreshData() {
        if (station == null) {
            return;
        }
        data[0] = station.getEnergy();
        data[1] = station.getMaxEnergy();
        data[2] = station.isPrism() ? 1 : 0;
        data[3] = station.getOpenFaceCount();
        data[4] = station.getGenerationPerSecond();
        data[5] = station.isAutoChargeEnabled() ? 1 : 0;
        data[6] = VoidPower.get(player);
        data[7] = VoidPower.getMax(player);
    }
}
