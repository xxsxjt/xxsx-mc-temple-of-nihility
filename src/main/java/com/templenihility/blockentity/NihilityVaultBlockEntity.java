package com.templenihility.blockentity;

import com.templenihility.TempleNihilityMod;
import com.templenihility.block.NihilityVaultBlock;
import com.templenihility.init.ModBlockEntities;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.storage.NihilityVaultNetwork;
import com.templenihility.storage.VaultGuardianRegistry;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class NihilityVaultBlockEntity extends BlockEntity {
    public static final int SLOTS_PER_VAULT = 27 * 9;
    public static final int MAX_CAPACITY_UPGRADES = 3;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS_PER_VAULT, ItemStack.EMPTY);
    private boolean chunkLoaded;
    private boolean breakProtected = true;
    private int capacityUpgrades;
    private UUID owner;
    private boolean legacyVanillaChunkTicket;
    private @Nullable UUID guardianUuid;
    private String guardianNameKey = "";
    private @Nullable BlockPos guardianAnchorPos;
    private @Nullable Identifier wildLootTable;
    private long wildLootSeed;
    private boolean wildLootGenerated;

    public NihilityVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NIHILITY_VAULT.get(), pos, state);
    }

    public void bindWildGuardian(UUID guardianUuid, String guardianNameKey, BlockPos guardianAnchorPos,
                                 Identifier wildLootTable, long wildLootSeed) {
        this.guardianUuid = Objects.requireNonNull(guardianUuid);
        this.guardianNameKey = Objects.requireNonNull(guardianNameKey);
        this.guardianAnchorPos = Objects.requireNonNull(guardianAnchorPos).immutable();
        this.wildLootTable = Objects.requireNonNull(wildLootTable);
        this.wildLootSeed = wildLootSeed;
        this.wildLootGenerated = false;
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            NihilityVaultBlock.refreshConnections(serverLevel, worldPosition);
        }
    }

    public boolean isBossLocked() {
        return guardianUuid != null;
    }

    public boolean hasPendingWildLoot() {
        return wildLootTable != null && !wildLootGenerated;
    }

    public @Nullable UUID getGuardianUuid() {
        return guardianUuid;
    }

    public String getGuardianNameKey() {
        return guardianNameKey;
    }

    public boolean tryUnlockIfGuardianDefeated(ServerLevel level) {
        if (guardianUuid == null) {
            return false;
        }
        Entity guardian = level.getEntity(guardianUuid);
        boolean defeated = VaultGuardianRegistry.isDefeated(level, guardianUuid)
            || (guardian != null && !guardian.isAlive());
        // Never load the anchor chunk merely to check for a missing guardian.
        if (!defeated && guardian == null && guardianAnchorPos != null
            && level.getChunkSource().getChunkNow(guardianAnchorPos.getX() >> 4, guardianAnchorPos.getZ() >> 4) != null) {
            Vec3 anchor = Vec3.atCenterOf(guardianAnchorPos);
            defeated = level.getEntitiesOfClass(NihilityCreature.class,
                new AABB(guardianAnchorPos).inflate(32.0),
                creature -> creature.isAlive() && creature.getTier() >= 3
                    && creature.distanceToSqr(anchor) <= 32.0 * 32.0).isEmpty();
        }
        if (!defeated) {
            return false;
        }
        guardianUuid = null;
        setChanged();
        materializeWildLoot(level);
        NihilityVaultBlock.refreshConnections(level, worldPosition);
        return true;
    }

    /** Generates once, preserving pre-existing contents and placing one rolled stack per free slot. */
    public int materializeWildLoot(ServerLevel level) {
        if (!hasPendingWildLoot()) {
            return 0;
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(
            ResourceKey.create(Registries.LOOT_TABLE, wildLootTable));
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
            .create(LootContextParamSets.CHEST);
        List<ItemStack> loot = new ArrayList<>();
        table.getRandomItems(params, wildLootSeed, loot::add);
        int placed = 0;
        int slot = 0;
        for (ItemStack stack : loot) {
            if (stack.isEmpty()) continue;
            while (slot < items.size() && !items.get(slot).isEmpty()) slot++;
            if (slot >= items.size()) {
                // Keep overflow rather than deleting rewards or overwriting player contents.
                net.minecraft.world.Containers.dropItemStack(level,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, stack);
                continue;
            }
            items.set(slot++, stack);
            placed++;
        }
        wildLootGenerated = true;
        setChanged();
        return placed;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        NihilityVaultNetwork.markContentMutated();
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    public int getCapacityUpgrades() {
        return capacityUpgrades;
    }

    public int getCapacitySlots() {
        return SLOTS_PER_VAULT * (1 + capacityUpgrades);
    }

    public boolean addCapacityUpgrade() {
        if (capacityUpgrades >= MAX_CAPACITY_UPGRADES) {
            return false;
        }
        capacityUpgrades++;
        resizeItems(getCapacitySlots());
        NihilityVaultNetwork.invalidateTopology();
        setChanged();
        return true;
    }

    public Optional<UUID> getOwner() {
        return Optional.ofNullable(owner);
    }

    public boolean claimOwner(UUID newOwner) {
        if (owner != null) {
            return false;
        }
        owner = newOwner;
        NihilityVaultNetwork.invalidateTopology();
        setChanged();
        return true;
    }

    public boolean isChunkLoaded() {
        return chunkLoaded;
    }

    public void setChunkLoaded(boolean chunkLoaded) {
        this.chunkLoaded = chunkLoaded;
        syncForcedChunk();
        setChanged();
    }

    public boolean isBreakProtected() {
        return breakProtected;
    }

    public void setBreakProtected(boolean breakProtected) {
        this.breakProtected = breakProtected;
        setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        capacityUpgrades = Math.max(0, Math.min(MAX_CAPACITY_UPGRADES, input.getIntOr("CapacityUpgrades", 0)));
        items = NonNullList.withSize(getCapacitySlots(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        chunkLoaded = input.getBooleanOr("ChunkLoaded", false);
        breakProtected = input.getBooleanOr("BreakProtected", true);
        legacyVanillaChunkTicket = chunkLoaded && input.getIntOr("ChunkTicketFormat", 1) < 2;
        guardianUuid = input.read("GuardianUuid", UUIDUtil.CODEC).orElse(null);
        guardianNameKey = input.getStringOr("GuardianNameKey", "");
        guardianAnchorPos = input.read("GuardianAnchorPos", BlockPos.CODEC).orElse(null);
        wildLootTable = Identifier.tryParse(input.getStringOr("WildLootTable", ""));
        wildLootSeed = input.getLongOr("WildLootSeed", 0L);
        wildLootGenerated = input.getBooleanOr("WildLootGenerated", false);
        String ownerText = input.getStringOr("Owner", "");
        try {
            owner = ownerText.isEmpty() ? null : UUID.fromString(ownerText);
        } catch (IllegalArgumentException ignored) {
            owner = null;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putBoolean("ChunkLoaded", chunkLoaded);
        output.putBoolean("BreakProtected", breakProtected);
        output.putInt("CapacityUpgrades", capacityUpgrades);
        output.putInt("ChunkTicketFormat", 2);
        if (guardianUuid != null) output.store("GuardianUuid", UUIDUtil.CODEC, guardianUuid);
        output.putString("GuardianNameKey", guardianNameKey);
        if (guardianAnchorPos != null) output.store("GuardianAnchorPos", BlockPos.CODEC, guardianAnchorPos);
        if (wildLootTable != null) output.putString("WildLootTable", wildLootTable.toString());
        output.putLong("WildLootSeed", wildLootSeed);
        output.putBoolean("WildLootGenerated", wildLootGenerated);
        if (owner != null) {
            output.putString("Owner", owner.toString());
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            ChunkPos chunkPos = ChunkPos.containing(worldPosition);
            if (legacyVanillaChunkTicket) {
                serverLevel.setChunkForced(chunkPos.x(), chunkPos.z(), false);
                legacyVanillaChunkTicket = false;
                setChanged();
            }
            syncForcedChunk();
            NihilityVaultBlock.refreshConnections(serverLevel, worldPosition);
        }
    }

    private void resizeItems(int size) {
        if (items.size() == size) {
            return;
        }
        NonNullList<ItemStack> resized = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(items.size(), resized.size()); i++) {
            resized.set(i, items.get(i));
        }
        items = resized;
    }

    private void syncForcedChunk() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ChunkPos chunkPos = ChunkPos.containing(worldPosition);
        TempleNihilityMod.VAULT_CHUNK_TICKETS.forceChunk(
            serverLevel, worldPosition, chunkPos.x(), chunkPos.z(), chunkLoaded, false);
    }
}
