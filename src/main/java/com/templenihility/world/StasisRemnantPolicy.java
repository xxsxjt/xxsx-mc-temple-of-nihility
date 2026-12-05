package com.templenihility.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure deterministic spatial geometry for Wilderness Stasis Remnants ("野外静滞残柱").
 *
 * <p>Produces a terrain-blended cold-stone monolith cleaved cleanly along an oblique
 * diagonal shear plane, with an embedded active Stasis Anchor and permanently
 * frozen stone debris hovering above the cut.
 */
public final class StasisRemnantPolicy {

    public static final int BASE_RADIUS = 3;
    public static final int MAX_PILLAR_HEIGHT = 8;

    public record DebrisOffset(int dx, int dy, int dz, boolean cracked) {
    }

    private StasisRemnantPolicy() {
    }

    /**
     * Oblique shear plane height Y(dx, dz) slicing through the central monolith.
     * Blocks strictly above this plane are cleanly sheared away by Void excision.
     */
    public static double shearPlaneY(int dx, int dz) {
        return 4.6 + dx * 0.85 - dz * 0.45;
    }

    public static boolean isShearedAway(int dx, int dy, int dz) {
        return dy > shearPlaneY(dx, dz);
    }

    /**
     * Returns true for the exact exposed top layer immediately beneath the oblique spatial cut,
     * allowing a pale alabaster-quartz cleavage lip that silhouettes cleanly from afar.
     */
    public static boolean isOnCleavageLip(int dx, int dy, int dz) {
        return !isShearedAway(dx, dy, dz) && isShearedAway(dx, dy + 1, dz);
    }

    /**
     * Tapered organic mound radius at depth below ground so the remnant blends smoothly
     * into hillsides without boxy flat pads.
     */
    public static boolean isWithinFoundationSkirt(int dx, int dz, int depthBelowOrigin) {
        if (depthBelowOrigin < 0 || depthBelowOrigin > 4) {
            return false;
        }
        double radius = BASE_RADIUS - depthBelowOrigin * 0.25;
        return dx * dx + dz * dz <= radius * radius + 0.35;
    }

    /**
     * Deterministic hovering debris blocks suspended in timeless Void space above the oblique cut.
     */
    public static List<DebrisOffset> floatingDebrisOffsets() {
        List<DebrisOffset> list = new ArrayList<>();
        list.add(new DebrisOffset(0, 6, 0, false));
        list.add(new DebrisOffset(1, 7, -1, true));
        list.add(new DebrisOffset(-1, 6, 1, true));
        list.add(new DebrisOffset(2, 8, 0, false));
        list.add(new DebrisOffset(0, 8, -1, true));
        list.add(new DebrisOffset(-2, 5, 0, true));
        list.add(new DebrisOffset(1, 6, 2, false));
        return list;
    }
}
