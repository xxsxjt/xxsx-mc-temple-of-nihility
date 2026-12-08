package com.templenihility.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public interface VoidEnergyStation {
    int getEnergy();

    int getMaxEnergy();

    int addEnergy(int amount);

    int extractEnergy(int amount);

    boolean isPrism();

    int getOpenFaceCount();

    int getGenerationPerSecond();

    boolean isAutoChargeEnabled();

    void toggleAutoCharge();

    BlockPos getBlockPos();

    boolean stillValid(Player player);
}
