package com.templenihility.storage;

import com.templenihility.blockentity.NihilityVaultBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Exposes an entire connected Void Vault network through NeoForge's transactional
 * {@link ResourceHandler} capability so AE2 Storage Bus, Refined Storage External Storage,
 * hoppers/pipes, Jade/WTHIT, and Easy Autocrafting seamlessly read, insert, and extract
 * across every linked vault block with full simulation & rollback semantics.
 *
 * <p>Uses a per-tick topology-cached compact virtual slot view (all occupied slots across the
 * connected multiblock plus up to {@value VaultSlotViewPolicy#MAX_EXPOSED_EMPTY_SLOTS} free
 * insertion slots) so inspection mods like Jade display the full unified multiblock contents
 * instantaneously without iterating thousands of empty slots or re-running BFS per slot.
 */
public final class NihilityVaultItemHandler implements ResourceHandler<ItemResource> {
    private final NihilityVaultBlockEntity originVault;
    private long cachedGameTime = Long.MIN_VALUE;
    private long cachedTopologyVersion = Long.MIN_VALUE;
    private long mutationCounter = 0L;
    private long cachedMutationCounter = Long.MIN_VALUE;
    private List<NihilityVaultBlockEntity> cachedVaults = List.of();
    private List<SlotRef> cachedVirtualSlots = List.of();

    public NihilityVaultItemHandler(NihilityVaultBlockEntity originVault) {
        this.originVault = Objects.requireNonNull(originVault, "originVault");
    }

    private void ensureCacheFresh() {
        if (originVault.isRemoved()) {
            cachedVaults = List.of();
            cachedVirtualSlots = List.of();
            return;
        }
        long topology = NihilityVaultNetwork.topologyVersion();
        long now = originVault.getLevel() instanceof ServerLevel sl ? sl.getGameTime() : Long.MIN_VALUE + 1L;
        if (cachedGameTime == now
            && cachedTopologyVersion == topology
            && cachedMutationCounter == mutationCounter) {
            return;
        }
        if (cachedGameTime != now || cachedTopologyVersion != topology) {
            if (originVault.getLevel() instanceof ServerLevel serverLevel) {
                cachedVaults = NihilityVaultNetwork.scanForAutomation(serverLevel, originVault.getBlockPos());
            } else {
                cachedVaults = originVault.isBossLocked() ? List.of() : List.of(originVault);
            }
            cachedGameTime = now;
            cachedTopologyVersion = topology;
        }
        List<SlotRef> occupied = new ArrayList<>();
        List<SlotRef> freeTail = new ArrayList<>(VaultSlotViewPolicy.MAX_EXPOSED_EMPTY_SLOTS);
        for (NihilityVaultBlockEntity vault : cachedVaults) {
            if (vault.isRemoved()) {
                continue;
            }
            NonNullList<ItemStack> items = vault.getItems();
            for (int i = 0; i < items.size(); i++) {
                if (!items.get(i).isEmpty()) {
                    occupied.add(new SlotRef(vault, i));
                } else if (freeTail.size() < VaultSlotViewPolicy.MAX_EXPOSED_EMPTY_SLOTS) {
                    freeTail.add(new SlotRef(vault, i));
                }
            }
        }
        occupied.addAll(freeTail);
        cachedVirtualSlots = occupied;
        cachedMutationCounter = mutationCounter;
    }

    private List<NihilityVaultBlockEntity> resolveVaults() {
        ensureCacheFresh();
        return cachedVaults;
    }

    private record SlotRef(NihilityVaultBlockEntity vault, int localIndex) {
        ItemStack get() {
            return vault.getItems().get(localIndex);
        }

        void set(ItemStack stack) {
            vault.getItems().set(localIndex, stack);
        }
    }

    private SlotRef resolveSlot(int virtualIndex) {
        ensureCacheFresh();
        if (virtualIndex < 0 || virtualIndex >= cachedVirtualSlots.size()) {
            return null;
        }
        return cachedVirtualSlots.get(virtualIndex);
    }

    @Override
    public int size() {
        ensureCacheFresh();
        return cachedVirtualSlots.size();
    }

    @Override
    public ItemResource getResource(int index) {
        SlotRef ref = resolveSlot(index);
        if (ref == null) {
            return ItemResource.EMPTY;
        }
        ItemStack stack = ref.get();
        return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
    }

    @Override
    public long getAmountAsLong(int index) {
        SlotRef ref = resolveSlot(index);
        return ref == null ? 0L : ref.get().getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        if (resource == null || resource.isEmpty()) {
            return 64L;
        }
        return Math.min(64L, resource.getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return resolveSlot(index) != null && resource != null && !resource.isEmpty();
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource == null || resource.isEmpty()) {
            return 0;
        }
        SlotRef ref = resolveSlot(index);
        if (ref == null) {
            return 0;
        }
        ItemStack existing = ref.get();
        int cap = (int) getCapacityAsLong(index, resource);
        if (existing.isEmpty()) {
            int inserted = Math.min(amount, cap);
            if (inserted <= 0) {
                return 0;
            }
            recordSnapshot(ref, transaction);
            ref.set(resource.toStack(inserted));
            return inserted;
        }
        if (!resource.matches(existing)) {
            return 0;
        }
        int space = cap - existing.getCount();
        if (space <= 0) {
            return 0;
        }
        int inserted = Math.min(amount, space);
        recordSnapshot(ref, transaction);
        ItemStack updated = existing.copy();
        updated.grow(inserted);
        ref.set(updated);
        return inserted;
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource == null || resource.isEmpty()) {
            return 0;
        }
        List<NihilityVaultBlockEntity> vaults = resolveVaults();
        int cap = Math.min(64, resource.getMaxStackSize());
        int remaining = amount;

        for (NihilityVaultBlockEntity vault : vaults) {
            NonNullList<ItemStack> items = vault.getItems();
            for (int i = 0; i < items.size() && remaining > 0; i++) {
                ItemStack existing = items.get(i);
                if (!existing.isEmpty() && resource.matches(existing) && existing.getCount() < cap) {
                    int add = Math.min(remaining, cap - existing.getCount());
                    SlotRef ref = new SlotRef(vault, i);
                    recordSnapshot(ref, transaction);
                    ItemStack updated = existing.copy();
                    updated.grow(add);
                    ref.set(updated);
                    remaining -= add;
                }
            }
        }

        for (NihilityVaultBlockEntity vault : vaults) {
            NonNullList<ItemStack> items = vault.getItems();
            for (int i = 0; i < items.size() && remaining > 0; i++) {
                if (items.get(i).isEmpty()) {
                    int add = Math.min(remaining, cap);
                    SlotRef ref = new SlotRef(vault, i);
                    recordSnapshot(ref, transaction);
                    ref.set(resource.toStack(add));
                    remaining -= add;
                }
            }
        }

        return amount - remaining;
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource == null || resource.isEmpty()) {
            return 0;
        }
        SlotRef ref = resolveSlot(index);
        if (ref == null) {
            return 0;
        }
        ItemStack existing = ref.get();
        if (existing.isEmpty() || !resource.matches(existing)) {
            return 0;
        }
        int extracted = Math.min(amount, existing.getCount());
        if (extracted <= 0) {
            return 0;
        }
        recordSnapshot(ref, transaction);
        if (extracted >= existing.getCount()) {
            ref.set(ItemStack.EMPTY);
        } else {
            ItemStack updated = existing.copy();
            updated.shrink(extracted);
            ref.set(updated);
        }
        return extracted;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource == null || resource.isEmpty()) {
            return 0;
        }
        List<NihilityVaultBlockEntity> vaults = resolveVaults();
        int remaining = amount;
        for (NihilityVaultBlockEntity vault : vaults) {
            NonNullList<ItemStack> items = vault.getItems();
            for (int i = 0; i < items.size() && remaining > 0; i++) {
                ItemStack existing = items.get(i);
                if (!existing.isEmpty() && resource.matches(existing)) {
                    int take = Math.min(remaining, existing.getCount());
                    SlotRef ref = new SlotRef(vault, i);
                    recordSnapshot(ref, transaction);
                    if (take >= existing.getCount()) {
                        ref.set(ItemStack.EMPTY);
                    } else {
                        ItemStack updated = existing.copy();
                        updated.shrink(take);
                        ref.set(updated);
                    }
                    remaining -= take;
                }
            }
        }
        return amount - remaining;
    }

    private void recordSnapshot(SlotRef ref, TransactionContext transaction) {
        new SlotSnapshotJournal(ref).updateSnapshots(transaction);
    }

    private final class SlotSnapshotJournal extends SnapshotJournal<ItemStack> {
        private final SlotRef ref;

        private SlotSnapshotJournal(SlotRef ref) {
            this.ref = ref;
        }

        @Override
        protected ItemStack createSnapshot() {
            return ref.get().copy();
        }

        @Override
        protected void revertToSnapshot(ItemStack snapshot) {
            ref.set(snapshot.copy());
        }

        @Override
        protected void onRootCommit(ItemStack originalState) {
            mutationCounter++;
            ref.vault().setChanged();
        }
    }
}
