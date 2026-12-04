package com.templenihility.trade;

import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class TradeManager {
    private static final Random RANDOM = new Random();

    private static Item resolveItem(String id) {
        return switch (id) {
            case "nihility_shard" -> ModItems.NIHILITY_SHARD.get();
            case "nihility_crystal" -> ModItems.NIHILITY_CRYSTAL.get();
            case "nihility_dust" -> ModItems.NIHILITY_DUST.get();
            case "nihility_soul_flask" -> ModItems.NIHILITY_SOUL_FLASK.get();
            case "ashen_pickaxe" -> ModItems.ASHEN_PICKAXE.get();
            case "ashen_sword" -> ModItems.ASHEN_SWORD.get();
            case "ashen_axe" -> ModItems.ASHEN_AXE.get();
            case "stillstone_helmet" -> ModItems.STILLSTONE_HELMET.get();
            case "stillstone_chestplate" -> ModItems.STILLSTONE_CHESTPLATE.get();
            case "stillstone_leggings" -> ModItems.STILLSTONE_LEGGINGS.get();
            case "stillstone_boots" -> ModItems.STILLSTONE_BOOTS.get();
            case "nihility_shadow_sigil" -> ModItems.NIHILITY_SHADOW_SIGIL.get();
            case "nihility_null_scroll" -> ModItems.NIHILITY_NULL_SCROLL.get();
            case "nihility_relic_fragment" -> ModItems.NIHILITY_RELIC_FRAGMENT.get();
            case "nihility_rune" -> ModItems.NIHILITY_RUNE.get();
            case "temple_seal" -> ModItems.TEMPLE_SEAL.get();
            case "shade_helmet" -> ModItems.SHADE_HELMET.get();
            case "shade_chestplate" -> ModItems.SHADE_CHESTPLATE.get();
            case "shade_leggings" -> ModItems.SHADE_LEGGINGS.get();
            case "shade_boots" -> ModItems.SHADE_BOOTS.get();
            case "rift_blade" -> ModItems.RIFT_BLADE.get();
            case "rift_axe" -> ModItems.RIFT_AXE.get();
            case "rift_pickaxe" -> ModItems.RIFT_PICKAXE.get();
            case "nihility_vault_expansion" -> ModItems.NIHILITY_VAULT_EXPANSION.get();
            case "nihility_wayfinder" -> ModItems.NIHILITY_WAYFINDER.get();
            case "nihility_siphon_ring" -> ModItems.NIHILITY_SIPHON_RING.get();
            case "nihility_rift_ring" -> ModItems.NIHILITY_RIFT_RING.get();
            case "nihility_aegis_charm" -> ModItems.NIHILITY_AEGIS_CHARM.get();
            case "nihility_pearl_belt" -> ModItems.NIHILITY_PEARL_BELT.get();
            case "nihility_sentinel_eye" -> ModItems.NIHILITY_SENTINEL_EYE.get();
            case "nihility_star_compass" -> ModItems.NIHILITY_STAR_COMPASS.get();
            case "nihility_trader_seal" -> ModItems.NIHILITY_TRADER_SEAL.get();
            case "stasis_lens" -> ModItems.STASIS_LENS.get();
            case "stasis_anchor_block" -> ModBlocks.STASIS_ANCHOR.asItem();
            case "nihility_zeroing_seal" -> ModItems.NIHILITY_ZEROING_SEAL.get();
            case "zero_pendulum" -> ModItems.ZERO_PENDULUM.get();
            case "minecraft:bread" -> Items.BREAD;
            case "minecraft:iron_ingot" -> Items.IRON_INGOT;
            case "minecraft:golden_apple" -> Items.GOLDEN_APPLE;
            case "minecraft:ender_pearl" -> Items.ENDER_PEARL;
            case "minecraft:netherite_scrap" -> Items.NETHERITE_SCRAP;
            case "minecraft:echo_shard" -> Items.ECHO_SHARD;
            case "minecraft:netherite_ingot" -> Items.NETHERITE_INGOT;
            case "minecraft:shulker_shell" -> Items.SHULKER_SHELL;
            case "minecraft:totem_of_undying" -> Items.TOTEM_OF_UNDYING;
            case "minecraft:enchanted_golden_apple" -> Items.ENCHANTED_GOLDEN_APPLE;
            case "minecraft:nether_star" -> Items.NETHER_STAR;
            default -> throw new IllegalArgumentException("Unknown trade item id: " + id);
        };
    }

    private static ResourceKey<Enchantment> resolveEnchantment(String id) {
        return switch (id) {
            case "sharpness" -> Enchantments.SHARPNESS;
            case "unbreaking" -> Enchantments.UNBREAKING;
            case "looting" -> Enchantments.LOOTING;
            case "sweeping_edge" -> Enchantments.SWEEPING_EDGE;
            case "mending" -> Enchantments.MENDING;
            case "protection" -> Enchantments.PROTECTION;
            case "feather_falling" -> Enchantments.FEATHER_FALLING;
            case "efficiency" -> Enchantments.EFFICIENCY;
            case "fortune" -> Enchantments.FORTUNE;
            default -> throw new IllegalArgumentException("Unknown trade enchantment id: " + id);
        };
    }

    private static TradeOffer materialize(TradeCatalog.OfferSpec spec) {
        List<TradeOffer.EnchantSpec> enchantments = spec.enchantments().stream()
            .map(entry -> new TradeOffer.EnchantSpec(resolveEnchantment(entry.id()), entry.level()))
            .toList();
        return new TradeOffer(
            new ItemStack(resolveItem(spec.costId()), spec.costCount()),
            new ItemStack(resolveItem(spec.resultId()), spec.resultCount()),
            spec.tier(),
            enchantments
        );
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
        List<TradeOffer> resolved = new ArrayList<>();
        for (TradeCatalog.OfferSpec spec : TradeCatalog.offersForTier(tier)) {
            resolved.add(materialize(spec));
        }
        return List.copyOf(resolved);
    }
}
