package com.templenihility.energy;

import com.templenihility.TempleNihilityMod;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModSounds;
import com.templenihility.item.NihilityArmor;
import com.templenihility.item.NihilityArmorEvents;
import com.templenihility.network.NihilityNetwork;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import top.theillusivec4.curios.api.CuriosApi;

public final class VoidPower {
    public static final String PLAYER_KEY = TempleNihilityMod.MOD_ID + ".VoidPower";
    public static final String STACK_POWER_KEY = "TempleNihilityVoidPower";
    public static final String STACK_MAX_POWER_KEY = "TempleNihilityVoidPowerMax";
    public static final int BASE_MAX = 100;
    public static final int BATTERY_ACCESSORY_BONUS = 200;
    public static final int CONDUIT_ACCESSORY_BONUS = 500;

    public static int get(Player player) {
        int max = getMax(player);
        int stored = player.getPersistentData().getIntOr(PLAYER_KEY, 0);
        int clamped = NegativeEntropyPolicy.clampSigned(stored, getMin(player), max);
        if (stored != clamped) {
            return set(player, clamped);
        }
        return stored;
    }

    public static boolean canOverdraft(Player player) {
        var charm = ModItems.NIHILITY_NEGATIVE_MASS_CHARM.get();
        if (player.getOffhandItem().is(charm)) {
            return true;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(charm)) {
                return true;
            }
        }
        // CuriosCompat.hasCurio is private; use its identical public API lookup
        // without widening the compatibility class outside this workstream.
        return CuriosApi.getCuriosInventory(player)
            .flatMap(handler -> handler.findFirstCurio(stack -> stack.is(charm)))
            .isPresent();
    }

    public static boolean hasZeroPendulum(Player player) {
        var pendulum = ModItems.ZERO_PENDULUM.get();
        var sigil = ModItems.COLLAPSE_SIGIL.get();
        if (player.getOffhandItem().is(pendulum) || player.getOffhandItem().is(sigil)) {
            return true;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var item = player.getInventory().getItem(slot);
            if (item.is(pendulum) || item.is(sigil)) {
                return true;
            }
        }
        return false;
    }

    public static int getMin(Player player) {
        if (canOverdraft(player)) {
            return -getMax(player);
        }
        if (hasZeroPendulum(player) || player.getPersistentData().getIntOr(PLAYER_KEY, 0) < 0) {
            return com.templenihility.rewind.EventRewindPolicy.REWIND_NEGATIVE_FLOOR;
        }
        return 0;
    }

    public static int getMax(Player player) {
        int max = BASE_MAX
            + NihilityArmorEvents.getArmorSetBonus(player).vpMaxBonus();
        if (CuriosCompat.hasVoidPowerBattery(player)) {
            max += BATTERY_ACCESSORY_BONUS;
        }
        if (CuriosCompat.hasVoidConduitCharm(player)) {
            max += CONDUIT_ACCESSORY_BONUS;
        }
        return max;
    }

    public static int effectiveCost(Player player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int effectiveAmount = amount;
        if (effectiveAmount > 1 && CuriosCompat.isChaosOverdriveActive(player)) {
            effectiveAmount = effectiveAmount / 2 + effectiveAmount % 2;
        }
        return effectiveAmount;
    }

    public static int add(Player player, int amount) {
        if (amount <= 0) {
            return get(player);
        }
        return addSigned(player, amount);
    }

    public static int addSigned(Player player, int delta) {
        long next = (long) get(player) + delta;
        return set(player, (int) Math.clamp(next, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    public static int zeroOut(Player player) {
        int previous = get(player);
        if (previous >= 0) {
            return 0;
        }
        set(player, 0);
        return -previous;
    }

    public static int set(Player player, int value) {
        int max = getMax(player);
        int previous = player.getPersistentData().getIntOr(PLAYER_KEY, 0);
        int clamped = NegativeEntropyPolicy.clampSigned(value, getMin(player), max);
        player.getPersistentData().putInt(PLAYER_KEY, clamped);
        syncArmorTooltipPower(player);
        if (clamped != previous && !player.level().isClientSide()) {
            NihilityNetwork.syncHud(player);
        }
        return clamped;
    }

    public static boolean canAfford(Player player, int amount) {
        if (amount <= 0) {
            return true;
        }
        int effectiveAmount = effectiveCost(player, amount);
        return (long) get(player) - effectiveAmount >= getMin(player);
    }

    public static boolean tryConsume(Player player, int amount) {
        if (amount <= 0) {
            return true;
        }
        int effectiveAmount = effectiveCost(player, amount);
        int power = get(player);
        long remaining = (long) power - effectiveAmount;
        if (remaining < getMin(player)) {
            return false;
        }
        int after = set(player, (int) remaining);
        if (NegativeEntropyPolicy.crossedIntoNegativeDomain(power, after) && !player.level().isClientSide()) {
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.NEGATIVE_OVERDRAFT,
                -effectiveAmount, "");
            player.level().playSound(null, player.blockPosition(), ModSounds.EXISTENCE_ERASURE_PULSE.get(),
                SoundSource.PLAYERS, 0.72F, 0.62F);
        }
        return true;
    }

    public static void copyOnClone(Player original, Player clone, boolean wasDeath) {
        int prev = original.getPersistentData().getIntOr(PLAYER_KEY, 0);
        int retained = prev < 0 ? prev : CombatFeedbackPolicy.retainedVoidPowerOnClone(prev, wasDeath);
        clone.getPersistentData().putInt(PLAYER_KEY,
            NegativeEntropyPolicy.clampSigned(retained, getMin(clone), getMax(clone)));
        syncArmorTooltipPower(clone);
    }

    public static boolean canStore(Player player) {
        return NihilityArmorEvents.countEquippedPieces(player) >= 2
            || CuriosCompat.hasVoidPowerBattery(player)
            || CuriosCompat.hasVoidConduitCharm(player);
    }

    public static void syncArmorTooltipPower(Player player) {
        int max = getMax(player);
        int power = NegativeEntropyPolicy.clampSigned(
            player.getPersistentData().getIntOr(PLAYER_KEY, 0), getMin(player), max);
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof NihilityArmor) {
                CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                tag.putInt(STACK_POWER_KEY, power);
                tag.putInt(STACK_MAX_POWER_KEY, max);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
        }
    }

    public static boolean isNihilityDamageable(ItemStack stack) {
        return !stack.isEmpty()
            && stack.isDamageableItem()
            && stack.isDamaged()
            && TempleNihilityMod.MOD_ID.equals(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    private VoidPower() {
    }
}
