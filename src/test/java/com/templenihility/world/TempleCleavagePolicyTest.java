package com.templenihility.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TempleCleavagePolicyTest {

    @Test
    void cleavageCutNeverTouchesLowerFloorOrChests() {
        for (int lx = -8; lx <= 10; lx++) {
            for (int lz = -10; lz <= 8; lz++) {
                for (int ly = 0; ly <= 3; ly++) {
                    assertFalse(
                        TempleCleavagePolicy.isWithinCleavageCut(lx, ly, lz, 8, -8, 4),
                        "Floor/chest layer y=" + ly + " must never be carved by spatial cleavage"
                    );
                }
            }
        }
    }

    @Test
    void cleavageCarvesCleanObliqueCornerOpeningUpward() {
        assertTrue(TempleCleavagePolicy.isWithinCleavageCut(8, 4, -8, 8, -8, 4));
        assertTrue(TempleCleavagePolicy.isWithinCleavageCut(7, 6, -7, 8, -8, 4));
        assertTrue(TempleCleavagePolicy.isWithinCleavageCut(5, 9, -5, 8, -8, 4));
        // Deep interior well away from the corner stays intact
        assertFalse(TempleCleavagePolicy.isWithinCleavageCut(0, 6, 0, 8, -8, 4));
        assertFalse(TempleCleavagePolicy.isWithinCleavageCut(4, 4, -4, 8, -8, 4));
    }

    @Test
    void suspendedFragmentsAndAnchorAreValidAndNonOverlapping() {
        int[] anchor = TempleCleavagePolicy.anchorLocalPos(8, -8, 4);
        assertEquals(6, anchor[0]);
        assertEquals(5, anchor[1]);
        assertEquals(-6, anchor[2]);

        var frags = TempleCleavagePolicy.suspendedFragments();
        assertTrue(frags.size() >= 8);
        for (var f : frags) {
            int fx = 8 + f.dx();
            int fy = 4 + f.dy();
            int fz = -8 + f.dz();
            assertTrue(fy >= 6, "Suspended debris must float cleanly above cutBaseY");
            assertFalse(fx == anchor[0] && fy == anchor[1] && fz == anchor[2],
                "Floating fragment must not overwrite embedded Stasis Anchor");
        }
    }
}
