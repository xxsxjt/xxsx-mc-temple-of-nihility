package com.templenihility.stasis;

import static org.junit.jupiter.api.Assertions.*;

import com.templenihility.stasis.StasisTransmutationPolicy.MatchResult;
import com.templenihility.stasis.StasisTransmutationPolicy.RecipeSpec;
import com.templenihility.stasis.StasisTransmutationPolicy.TriggerMode;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StasisTransmutationPolicyTest {

    @Test
    void catalogContainsBothAutoCompleteAndReleaseSnapRecipesWithUniqueIds() {
        var recipes = StasisTransmutationPolicy.allRecipes();
        assertEquals(10, recipes.size(), "Expected 10 stasis transmutation recipes");
        Set<String> ids = new HashSet<>();
        long autoCount = 0;
        long snapCount = 0;
        for (RecipeSpec spec : recipes) {
            assertTrue(ids.add(spec.id()), "Duplicate recipe id: " + spec.id());
            assertFalse(spec.ingredients().isEmpty());
            assertTrue(spec.outputCount() > 0);
            assertTrue(spec.chargeTicks() >= 40);
            if (spec.triggerMode() == TriggerMode.AUTO_COMPLETE) {
                autoCount++;
            } else {
                snapCount++;
            }
        }
        assertEquals(5, autoCount, "Expected 5 AUTO_COMPLETE stasis transmutations");
        assertEquals(5, snapCount, "Expected 5 RELEASE_SNAP multi-item fusions");
    }

    @Test
    void multiItemSnapRecipesTakePriorityOverSingleItemAutoRecipes() {
        // Void-Etched Frame uses crying_obsidian (which also has a single-item auto recipe)
        MatchResult match = StasisTransmutationPolicy.findBestMatch(Map.of(
            "minecraft:prismarine_shard", 2,
            "minecraft:crying_obsidian", 4,
            "minecraft:quartz", 2,
            "templenihility:nihility_shard", 2
        ));
        assertNotNull(match);
        assertEquals("void_forged_alloy_snap", match.recipe().id());
        assertEquals(TriggerMode.RELEASE_SNAP, match.recipe().triggerMode());
        assertEquals(2, match.batchCount());

        // Resonance Core uses echo_shard + amethyst_shard (both have single-item auto recipes)
        MatchResult resMatch = StasisTransmutationPolicy.findBestMatch(Map.of(
            "templenihility:nihility_core", 1,
            "minecraft:echo_shard", 4,
            "minecraft:amethyst_shard", 8
        ));
        assertNotNull(resMatch);
        assertEquals("nihility_resonance_core_snap", resMatch.recipe().id());
        assertEquals(1, resMatch.batchCount());
    }

    @Test
    void zeroStateImprintSnapReceivesDoubleChargeSpeedWithFrozenNonItemEntity() {
        RecipeSpec imprint = StasisTransmutationPolicy.findById("zero_state_imprint_snap");
        assertNotNull(imprint);
        assertEquals(TriggerMode.RELEASE_SNAP, imprint.triggerMode());
        assertTrue(imprint.frozenEntitySpeedBonus());
        assertEquals(1, StasisTransmutationPolicy.computeChargeStep(imprint, false));
        assertEquals(2, StasisTransmutationPolicy.computeChargeStep(imprint, true));

        RecipeSpec stone = StasisTransmutationPolicy.findById("deepslate_to_stone");
        assertNotNull(stone);
        assertFalse(stone.frozenEntitySpeedBonus());
        assertEquals(1, StasisTransmutationPolicy.computeChargeStep(stone, true));
    }

    @Test
    void batchComputationRespectsMinimumRatioAndMaxCap() {
        MatchResult autoMatch = StasisTransmutationPolicy.findBestMatch(Map.of(
            "minecraft:deepslate", 256
        ));
        assertNotNull(autoMatch);
        assertEquals("deepslate_to_stone", autoMatch.recipe().id());
        assertEquals(StasisTransmutationPolicy.MAX_BATCH_PER_TRIGGER, autoMatch.batchCount());

        // Insufficient count yields null
        assertNull(StasisTransmutationPolicy.findBestMatch(Map.of("minecraft:deepslate", 7)));
        assertNull(StasisTransmutationPolicy.findBestMatch(Map.of()));
    }

    @Test
    void chargeReadinessAndZoneKeysAreDeterministic() {
        RecipeSpec glass = StasisTransmutationPolicy.findById("nihility_glass_fusion");
        assertNotNull(glass);
        assertFalse(StasisTransmutationPolicy.isChargeReady(49, glass));
        assertTrue(StasisTransmutationPolicy.isChargeReady(50, glass));

        String k1 = StasisTransmutationPolicy.computeZoneKey(10.5, 64.0, -3.5);
        String k2 = StasisTransmutationPolicy.computeZoneKey(10.51, 64.01, -3.49);
        assertEquals(k1, k2);
    }
}
