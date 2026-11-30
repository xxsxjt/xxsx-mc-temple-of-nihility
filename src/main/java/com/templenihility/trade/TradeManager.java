package com.templenihility.trade;

import com.templenihility.init.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class TradeManager {
    private static final List<TradeOffer> TIER_1_OFFERS = new ArrayList<>();
    private static final List<TradeOffer> TIER_2_OFFERS = new ArrayList<>();
    private static final List<TradeOffer> TIER_3_OFFERS = new ArrayList<>();
    private static final List<TradeOffer> TIER_4_OFFERS = new ArrayList<>();
    private static final List<TradeOffer> TIER_5_OFFERS = new ArrayList<>();

    private static final Random RANDOM = new Random();

    static {
        // 1级交易 - 基础物资
        TIER_1_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 5),
            new ItemStack(Items.BREAD, 8), 1));
        TIER_1_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 3),
            new ItemStack(Items.APPLE, 6), 1));
        TIER_1_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 10),
            new ItemStack(Items.IRON_INGOT, 3), 1));
        TIER_1_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 8),
            new ItemStack(ModItems.NIHILITY_DUST.get(), 4), 1));
        TIER_1_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 12),
            new ItemStack(ModItems.NIHILITY_SOUL_FLASK.get(), 2), 1));

        // 2级交易 - 中级物资
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 28),
            new ItemStack(ModItems.ASHEN_SWORD.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 28),
            new ItemStack(ModItems.ASHEN_AXE.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 28),
            new ItemStack(ModItems.ASHEN_PICKAXE.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 24),
            new ItemStack(ModItems.STILLSTONE_HELMET.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 36),
            new ItemStack(ModItems.STILLSTONE_CHESTPLATE.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 32),
            new ItemStack(ModItems.STILLSTONE_LEGGINGS.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 24),
            new ItemStack(ModItems.STILLSTONE_BOOTS.get(), 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 32),
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 1), 2));

        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 15),
            new ItemStack(Items.DIAMOND, 1), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 20),
            new ItemStack(Items.EMERALD, 4), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 25),
            new ItemStack(Items.GOLDEN_APPLE, 2), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 18),
            new ItemStack(ModItems.NIHILITY_NULL_SCROLL.get(), 2), 2));
        TIER_2_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_SHARD.get(), 24),
            new ItemStack(ModItems.NIHILITY_RELIC_FRAGMENT.get(), 1), 2));

        // 3级交易 - 高级物资
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 2),
            new ItemStack(ModItems.TEMPLE_SEAL.get(), 2), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 1),
            new ItemStack(ModItems.NIHILITY_RUNE.get(), 3), 3));

        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 1),
            new ItemStack(Items.ENDER_PEARL, 4), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 2),
            new ItemStack(Items.BLAZE_POWDER, 8), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 3),
            new ItemStack(Items.NETHERITE_SCRAP, 1), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 3),
            new ItemStack(ModItems.NIHILITY_VAULT_EXPANSION.get(), 1), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 2),
            new ItemStack(ModItems.NIHILITY_WAYFINDER.get(), 1), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 3),
            new ItemStack(ModItems.NIHILITY_STASIS_WATCH.get(), 1), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 3),
            new ItemStack(ModItems.NIHILITY_RIFT_SNARE.get(), 1), 3));
        TIER_3_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 4),
            new ItemStack(ModItems.NIHILITY_SIPHON_RING.get(), 1), 3));

        // 4级交易 - 顶级物资
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 5),
            new ItemStack(Items.ECHO_SHARD, 2), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 6),
            new ItemStack(ModItems.SHADE_BOOTS.get(), 1), 4));

        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 5),
            new ItemStack(Items.NETHERITE_INGOT, 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 8),
            new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 10),
            new ItemStack(Items.SHULKER_SHELL, 4), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 7),
            new ItemStack(ModItems.NIHILITY_RIFT_RING.get(), 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 7),
            new ItemStack(ModItems.NIHILITY_AEGIS_CHARM.get(), 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 6),
            new ItemStack(ModItems.RIFT_AXE.get(), 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 8),
            new ItemStack(ModItems.NIHILITY_PEARL_BELT.get(), 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 8),
            new ItemStack(ModItems.NIHILITY_SENTINEL_EYE.get(), 1), 4));
        TIER_4_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 9),
            new ItemStack(ModItems.SHADE_CHESTPLATE.get(), 1), 4));

        // 5级交易 - 传说物资
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 20),
            new ItemStack(Items.NETHER_STAR, 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 15),
            new ItemStack(Items.TOTEM_OF_UNDYING, 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 12),
            new ItemStack(ModItems.RIFT_BLADE.get(), 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 12),
            new ItemStack(ModItems.NIHILITY_STAR_COMPASS.get(), 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 14),
            new ItemStack(ModItems.RIFT_PICKAXE.get(), 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 16),
            new ItemStack(ModItems.SHADE_HELMET.get(), 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 16),
            new ItemStack(ModItems.SHADE_LEGGINGS.get(), 1), 5));
        TIER_5_OFFERS.add(new TradeOffer(
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get(), 10),
            new ItemStack(ModItems.NIHILITY_TRADER_SEAL.get(), 1), 5));
    }

    public static TradeOffer getRandomOffer(int tier) {
        List<TradeOffer> offers = getOffersForTier(tier);
        if (offers.isEmpty()) return null;
        return offers.get(RANDOM.nextInt(offers.size()));
    }

    public static TradeOffer getAffordableOffer(int tier, ItemStack payment) {
        List<TradeOffer> affordable = new ArrayList<>();
        for (TradeOffer offer : getOffersForTier(tier)) {
            if (offer.canAfford(payment)) {
                affordable.add(offer);
            }
        }
        if (affordable.isEmpty()) {
            return null;
        }
        return affordable.get(RANDOM.nextInt(affordable.size()));
    }

    public static Optional<ItemStack> getCheapestMatchingCost(int tier, ItemStack payment) {
        return getOffersForTier(tier).stream()
            .map(TradeOffer::getCost)
            .filter(cost -> ItemStack.isSameItemSameComponents(cost, payment))
            .min(Comparator.comparingInt(ItemStack::getCount))
            .map(ItemStack::copy);
    }

    public static List<TradeOffer> getOffersForTier(int tier) {
        switch (tier) {
            case 1: return List.copyOf(TIER_1_OFFERS);
            case 2: return List.copyOf(TIER_2_OFFERS);
            case 3: return List.copyOf(TIER_3_OFFERS);
            case 4: return List.copyOf(TIER_4_OFFERS);
            case 5: return List.copyOf(TIER_5_OFFERS);
            default: return List.of();
        }
    }
}
