package com.templenihility.world;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StasisRemnantPolicyTest {

    @Test
    void obliqueShearPlaneCutsCleanlyAndFloatingDebrisHoverAboveCut() {
        assertFalse(StasisRemnantPolicy.isShearedAway(0, 4, 0));
        assertTrue(StasisRemnantPolicy.isShearedAway(0, 6, 0));
        assertTrue(StasisRemnantPolicy.shearPlaneY(1, 0) > StasisRemnantPolicy.shearPlaneY(-1, 0));
        var debris = StasisRemnantPolicy.floatingDebrisOffsets();
        assertTrue(debris.size() >= 6);
        for (var d : debris) {
            assertTrue(d.dy() >= 5, "Floating debris must hover well above the pedestal");
        }
    }

    @Test
    void foundationSkirtTapersSmoothly() {
        assertTrue(StasisRemnantPolicy.isWithinFoundationSkirt(0, 0, 0));
        assertTrue(StasisRemnantPolicy.isWithinFoundationSkirt(3, 0, 0));
        assertFalse(StasisRemnantPolicy.isWithinFoundationSkirt(3, 0, 4));
        assertFalse(StasisRemnantPolicy.isWithinFoundationSkirt(0, 0, -1));
    }

    @Test
    void cleavageLipHighlightsExactExposedDiagonalEdge() {
        assertTrue(StasisRemnantPolicy.isOnCleavageLip(0, 4, 0));
        assertFalse(StasisRemnantPolicy.isOnCleavageLip(0, 3, 0));
        assertFalse(StasisRemnantPolicy.isOnCleavageLip(0, 5, 0));
    }
}
