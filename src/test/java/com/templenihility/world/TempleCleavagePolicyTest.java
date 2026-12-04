package com.templenihility.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TempleCleavagePolicyTest {
    @Test
    void cleavageCutOnlyRemovesUpperOuterCornerAndNeverTouchesFloor() {
        assertFalse(TempleCleavagePolicy.isWithinCleavageCut(8, 3, -8, 8, -8, 4));
        assertFalse(TempleCleavagePolicy.isWithinCleavageCut(0, 6, 0, 8, -8, 4));
        assertTrue(TempleCleavagePolicy.isWithinCleavageCut(8, 4, -8, 8, -8, 4));
        assertTrue(TempleCleavagePolicy.isWithinCleavageCut(6, 7, -6, 8, -8, 4));
    }

    @Test
    void cleavageRimBordersExactDiagonalShearPlaneWithoutOverlappingCut() {
        // At upY = 0 (ly = 4): cut is inX + inZ <= 1, rim is inX + inZ == 2
        assertTrue(TempleCleavagePolicy.isOnCleavageRim(7, 4, -7, 8, -8, 4));
        assertFalse(TempleCleavagePolicy.isWithinCleavageCut(7, 4, -7, 8, -8, 4));
        assertFalse(TempleCleavagePolicy.isOnCleavageRim(8, 4, -8, 8, -8, 4));
    }

    @Test
    void suspendedFragmentsAndAnchorStayClearOfFloor() {
        int[] anchor = TempleCleavagePolicy.anchorLocalPos(8, -8, 4);
        assertArrayEquals(new int[] { 6, 5, -6 }, anchor);
        assertFalse(TempleCleavagePolicy.suspendedFragments().isEmpty());
        for (TempleCleavagePolicy.FragmentOffset off : TempleCleavagePolicy.suspendedFragments()) {
            assertTrue(off.dy() >= 2, "Floating debris must stay above cut base");
            assertNotNull(off.shape());
        }
    }
}
