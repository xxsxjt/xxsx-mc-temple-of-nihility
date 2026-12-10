package com.templenihility.stasis;

import java.util.List;
import java.util.Map;

/**
 * Pure deterministic policy & recipe catalog for "Stasis Transmutation" (停滞凝变):
 * throwing items into an active Void Stasis field (Stasis Anchor or Stasis Lens) where they
 * freeze mid-air, weave silver refractive filaments, and either:
 * <ul>
 *   <li>{@link TriggerMode#AUTO_COMPLETE}: condense automatically once suspended for {@code chargeTicks}, or</li>
 *   <li>{@link TriggerMode#RELEASE_SNAP}: charge to primed stasis and snap-forge the exact tick the
 *       field collapses / thaws (Stasis Lens expires or Stasis Anchor toggles off via click/redstone).</li>
 * </ul>
 */
public final class StasisTransmutationPolicy {
    public static final int MAX_BATCH_PER_TRIGGER = 16;
    public static final long OUTPUT_IMMUNITY_TICKS = 40L;
    public static final double ACTIONBAR_NOTIFY_RADIUS = 12.0;

    public enum TriggerMode {
        AUTO_COMPLETE,
        RELEASE_SNAP
    }

    public record IngredientSpec(String itemId, int count) {
        public IngredientSpec {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("itemId must not be blank");
            }
            if (count <= 0) {
                throw new IllegalArgumentException("count must be positive");
            }
        }
    }

    public record RecipeSpec(
        String id,
        List<IngredientSpec> ingredients,
        String outputItemId,
        int outputCount,
        int chargeTicks,
        TriggerMode triggerMode,
        boolean frozenEntitySpeedBonus
    ) {
        public double chargeSeconds() {
            return chargeTicks / 20.0;
        }
    }

    public record MatchResult(RecipeSpec recipe, int batchCount) {
    }

    /**
     * Ordered catalog: multi-item & higher-tier snap recipes precede single-item transmutations
     * so intentional multi-item mid-air fusions always win over single-item base conversions.
     */
    private static final List<RecipeSpec> RECIPES = List.of(
        // --- Mode B: Multi-item / High-tier RELEASE_SNAP (charges inside field, snaps on thaw!) ---
        new RecipeSpec(
            "zero_state_imprint_snap",
            List.of(
                new IngredientSpec("templenihility:compressed_matter_matrix", 1),
                new IngredientSpec("templenihility:nihility_shard", 1)
            ),
            "templenihility:nihility_singularity",
            1,
            80,
            TriggerMode.RELEASE_SNAP,
            true
        ),
        new RecipeSpec(
            "void_forged_alloy_snap",
            List.of(
                new IngredientSpec("minecraft:prismarine_shard", 1),
                new IngredientSpec("minecraft:crying_obsidian", 1),
                new IngredientSpec("minecraft:quartz", 1),
                new IngredientSpec("templenihility:nihility_shard", 1)
            ),
            "templenihility:void_forged_alloy",
            2,
            60,
            TriggerMode.RELEASE_SNAP,
            false
        ),
        new RecipeSpec(
            "nihility_resonance_core_snap",
            List.of(
                new IngredientSpec("templenihility:nihility_core", 1),
                new IngredientSpec("minecraft:echo_shard", 1),
                new IngredientSpec("minecraft:amethyst_shard", 1)
            ),
            "templenihility:nihility_resonance_core",
            1,
            80,
            TriggerMode.RELEASE_SNAP,
            false
        ),
        new RecipeSpec(
            "stasis_lens_snap",
            List.of(
                new IngredientSpec("templenihility:nihility_crystal", 1),
                new IngredientSpec("minecraft:clock", 1),
                new IngredientSpec("minecraft:spyglass", 1)
            ),
            "templenihility:stasis_lens",
            1,
            70,
            TriggerMode.RELEASE_SNAP,
            false
        ),
        new RecipeSpec(
            "nihility_core_snap",
            List.of(
                new IngredientSpec("templenihility:temple_seal", 2),
                new IngredientSpec("templenihility:nihility_crystal", 2)
            ),
            "templenihility:nihility_core",
            1,
            70,
            TriggerMode.RELEASE_SNAP,
            false
        ),
        // --- Mode A: AUTO_COMPLETE (condenses automatically once suspended for chargeTicks) ---
        new RecipeSpec(
            "nihility_glass_fusion",
            List.of(
                new IngredientSpec("minecraft:glass", 1),
                new IngredientSpec("templenihility:nihility_dust", 1)
            ),
            "templenihility:nihility_glass",
            2,
            50,
            TriggerMode.AUTO_COMPLETE,
            false
        ),
        new RecipeSpec(
            "echo_to_crystal",
            List.of(new IngredientSpec("minecraft:echo_shard", 2)),
            "templenihility:nihility_crystal",
            1,
            80,
            TriggerMode.AUTO_COMPLETE,
            false
        ),
        new RecipeSpec(
            "amethyst_to_shard",
            List.of(new IngredientSpec("minecraft:amethyst_shard", 4)),
            "templenihility:nihility_shard",
            1,
            60,
            TriggerMode.AUTO_COMPLETE,
            false
        ),
        new RecipeSpec(
            "crying_obsidian_to_dust",
            List.of(new IngredientSpec("minecraft:crying_obsidian", 4)),
            "templenihility:nihility_dust",
            2,
            60,
            TriggerMode.AUTO_COMPLETE,
            false
        ),
        new RecipeSpec(
            "deepslate_to_stone",
            List.of(new IngredientSpec("minecraft:deepslate", 8)),
            "templenihility:nihility_stone",
            4,
            60,
            TriggerMode.AUTO_COMPLETE,
            false
        )
    );

    private StasisTransmutationPolicy() {
    }

    public static List<RecipeSpec> allRecipes() {
        return RECIPES;
    }

    public static RecipeSpec findById(String id) {
        if (id == null) {
            return null;
        }
        for (RecipeSpec spec : RECIPES) {
            if (spec.id().equals(id)) {
                return spec;
            }
        }
        return null;
    }

    /**
     * Finds the highest-priority recipe satisfied by the available suspended item counts
     * inside a single stasis zone, along with the bounded batch count.
     */
    public static MatchResult findBestMatch(Map<String, Integer> availableCounts) {
        if (availableCounts == null || availableCounts.isEmpty()) {
            return null;
        }
        for (RecipeSpec spec : RECIPES) {
            int batches = computeMaxBatches(spec, availableCounts);
            if (batches > 0) {
                return new MatchResult(spec, Math.min(batches, MAX_BATCH_PER_TRIGGER));
            }
        }
        return null;
    }

    public static int computeMaxBatches(RecipeSpec spec, Map<String, Integer> availableCounts) {
        if (spec == null || availableCounts == null || spec.ingredients().isEmpty()) {
            return 0;
        }
        int batches = Integer.MAX_VALUE;
        for (IngredientSpec ing : spec.ingredients()) {
            int have = availableCounts.getOrDefault(ing.itemId(), 0);
            int possible = have / ing.count();
            if (possible <= 0) {
                return 0;
            }
            if (possible < batches) {
                batches = possible;
            }
        }
        return batches == Integer.MAX_VALUE ? 0 : batches;
    }

    /**
     * Returns charge progress increment per tick. Recipes with {@code frozenEntitySpeedBonus}
     * charge twice as fast when at least one non-item entity (mob/projectile/falling block)
     * is also frozen inside the same stasis field.
     */
    public static int computeChargeStep(RecipeSpec spec, boolean hasNonItemFrozenEntity) {
        if (spec == null) {
            return 0;
        }
        return (spec.frozenEntitySpeedBonus() && hasNonItemFrozenEntity) ? 2 : 1;
    }

    public static boolean isChargeReady(int currentChargeTicks, RecipeSpec spec) {
        return spec != null && currentChargeTicks >= spec.chargeTicks();
    }

    public static String computeZoneKey(double cx, double cy, double cz) {
        return Math.round(cx * 2.0) + ":" + Math.round(cy * 2.0) + ":" + Math.round(cz * 2.0);
    }
}
