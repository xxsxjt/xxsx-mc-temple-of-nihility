package com.templenihility.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class VaultSlotViewPolicyTest {
    @Test
    void compactSlotViewCapsEmptyTailForLargeMultiblockVaults() {
        // 16 connected vaults = 3,888 real slots; with 0 items, expose only 4 insertion slots
        assertEquals(4, VaultSlotViewPolicy.computeExposedSlotCount(0, 3888));
        // With 35 occupied stacks across 16 vaults, expose 35 + 4 = 39 slots (instant Jade scan)
        assertEquals(39, VaultSlotViewPolicy.computeExposedSlotCount(35, 3888));
        // Nearly full vault (2 empty slots left) exposes exact remaining free slots
        assertEquals(243, VaultSlotViewPolicy.computeExposedSlotCount(241, 243));
        // Completely full vault exposes all occupied slots and 0 empty tail
        assertEquals(243, VaultSlotViewPolicy.computeExposedSlotCount(243, 243));
    }

    @Test
    void unownedOriginVaultAdoptsAdjacentOwnedVaultBidirectionally() {
        UUID alice = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bob = UUID.fromString("00000000-0000-0000-0000-000000000002");

        // Automation / Jade looking at a freshly placed unowned vault next to Alice's vault
        assertTrue(VaultSlotViewPolicy.canLinkVault(null, null, alice));
        assertEquals(alice, VaultSlotViewPolicy.adoptNetworkOwner(null, null, alice));
        // Once adopted as Alice, Bob's vault cannot link in
        assertFalse(VaultSlotViewPolicy.canLinkVault(alice, null, bob));
        assertTrue(VaultSlotViewPolicy.canLinkVault(alice, null, alice));
        assertTrue(VaultSlotViewPolicy.canLinkVault(alice, null, null));
        // Player Bob accessing an unowned vault cannot bridge into Alice's vault
        assertFalse(VaultSlotViewPolicy.canLinkVault(null, bob, alice));
        assertNull(VaultSlotViewPolicy.adoptNetworkOwner(null, bob, alice));
    }
}
