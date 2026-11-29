package com.templenihility.item;

import org.junit.jupiter.api.Test;

import static com.templenihility.item.StarCompassPolicy.CompassDirection;
import static com.templenihility.item.StarCompassPolicy.ProximityBand;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StarCompassPolicyTest {
    @Test
    void resolvesAllEightCompassDirectionsUsingMinecraftAxes() {
        assertEquals(CompassDirection.NORTH, StarCompassPolicy.resolveBearing(0, 0, 0, -10).direction());
        assertEquals(CompassDirection.NORTH_EAST, StarCompassPolicy.resolveBearing(0, 0, 10, -10).direction());
        assertEquals(CompassDirection.EAST, StarCompassPolicy.resolveBearing(0, 0, 10, 0).direction());
        assertEquals(CompassDirection.SOUTH_EAST, StarCompassPolicy.resolveBearing(0, 0, 10, 10).direction());
        assertEquals(CompassDirection.SOUTH, StarCompassPolicy.resolveBearing(0, 0, 0, 10).direction());
        assertEquals(CompassDirection.SOUTH_WEST, StarCompassPolicy.resolveBearing(0, 0, -10, 10).direction());
        assertEquals(CompassDirection.WEST, StarCompassPolicy.resolveBearing(0, 0, -10, 0).direction());
        assertEquals(CompassDirection.NORTH_WEST, StarCompassPolicy.resolveBearing(0, 0, -10, -10).direction());
    }

    @Test
    void classifiesArrivedNearAndDistantDistances() {
        assertEquals(ProximityBand.ARRIVED, StarCompassPolicy.resolveBearing(0, 0, 24, 0).band());
        assertEquals(ProximityBand.NEAR, StarCompassPolicy.resolveBearing(0, 0, 25, 0).band());
        assertEquals(ProximityBand.NEAR, StarCompassPolicy.resolveBearing(0, 0, 96, 0).band());
        assertEquals(ProximityBand.DISTANT, StarCompassPolicy.resolveBearing(0, 0, 97, 0).band());
    }

    @Test
    void zeroDistanceHasSafeBearingAndUnitVector() {
        StarCompassPolicy.BearingResult result = StarCompassPolicy.resolveBearing(12, -7, 12, -7);

        assertEquals(0, result.horizontalDistance());
        assertEquals(CompassDirection.NORTH, result.direction());
        assertEquals(ProximityBand.ARRIVED, result.band());
        assertEquals(0.0, result.unitDx());
        assertEquals(0.0, result.unitDz());
    }

    @Test
    void trailOffsetsAdvanceAlongBearingAndRiseGently() {
        double[][] offsets = StarCompassPolicy.sampleTrailOffsets(0.6, 0.8, 3, 1.2, 0.75);

        assertEquals(3, offsets.length);
        assertEquals(0.72, offsets[0][0], 1.0e-9);
        assertEquals(0.25, offsets[0][1], 1.0e-9);
        assertEquals(0.96, offsets[0][2], 1.0e-9);
        assertEquals(1.62, offsets[2][0], 1.0e-9);
        assertEquals(0.41, offsets[2][1], 1.0e-9);
        assertEquals(2.16, offsets[2][2], 1.0e-9);
        assertEquals(0, StarCompassPolicy.sampleTrailOffsets(1.0, 0.0, 0, 1.2, 0.75).length);
    }
}
