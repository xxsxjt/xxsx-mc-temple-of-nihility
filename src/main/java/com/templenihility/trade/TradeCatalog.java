package com.templenihility.trade;

import java.util.List;

/**
 * Pure-data Temple of Nihility trade catalog so pricing, enchantment guarantees,
 * and Tier 3 endgame progression gating can be verified directly by unit tests.
 */
public final class TradeCatalog {
    public record EnchantEntry(String id, int level) {
    }

    public record OfferSpec(
        int tier,
        String costId,
        int costCount,
        String resultId,
        int resultCount,
        boolean equipment,
        List<EnchantEntry> enchantments
    ) {
    }

    private static final List<OfferSpec> OFFERS = List.of(
        // Tier 1 (Shards <= 6): fair entry supplies & Temple-Forged enchanted starter gear
        plain(1, "nihility_shard", 1, "minecraft:bread", 8),
        plain(1, "nihility_shard", 2, "minecraft:iron_ingot", 4),
        plain(1, "nihility_shard", 2, "nihility_dust", 6),
        plain(1, "nihility_shard", 3, "nihility_soul_flask", 3),
        gear(1, "nihility_shard", 4, "ashen_pickaxe",
            ench("efficiency", 3), ench("unbreaking", 2)),
        gear(1, "nihility_shard", 5, "stillstone_boots",
            ench("protection", 2), ench("feather_falling", 2), ench("unbreaking", 2)),
        gear(1, "nihility_shard", 5, "stillstone_helmet",
            ench("protection", 2), ench("unbreaking", 2)),

        // Tier 2 (Shards <= 10): Temple-Forged enchanted Ashen weapons & Stillstone core pieces
        gear(2, "nihility_shard", 6, "ashen_sword",
            ench("sharpness", 3), ench("unbreaking", 3), ench("looting", 1)),
        gear(2, "nihility_shard", 6, "ashen_axe",
            ench("sharpness", 3), ench("efficiency", 3), ench("unbreaking", 2)),
        gear(2, "nihility_shard", 8, "stillstone_chestplate",
            ench("protection", 3), ench("unbreaking", 3)),
        gear(2, "nihility_shard", 7, "stillstone_leggings",
            ench("protection", 3), ench("unbreaking", 3)),
        plain(2, "nihility_shard", 4, "nihility_shadow_sigil", 2),
        plain(2, "nihility_shard", 5, "nihility_null_scroll", 3),
        plain(2, "nihility_shard", 6, "minecraft:golden_apple", 2),
        plain(2, "nihility_shard", 8, "nihility_crystal", 1),
        plain(2, "nihility_shard", 10, "nihility_relic_fragment", 1),

        // Tier 3 (Crystals <= 4): Void-Tempered Shade armor, Rift tools & utility relics
        plain(3, "nihility_crystal", 1, "nihility_rune", 4),
        plain(3, "nihility_crystal", 1, "minecraft:ender_pearl", 6),
        plain(3, "nihility_crystal", 2, "temple_seal", 2),
        plain(3, "nihility_crystal", 2, "minecraft:netherite_scrap", 1),
        gear(3, "nihility_crystal", 2, "shade_boots",
            ench("protection", 3), ench("feather_falling", 3), ench("unbreaking", 3)),
        gear(3, "nihility_crystal", 2, "shade_helmet",
            ench("protection", 3), ench("unbreaking", 3)),
        gear(3, "nihility_crystal", 3, "rift_pickaxe",
            ench("efficiency", 4), ench("fortune", 2), ench("unbreaking", 3)),
        gear(3, "nihility_crystal", 3, "rift_axe",
            ench("sharpness", 4), ench("efficiency", 3), ench("unbreaking", 3)),
        plain(3, "nihility_crystal", 2, "nihility_vault_expansion", 1),
        plain(3, "nihility_crystal", 2, "nihility_wayfinder", 1),
        plain(3, "nihility_crystal", 3, "stasis_lens", 1),
        plain(3, "nihility_crystal", 3, "nihility_siphon_ring", 1),

        // Tier 4 (Crystals <= 4): Void-Tempered Rift Blade, Shade core armor & tactical Curios
        plain(4, "nihility_crystal", 2, "minecraft:echo_shard", 3),
        plain(4, "nihility_crystal", 2, "minecraft:netherite_ingot", 1),
        plain(4, "nihility_crystal", 3, "minecraft:shulker_shell", 4),
        gear(4, "nihility_crystal", 3, "shade_leggings",
            ench("protection", 3), ench("unbreaking", 3)),
        gear(4, "nihility_crystal", 3, "shade_chestplate",
            ench("protection", 3), ench("unbreaking", 3)),
        gear(4, "nihility_crystal", 4, "rift_blade",
            ench("sharpness", 4), ench("sweeping_edge", 2), ench("unbreaking", 3)),
        plain(4, "nihility_crystal", 3, "nihility_rift_ring", 1),
        plain(4, "nihility_crystal", 3, "nihility_aegis_charm", 1),
        plain(4, "nihility_crystal", 4, "stasis_anchor_block", 1),
        plain(4, "nihility_crystal", 4, "nihility_zeroing_seal", 1),
        plain(4, "nihility_crystal", 4, "nihility_pearl_belt", 1),
        plain(4, "nihility_crystal", 4, "nihility_sentinel_eye", 1),

        // Tier 5 (Crystals <= 6): Saint-Forged endgame-enchanted gear & rare treasures (zero gated T3 leaks)
        plain(5, "nihility_crystal", 4, "minecraft:totem_of_undying", 1),
        plain(5, "nihility_crystal", 4, "nihility_star_compass", 1),
        plain(5, "nihility_crystal", 4, "nihility_trader_seal", 1),
        plain(5, "nihility_crystal", 5, "zero_pendulum", 1),
        plain(5, "nihility_crystal", 5, "minecraft:enchanted_golden_apple", 2),
        gear(5, "nihility_crystal", 5, "rift_blade",
            ench("sharpness", 5), ench("looting", 3), ench("sweeping_edge", 3),
            ench("unbreaking", 3), ench("mending", 1)),
        gear(5, "nihility_crystal", 5, "shade_chestplate",
            ench("protection", 4), ench("unbreaking", 3), ench("mending", 1)),
        gear(5, "nihility_crystal", 5, "rift_pickaxe",
            ench("efficiency", 5), ench("fortune", 3), ench("unbreaking", 3),
            ench("mending", 1)),
        plain(5, "nihility_crystal", 6, "minecraft:nether_star", 1)
    );

    private static OfferSpec plain(int tier, String costId, int costCount, String resultId, int resultCount) {
        return new OfferSpec(tier, costId, costCount, resultId, resultCount, false, List.of());
    }

    private static OfferSpec gear(int tier, String costId, int costCount, String resultId, EnchantEntry... enchantments) {
        return new OfferSpec(tier, costId, costCount, resultId, 1, true, List.of(enchantments));
    }

    private static EnchantEntry ench(String id, int level) {
        return new EnchantEntry(id, level);
    }

    public static List<OfferSpec> allOffers() {
        return OFFERS;
    }

    public static List<OfferSpec> offersForTier(int tier) {
        return OFFERS.stream().filter(spec -> spec.tier() == tier).toList();
    }

    private TradeCatalog() {
    }
}
