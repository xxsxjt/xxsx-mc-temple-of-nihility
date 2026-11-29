package com.templenihility.item;

public final class StarCompassPolicy {
    public static final int SEARCH_RADIUS_CHUNKS = 100;
    public static final int COOLDOWN_FOUND_TICKS = 100;
    public static final int COOLDOWN_NOT_FOUND_TICKS = 40;
    public static final int ARRIVED_DISTANCE_BLOCKS = 24;
    public static final int NEAR_DISTANCE_BLOCKS = 96;

    private StarCompassPolicy() {
    }

    public enum CompassDirection {
        NORTH("n"),
        NORTH_EAST("ne"),
        EAST("e"),
        SOUTH_EAST("se"),
        SOUTH("s"),
        SOUTH_WEST("sw"),
        WEST("w"),
        NORTH_WEST("nw");

        private final String suffix;

        CompassDirection(String suffix) {
            this.suffix = suffix;
        }

        public String getTranslationKey() {
            return "direction.templenihility." + suffix;
        }
    }

    public enum ProximityBand {
        ARRIVED,
        NEAR,
        DISTANT
    }

    public record BearingResult(CompassDirection direction, int horizontalDistance, ProximityBand band,
                                double unitDx, double unitDz) {
    }

    public static BearingResult resolveBearing(int fromX, int fromZ, int toX, int toZ) {
        int dx = toX - fromX;
        int dz = toZ - fromZ;
        double exactDistance = Math.hypot(dx, dz);
        int distance = (int) Math.round(exactDistance);
        double unitDx = exactDistance == 0.0 ? 0.0 : dx / exactDistance;
        double unitDz = exactDistance == 0.0 ? 0.0 : dz / exactDistance;

        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0.0) {
            angle += 360.0;
        }
        int directionIndex = (int) Math.floor((angle + 22.5) / 45.0) % CompassDirection.values().length;
        CompassDirection direction = CompassDirection.values()[directionIndex];

        ProximityBand band = distance <= ARRIVED_DISTANCE_BLOCKS
            ? ProximityBand.ARRIVED
            : distance <= NEAR_DISTANCE_BLOCKS ? ProximityBand.NEAR : ProximityBand.DISTANT;

        return new BearingResult(direction, distance, band, unitDx, unitDz);
    }

    public static double[][] sampleTrailOffsets(double unitDx, double unitDz, int steps,
                                                 double startDist, double stepDist) {
        double[][] offsets = new double[Math.max(0, steps)][3];
        for (int i = 0; i < offsets.length; i++) {
            double distance = startDist + i * stepDist;
            offsets[i][0] = unitDx * distance;
            offsets[i][1] = 0.25 + 0.08 * i;
            offsets[i][2] = unitDz * distance;
        }
        return offsets;
    }
}
