package com.templenihility.world;

import java.util.List;

/**
 * Pure deterministic geometry policy for the "Spatial Cleavage + Frozen Debris"
 * architectural signature on generated Temples and Temple Complexes:
 *
 * <ul>
 *   <li>Carves a razor-clean oblique geometric corner slice out of the upper outer roof/wall
 *       (strictly at y >= cutBaseY, never touching floor chests, altars, or wild vaults).</li>
 *   <li>Suspends cleaved cold-stone/brick/basalt fragments permanently mid-air along the
 *       outward normal of the spatial shear plane.</li>
 *   <li>Places an embedded active Stasis Anchor on the sheared rim so approaching players
 *       automatically awaken a 3D Refractive Spatial Distortion Dome around the cleaved corner.</li>
 * </ul>
 */
public final class TempleCleavagePolicy {
    public static final int CUT_SPAN = 5;
    public static final int CUT_MAX_HEIGHT_OFFSET = 9;

    public record FragmentOffset(int dx, int dy, int dz, boolean basalt) {
    }

    private static final List<FragmentOffset> SUSPENDED_FRAGMENTS = List.of(
        new FragmentOffset(1, 2, -1, false),
        new FragmentOffset(2, 3, -1, true),
        new FragmentOffset(1, 4, -2, false),
        new FragmentOffset(3, 4, -2, true),
        new FragmentOffset(2, 5, -3, false),
        new FragmentOffset(0, 5, -2, true),
        new FragmentOffset(3, 6, -1, false),
        new FragmentOffset(1, 6, -3, true),
        new FragmentOffset(2, 7, -2, false)
    );

    private TempleCleavagePolicy() {
    }

    /**
     * Returns true when local voxel (lx, ly, lz) lies on the removed side of the oblique
     * spatial cleavage plane anchored near (cornerX, cutBaseY, cornerZ) opening toward (+X, +Y, -Z).
     */
    public static boolean isWithinCleavageCut(int lx, int ly, int lz, int cornerX, int cornerZ, int cutBaseY) {
        if (ly < cutBaseY || ly > cutBaseY + CUT_MAX_HEIGHT_OFFSET) {
            return false;
        }
        // Inward offsets from the outer (+X, -Z) corner: 0 at outer corner, positive moving inward
        int inX = cornerX - lx;
        int inZ = lz - cornerZ;
        if (inX < -1 || inX > CUT_SPAN || inZ < -1 || inZ > CUT_SPAN) {
            return false;
        }
        int upY = ly - cutBaseY;
        // Oblique spatial plane: higher elevation cleaves deeper into the corner roof/wall
        return (inX + inZ) <= (upY + 1);
    }

    /**
     * Returns the embedded Stasis Anchor local coordinates resting cleanly on the lower rim
     * of the cleaved plane so it never hovers disconnected and stays clearly visible.
     */
    public static int[] anchorLocalPos(int cornerX, int cornerZ, int cutBaseY) {
        return new int[] { cornerX - 2, cutBaseY + 1, cornerZ + 2 };
    }

    /**
     * Returns deterministic floating debris offsets relative to (cornerX, cutBaseY, cornerZ)
     * frozen permanently along the (+X, +Y, -Z) outward cleavage vector.
     */
    public static List<FragmentOffset> suspendedFragments() {
        return SUSPENDED_FRAGMENTS;
    }
}
