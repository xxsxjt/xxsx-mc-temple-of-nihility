package com.templenihility.world;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TempleVariationPolicyTest {

    @Test
    void weightedSelectionCoversAllSixArchetypes() {
        EnumSet<TempleType> seen = EnumSet.noneOf(TempleType.class);
        for (int roll = 0; roll < 100; roll++) {
            seen.add(TempleVariationPolicy.selectType(roll, 24, 20, 18, 14, 16, 8));
        }
        assertEquals(EnumSet.allOf(TempleType.class), seen);
    }

    @Test
    void blueprintCoversRotationsThemesStylesMirrorsAndDistinctWings() {
        Set<Integer> turns = new HashSet<>();
        Set<Integer> styles = new HashSet<>();
        Set<Boolean> mirrors = new HashSet<>();
        EnumSet<TempleVariationPolicy.Theme> themes = EnumSet.noneOf(TempleVariationPolicy.Theme.class);
        for (long seed = 0; seed < 256; seed++) {
            var bp = TempleVariationPolicy.blueprintFor(seed * 9973L, TempleType.TEMPLE);
            turns.add(bp.quarterTurns());
            styles.add(bp.styleVariant());
            mirrors.add(bp.mirrorX());
            themes.add(bp.theme());
            assertNotEquals(bp.westModule(), bp.eastModule(), "West and east modules must be distinct");
            assertTrue(bp.storyCount() >= 2 && bp.storyCount() <= 3);
        }
        assertEquals(4, turns.size());
        assertEquals(3, styles.size());
        assertEquals(2, mirrors.size());
        assertEquals(EnumSet.allOf(TempleVariationPolicy.Theme.class), themes);
    }

    @Test
    void cryptAndComplexAlwaysIncludeSubCrypt() {
        for (long seed = 0; seed < 64; seed++) {
            assertTrue(TempleVariationPolicy.blueprintFor(seed, TempleType.CRYPT).hasSecretCrypt());
            assertTrue(TempleVariationPolicy.blueprintFor(seed, TempleType.TEMPLE_COMPLEX).hasSecretCrypt());
        }
    }

    @Test
    void transformsPreserveDistanceFromOrigin() {
        for (long seed = 0; seed < 32; seed++) {
            var bp = TempleVariationPolicy.blueprintFor(seed * 31337L, TempleType.OBSERVATORY);
            for (int x = -8; x <= 8; x += 3) {
                for (int z = -7; z <= 7; z += 4) {
                    int tx = bp.transformX(x, z);
                    int tz = bp.transformZ(x, z);
                    assertEquals(x * x + z * z, tx * tx + tz * tz);
                }
            }
        }
    }
}
