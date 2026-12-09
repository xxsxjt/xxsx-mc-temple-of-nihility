package com.templenihility.storage;

import java.util.UUID;

/**
 * Pure policy helpers for Void Vault multiblock linking and compact automation/Jade slot views.
 */
public final class VaultSlotViewPolicy {
    /**
     * Maximum number of empty insertion slots appended after all occupied slots in the
     * external ResourceHandler view. Keeping this bounded prevents Jade/WTHIT/TOP from
     * paginating thousands of empty slots ("Reading items XX%") across large multiblock
     * vault networks while still letting hoppers, pipes, AE2, and RS insert freely.
     */
    public static final int MAX_EXPOSED_EMPTY_SLOTS = 4;

    private VaultSlotViewPolicy() {
    }

    /**
     * Computes the external ResourceHandler slot count for a vault network containing
     * {@code occupiedSlots} non-empty stacks and {@code totalCapacitySlots} total slots.
     */
    public static int computeExposedSlotCount(int occupiedSlots, int totalCapacitySlots) {
        int safeOccupied = Math.max(0, occupiedSlots);
        int safeTotal = Math.max(safeOccupied, totalCapacitySlots);
        int freeSlots = Math.max(0, safeTotal - safeOccupied);
        return safeOccupied + Math.min(freeSlots, MAX_EXPOSED_EMPTY_SLOTS);
    }

    /**
     * Resolves bidirectional ownership linking when BFS starts on an unowned vault adjacent
     * to an owned vault. Returns the effective network owner UUID, or {@code null} if still
     * unowned; throws nothing and returns {@code null} with {@link #canLinkVault} deciding inclusion.
     */
    public static boolean canLinkVault(UUID networkOwner, UUID accessorOwner, UUID candidateOwner) {
        if (candidateOwner == null) {
            return true;
        }
        if (networkOwner != null) {
            return candidateOwner.equals(networkOwner);
        }
        return accessorOwner == null || candidateOwner.equals(accessorOwner);
    }

    /**
     * Updates the effective network owner when an unowned scan encounters an owned neighbor.
     */
    public static UUID adoptNetworkOwner(UUID networkOwner, UUID accessorOwner, UUID candidateOwner) {
        if (networkOwner != null) {
            return networkOwner;
        }
        if (candidateOwner != null && (accessorOwner == null || candidateOwner.equals(accessorOwner))) {
            return candidateOwner;
        }
        return null;
    }
}
