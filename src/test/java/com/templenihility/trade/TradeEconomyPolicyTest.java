package com.templenihility.trade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TradeEconomyPolicyTest {
    private static final Set<String> GATED_T3_ITEMS = Set.of(
        "nihility_helmet", "nihility_chestplate", "nihility_leggings", "nihility_boots",
        "nihility_sword", "nihility_greatsword", "nihility_dagger", "nihility_pickaxe",
        "nihility_axe", "nihility_shovel", "nihility_hoe", "nihility_crown",
        "nihility_abyss_mantle", "nihility_eclipse_amulet", "nihility_core",
        "nihility_resonance_core", "saint_heart", "nihility_singularity", "abyssal_catalyst",
        "nihility_soul_anchor", "nihility_hourglass", "nihility_void_beacon",
        "nihility_barrier_core", "nihility_abyssal_drum"
    );

    @Test
    void allFiveTiersHaveNonEmptyOffers() {
        for (int tier = 1; tier <= 5; tier++) {
            List<TradeCatalog.OfferSpec> specs = TradeCatalog.offersForTier(tier);
            assertFalse(specs.isEmpty(), "Tier " + tier + " must expose offers");
        }
    }

    @Test
    void everyTradedEquipmentItemComesPreEnchanted() {
        List<TradeCatalog.OfferSpec> gearOffers = TradeCatalog.allOffers().stream()
            .filter(TradeCatalog.OfferSpec::equipment)
            .toList();
        assertFalse(gearOffers.isEmpty(), "Trade catalog must include equipment rewards");
        for (TradeCatalog.OfferSpec spec : gearOffers) {
            assertTrue(spec.enchantments().size() >= 2,
                "Equipment offer " + spec.resultId() + " in tier " + spec.tier() + " must carry >= 2 enchantments");
            for (TradeCatalog.EnchantEntry ench : spec.enchantments()) {
                assertTrue(ench.level() >= 1, "Enchantment level must be positive for " + spec.resultId());
            }
        }
    }

    @Test
    void shardAndCrystalPricesStayFairAcrossAllTiers() {
        for (TradeCatalog.OfferSpec spec : TradeCatalog.allOffers()) {
            assertTrue(spec.costCount() >= 1, "Cost must be positive for " + spec.resultId());
            if (spec.tier() <= 2) {
                assertTrue("nihility_shard".equals(spec.costId()), "Tier 1-2 trades should cost shards");
                assertTrue(spec.costCount() <= 12,
                    "Tier " + spec.tier() + " shard price too high (" + spec.costCount() + ") for " + spec.resultId());
            } else {
                assertTrue("nihility_crystal".equals(spec.costId()), "Tier 3-5 trades should cost crystals");
                int cap = spec.tier() == 5 ? 6 : 4;
                assertTrue(spec.costCount() <= cap,
                    "Tier " + spec.tier() + " crystal price too high (" + spec.costCount() + ") for " + spec.resultId());
            }
        }
    }

    @Test
    void gatedTierThreeEndgameItemsNeverLeakIntoTrades() {
        for (TradeCatalog.OfferSpec spec : TradeCatalog.allOffers()) {
            assertFalse(GATED_T3_ITEMS.contains(spec.resultId()),
                "Gated T3 progression item leaked into tier " + spec.tier() + " trade: " + spec.resultId());
        }
    }

    @Test
    void everyCatalogItemIdIsResolvedByTradeManager() throws java.io.IOException {
        java.nio.file.Path managerPath = java.nio.file.Path.of(
            "src/main/java/com/templenihility/trade/TradeManager.java");
        String managerSource = java.nio.file.Files.readString(managerPath);
        for (TradeCatalog.OfferSpec spec : TradeCatalog.allOffers()) {
            assertTrue(managerSource.contains("case \"" + spec.costId() + "\""),
                "TradeManager.resolveItem missing costId: " + spec.costId());
            assertTrue(managerSource.contains("case \"" + spec.resultId() + "\""),
                "TradeManager.resolveItem missing resultId: " + spec.resultId());
        }
    }
}
