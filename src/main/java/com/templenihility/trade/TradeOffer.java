package com.templenihility.trade;

import com.templenihility.config.ModConfig;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public class TradeOffer {
    private final ItemStack cost;
    private final ItemStack result;
    private final int tier;
    private final List<EnchantSpec> enchantments;

    public TradeOffer(ItemStack cost, ItemStack result, int tier) {
        this(cost, result, tier, List.of());
    }

    public TradeOffer(ItemStack cost, ItemStack result, int tier, List<EnchantSpec> enchantments) {
        this.cost = cost;
        this.result = result;
        this.tier = tier;
        this.enchantments = List.copyOf(enchantments);
    }

    public ItemStack getCost() {
        ItemStack adjusted = cost.copy();
        adjusted.setCount(adjustedCostCount());
        return adjusted;
    }

    public ItemStack getResult() {
        return result.copy();
    }

    public ItemStack createResult(HolderLookup.Provider registries) {
        ItemStack enchanted = result.copy();
        if (registries == null || enchantments.isEmpty()) {
            return enchanted;
        }
        registries.lookup(Registries.ENCHANTMENT).ifPresent(enchantmentRegistry -> {
            for (EnchantSpec spec : enchantments) {
                enchanted.enchant(enchantmentRegistry.getOrThrow(spec.enchantment()), spec.level());
            }
        });
        return enchanted;
    }

    public List<EnchantSpec> getEnchantments() {
        return enchantments;
    }

    public int getTier() {
        return tier;
    }

    public boolean canAfford(ItemStack playerStack) {
        ItemStack adjusted = getCost();
        return ItemStack.isSameItemSameComponents(adjusted, playerStack) && playerStack.getCount() >= adjusted.getCount();
    }

    private int adjustedCostCount() {
        int count = (int) Math.ceil(cost.getCount() * ModConfig.TRADE_PRICE_MULTIPLIER.get());
        return Math.max(1, Math.min(cost.getMaxStackSize(), count));
    }

    public record EnchantSpec(ResourceKey<Enchantment> enchantment, int level) {
    }
}
