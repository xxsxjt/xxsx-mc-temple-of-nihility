package com.templenihility.world;

/**
 * Pure deterministic variation policy for Temple of Nihility structures.
 * Mixes world coordinates and structure type into multi-axis architectural variety:
 * 4-way rotation, X-mirroring, architectural style, weathering/overgrowth theme,
 * dynamic side wing modules, multi-story height, and optional hidden sub-crypts.
 */
public final class TempleVariationPolicy {

    public enum Theme {
        INTACT_GILDED,
        WEATHERED_RUIN,
        CRYSTAL_OVERGROWN,
        ABYSSAL_SEALED
    }

    public enum SideModule {
        ARCHIVE_LIBRARY,
        ARMORY_RACK,
        RELIQUARY_SHRINE,
        VAULT_DEPOT
    }

    public record Blueprint(
        int quarterTurns,
        boolean mirrorX,
        int styleVariant,
        Theme theme,
        boolean hasSecretCrypt,
        int storyCount,
        SideModule westModule,
        SideModule eastModule
    ) {
        public int transformX(int localX, int localZ) {
            int mx = mirrorX ? -localX : localX;
            return switch (quarterTurns & 3) {
                case 0 -> mx;
                case 1 -> -localZ;
                case 2 -> -mx;
                default -> localZ;
            };
        }

        public int transformZ(int localX, int localZ) {
            int mx = mirrorX ? -localX : localX;
            return switch (quarterTurns & 3) {
                case 0 -> localZ;
                case 1 -> mx;
                case 2 -> -localZ;
                default -> -mx;
            };
        }

        public boolean isCrackedAt(int x, int y, int z) {
            long h = mixHash(x * 73428767L ^ y * 912931L ^ z * 19349663L ^ (theme.ordinal() * 2654435761L));
            int pct = (int) Math.floorMod(h, 100);
            return switch (theme) {
                case INTACT_GILDED -> pct < 8;
                case WEATHERED_RUIN -> pct < 34;
                case CRYSTAL_OVERGROWN -> pct < 18;
                case ABYSSAL_SEALED -> pct < 14;
            };
        }

        public boolean isWeatheredGapAt(int x, int y, int z) {
            if (theme != Theme.WEATHERED_RUIN || y < 3) {
                return false;
            }
            long h = mixHash(x * 83492791L ^ y * 15485863L ^ z * 32452843L ^ (styleVariant * 49979687L));
            return Math.floorMod(h, 100) < 16;
        }

        public boolean hasCrystalAccentAt(int x, int y, int z) {
            if (theme != Theme.CRYSTAL_OVERGROWN) {
                return false;
            }
            long h = mixHash(x * 1299709L ^ y * 2750159L ^ z * 472882027L);
            return Math.floorMod(h, 100) < 18;
        }
    }

    public static Blueprint blueprintFor(long seed, TempleType type) {
        long h0 = mixHash(seed ^ (type.ordinal() * 0x9E3779B97F4A7C15L));
        long h1 = mixHash(h0 ^ 0xBF58476D1CE4E5B9L);
        long h2 = mixHash(h1 ^ 0x94D049BB133111EBL);

        int quarterTurns = (int) Math.floorMod(h0, 4);
        boolean mirrorX = ((h0 >>> 3) & 1L) == 1L;
        int styleVariant = (int) Math.floorMod(h0 >>> 8, 3);
        Theme[] themes = Theme.values();
        Theme theme = themes[(int) Math.floorMod(h1, themes.length)];

        int cryptRoll = (int) Math.floorMod(h1 >>> 12, 100);
        boolean hasSecretCrypt = switch (type) {
            case CRYPT, TEMPLE_COMPLEX -> true;
            case TEMPLE, OBSERVATORY -> cryptRoll < 65;
            case WAYSTATION -> cryptRoll < 55;
            case SHRINE -> cryptRoll < 50;
        };

        int storyCount = 2 + (int) Math.floorMod(h2, 2); // 2 or 3 stories

        SideModule[] modules = SideModule.values();
        int westIdx = (int) Math.floorMod(h2 >>> 6, modules.length);
        int eastOffset = 1 + (int) Math.floorMod(h2 >>> 14, modules.length - 1);
        SideModule westModule = modules[westIdx];
        SideModule eastModule = modules[(westIdx + eastOffset) % modules.length];

        return new Blueprint(quarterTurns, mirrorX, styleVariant, theme, hasSecretCrypt, storyCount, westModule, eastModule);
    }

    public static TempleType selectType(
        int roll,
        int shrineW,
        int waystationW,
        int cryptW,
        int observatoryW,
        int templeW,
        int complexW
    ) {
        int s = Math.max(0, shrineW);
        int w = Math.max(0, waystationW);
        int c = Math.max(0, cryptW);
        int o = Math.max(0, observatoryW);
        int t = Math.max(0, templeW);
        int x = Math.max(0, complexW);
        int total = s + w + c + o + t + x;
        if (total <= 0) {
            return TempleType.SHRINE;
        }
        int pick = Math.floorMod(roll, total);
        if (pick < x) return TempleType.TEMPLE_COMPLEX;
        pick -= x;
        if (pick < t) return TempleType.TEMPLE;
        pick -= t;
        if (pick < o) return TempleType.OBSERVATORY;
        pick -= o;
        if (pick < c) return TempleType.CRYPT;
        pick -= c;
        if (pick < w) return TempleType.WAYSTATION;
        return TempleType.SHRINE;
    }

    public static long mixHash(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private TempleVariationPolicy() {
    }
}
