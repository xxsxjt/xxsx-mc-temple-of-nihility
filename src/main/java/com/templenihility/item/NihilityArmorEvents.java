package com.templenihility.item;

import com.templenihility.TempleNihilityMod;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.RelicBuildPolicy;
import com.templenihility.effect.VoidPhaseEvents;
import com.templenihility.energy.VoidPower;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.world.NihilityVisualEffects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class NihilityArmorEvents {
    public static final String STACK_VOID_POWER_KEY = VoidPower.STACK_POWER_KEY;
    public static final String STACK_VOID_POWER_MAX_KEY = VoidPower.STACK_MAX_POWER_KEY;
    private static final String ZERO_COUNTER_UNTIL = TempleNihilityMod.MOD_ID + ".ZeroCounterUntil";
    private static final String LAST_DODGE_AUDIO_TICK = TempleNihilityMod.MOD_ID + ".LastDodgeAudioTick";

    private static final Identifier SET_HEALTH = Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "nihility_set_health");
    private static final Identifier SET_ARMOR = Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "nihility_set_armor");

    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        RelicBuildPolicy.ArmorSetBonus bonus = getArmorSetBonus(player);
        updateSetModifier(player.getAttribute(Attributes.MAX_HEALTH), SET_HEALTH, bonus.maxHealthBonus());
        updateSetModifier(player.getAttribute(Attributes.ARMOR), SET_ARMOR, bonus.armorBonus());
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        if (player.tickCount % 10 == 0) {
            NihilityNetwork.syncHud(player);
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        boolean twoSecondBeat = (player.tickCount % 40 == 0);
        if (bonus.twoPieceTier() >= 1) {
            if (bonus.twoPieceTier() == 3) {
                if (twoSecondBeat) {
                    VoidPower.add(player, bonus.voidPowerRegen(VoidPower.getMax(player)));
                }
            } else if (bonus.vpRegenPerTwoSeconds() >= 2) {
                VoidPower.add(player, bonus.vpRegenPerTwoSeconds() / 2);
            } else if (twoSecondBeat && bonus.vpRegenPerTwoSeconds() > 0) {
                VoidPower.add(player, bonus.vpRegenPerTwoSeconds());
            }
            if (bonus.hasDebuffDecay()) {
                accelerateHarmfulEffectDecay(player);
            }
        }
        if (bonus.fourPieceTier() == 3 && twoSecondBeat && VoidPower.get(player) > 0) {
            player.heal(player.getMaxHealth() * 0.04F);
        }
        if (bonus.autoRepairIntervalSeconds() > 0) {
            boolean shouldRepair = bonus.autoRepairIntervalSeconds() == 1 || twoSecondBeat;
            if (shouldRepair && VoidPower.get(player) > 0 && repairAllDamagedNihilityGear(player, bonus)) {
                VoidPower.tryConsume(player, 1);
            }
        }
        VoidPower.syncArmorTooltipPower(player);
        NihilityNetwork.syncHud(player);
    }

    public static void incomingDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.0F || event.getEntity().level().isClientSide()) {
            return;
        }
        LivingEntity target = event.getEntity();
        long now = target.level().getGameTime();

        // Tier 3 4pc Offensive Payoff: Zero Counter Strike primed by a phase dodge
        if (event.getSource().getEntity() instanceof Player attacker && target != attacker) {
            long counterUntil = attacker.getPersistentData().getLongOr(ZERO_COUNTER_UNTIL, 0L);
            if (counterUntil >= now) {
                attacker.getPersistentData().remove(ZERO_COUNTER_UNTIL);
                event.setAmount(event.getAmount() * 1.65F);
                event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0.0F);
                PlayerWeaponActions.applyExistenceReductionStacks(target, now, 3);
                if (target.level() instanceof ServerLevel level) {
                    NihilityVisualEffects.weaponHitBurst(level, target, NihilityVisualEffects.WeaponAction.ZERO_SLASH);
                }
                NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.ZERO_COUNTER, 0, "");
            } else if (counterUntil > 0L) {
                attacker.getPersistentData().remove(ZERO_COUNTER_UNTIL);
            }
        }

        if (!(target instanceof Player player)
            || VoidPhaseEvents.hasFullPhase(player)
            || !isAttack(event.getSource())) {
            return;
        }
        RelicBuildPolicy.ArmorSetBonus bonus = getArmorSetBonus(player);
        if (bonus.fourPieceTier() == 3) {
            event.setAmount(event.getAmount() * 0.70F);
        }
        if (bonus.fourPieceTier() <= 0 || bonus.dodgeChance() <= 0.0) {
            return;
        }
        if (!VoidPower.tryConsume(player, 1)) {
            return;
        }
        boolean dodged = player.getRandom().nextDouble() < bonus.dodgeChance();
        if (dodged) {
            event.setCanceled(true);
            int invulnTicks = bonus.fourPieceTier() == 3 ? 12 : (bonus.fourPieceTier() == 2 ? 10 : 8);
            event.setInvulnerabilityTicks(invulnTicks);
            int refund = bonus.phaseDodgeRefund(VoidPower.getMax(player));
            VoidPower.add(player, refund);
            if (bonus.hasZeroCounter()) {
                player.getPersistentData().putLong(ZERO_COUNTER_UNTIL, now + 80L);
            }
            if (bonus.hasShockwave()) {
                emitPhaseShockwave(player, bonus.fourPieceTier() == 3 ? 0.55 : 0.35);
            }
            long lastAudio = player.getPersistentData().getLongOr(LAST_DODGE_AUDIO_TICK, -100L);
            boolean playAudio = CombatFeedbackPolicy.shouldPlayDodgeAudio(now, lastAudio);
            if (playAudio) {
                player.getPersistentData().putLong(LAST_DODGE_AUDIO_TICK, now);
            }
            NihilityVisualEffects.phaseDodgeBurst(player, playAudio);
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.PHASE_DODGE, refund - 1, "");
        }
        VoidPower.syncArmorTooltipPower(player);
    }

    private static void updateSetModifier(AttributeInstance attribute, Identifier id, double amount) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(id);
        if (current != null && current.amount() == amount) {
            return;
        }
        attribute.removeModifier(id);
        if (amount > 0.0) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static RelicBuildPolicy.ArmorSetBonus getArmorSetBonus(Player player) {
        int t1 = 0;
        int t2 = 0;
        int t3 = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof NihilityArmor armor) {
                switch (armor.getTier()) {
                    case STILLSTONE -> t1++;
                    case SHADE -> t2++;
                    case NIHILITY -> t3++;
                }
            }
        }
        return RelicBuildPolicy.tieredArmorSetBonus(t1, t2, t3);
    }

    public static int getZeroCounterRemainingTicks(Player player, long now) {
        long until = player.getPersistentData().getLongOr(ZERO_COUNTER_UNTIL, 0L);
        return until > now ? (int) Math.min(200L, until - now) : 0;
    }

    public static int getVoidPower(Player player) {
        return VoidPower.get(player);
    }

    public static int getMaxVoidPower() {
        return VoidPower.BASE_MAX;
    }

    public static boolean tryConsumeVoidPower(Player player, int amount) {
        return VoidPower.tryConsume(player, amount);
    }

    /** Counts all Void progression armor pieces (Stillstone + Shade + Nihility). */
    public static int countEquippedPieces(Player player) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof NihilityArmor) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasTwoPieceSet(Player player) {
        return countEquippedPieces(player) >= 2;
    }

    public static boolean hasFullSet(Player player) {
        return countEquippedPieces(player) >= 4;
    }

    private static void accelerateHarmfulEffectDecay(Player player) {
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && !effect.isInfiniteDuration()
                && effect.getDuration() > 20) {
                harmful.add(effect);
            }
        }
        for (MobEffectInstance effect : harmful) {
            int remaining = Math.max(1, effect.getDuration() - 20);
            player.removeEffect(effect.getEffect());
            player.addEffect(new MobEffectInstance(
                effect.getEffect(),
                remaining,
                effect.getAmplifier(),
                effect.isAmbient(),
                effect.isVisible(),
                effect.showIcon()));
        }
    }

    private static void emitPhaseShockwave(Player player, double strength) {
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(4.0),
                candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
            if (entity instanceof LivingEntity living && !player.isAlliedTo(living)) {
                Vec3 away = living.position().subtract(player.position());
                Vec3 flat = new Vec3(away.x, 0.0, away.z);
                Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1.0, 0.0, 0.0);
                living.setDeltaMovement(living.getDeltaMovement().add(dir.scale(strength).add(0.0, 0.20, 0.0)));
                living.hurtMarked = true;
            }
        }
    }

    private static boolean isAttack(DamageSource source) {
        return source.getEntity() != null || source.getDirectEntity() != null;
    }

    private static boolean repairAllDamagedNihilityGear(Player player, RelicBuildPolicy.ArmorSetBonus bonus) {
        Set<ItemStack> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        boolean repairedAny = repairNihilityStack(player.getMainHandItem(), bonus, visited);
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            repairedAny |= repairNihilityStack(player.getItemBySlot(slot), bonus, visited);
        }
        repairedAny |= repairNihilityStack(player.getOffhandItem(), bonus, visited);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            repairedAny |= repairNihilityStack(player.getInventory().getItem(i), bonus, visited);
        }
        if (repairedAny) {
            player.getInventory().setChanged();
        }
        return repairedAny;
    }

    private static boolean repairNihilityStack(ItemStack stack, RelicBuildPolicy.ArmorSetBonus bonus,
                                               Set<ItemStack> visited) {
        if (!visited.add(stack) || !isRepairableNihilityStack(stack)) {
            return false;
        }
        int currentDamage = stack.getDamageValue();
        int repairAmount = bonus.durabilityRepairAmount(stack.getMaxDamage());
        int repairedDamage = Math.max(0, currentDamage - repairAmount);
        if (repairedDamage == currentDamage) {
            return false;
        }
        stack.setDamageValue(repairedDamage);
        return true;
    }

    private static boolean isRepairableNihilityStack(ItemStack stack) {
        return VoidPower.isNihilityDamageable(stack);
    }

    private NihilityArmorEvents() {
    }
}
