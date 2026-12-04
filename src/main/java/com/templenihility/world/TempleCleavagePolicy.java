package com.templenihility.world;

import java.util.List;

/**
 * Pure deterministic geometry policy for the "Spatial Cleavage + Frozen Debris"
 * architectural signature on generated Temples and Temple Complexes:
 *
 * <ul>
 *   <li>Carves a razor-clean oblique geometric corner slice out of the upper outer roof/wall
 *       (strictly at y >= cutBaseY, never touching floor chests, altars, or wild vaults).</li>
 *   <li>Exposes a crisp 1-voxel pale-alabaster cross-section rim along the exact diagonal
 *       shear plane so the architectural cut reads unmistakably against dark temple masonry.</li>
 *   <li>Suspends tapered architectural slabs/shards mid-air along the outward shear normal.</li>
 *   <li>Places an embedded active Stasis Anchor on the sheared rim so approaching players
 *       automatically awaken a 3D Refractive Spatial Distortion Dome around the cleaved corner.</li>
 * </ul>
 */
public final class TempleCleavagePolicy {
    public static final int CUT_SPAN = 5;
    public static final int CUT_MAX_HEIGHT_OFFSET = 9;

    public enum FragmentShape {
        SHEARED_BRICK,
        DARK_SLAB_TOP,
        ALABASTER_SLAB,
        TRAILING_PILLAR
    }

    public record FragmentOffset(int dx, int dy, int dz, FragmentShape shape) {
    }

    /**
     * Sculpted, tapered floating debris cluster drifting along (+X, +Y, -Z) outward normal
     * from the oblique cut plane — avoids noisy bulky cubes while preserving clear silhouette.
     */
    private static final List<FragmentOffset> SUSPENDED_FRAGMENTS = List.of(
        new FragmentOffset(0, 3, -1, FragmentShape.ALABASTER_SLAB),
        new FragmentOffset(1, 4, -1, FragmentShape.SHEARED_BRICK),
        new FragmentOffset(2, 4, -2, FragmentShape.DARK_SLAB_TOP),
        new FragmentOffset(1, 5, -2, FragmentShape.DARK_SLAB_TOP),
        new FragmentOffset(2, 6, -2, FragmentShape.ALABASTER_SLAB),
        new FragmentOffset(3, 7, -3, FragmentShape.TRAILING_PILLAR)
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
        int inX = cornerX - lx;
        int inZ = lz - cornerZ;
        if (inX < -1 || inX > CUT_SPAN || inZ < -1 || inZ > CUT_SPAN) {
            return false;
        }
        int upY = ly - cutBaseY;
        return (inX + inZ) <= (upY + 1);
    }

    /**
     * Returns true when local voxel (lx, ly, lz) sits immediately on the exposed oblique
     * cross-section rim bordering the removed spatial cut.
     */
    public static boolean isOnCleavageRim(int lx, int ly, int lz, int cornerX, int cornerZ, int cutBaseY) {
        if (ly < cutBaseY || ly > cutBaseY + CUT_MAX_HEIGHT_OFFSET) {
            return false;
        }
        int inX = cornerX - lx;
        int inZ = lz - cornerZ;
        if (inX < 0 || inX > CUT_SPAN + 1 || inZ < 0 || inZ > CUT_SPAN + 1) {
            return false;
        }
        int upY = ly - cutBaseY;
        return (inX + inZ) == (upY + 2);
    }

    /**
     * Returns the embedded Stasis Anchor local coordinates resting cleanly on the lower rim
     * of the cleaved plane so it never hovers disconnected and stays clearly visible.
     */
    public static int[] anchorLocalPos(int cornerX, int cornerZ, int cutBaseY) {
        return new int[] { cornerX - 2, cutBaseY + 1, cornerZ + 2 };
    }

    /**
     * Returns deterministic sculpted floating debris offsets relative to (cornerX, cutBaseY, cornerZ)
     * frozen permanently along the (+X, +Y, -Z) outward cleavage vector.
     */
    public static List<FragmentOffset> suspendedFragments() {
        return SUSPENDED_FRAGMENTS;
    }
}
