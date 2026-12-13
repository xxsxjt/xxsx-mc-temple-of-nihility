package com.templenihility.action;

import com.templenihility.init.ModSounds;
import com.templenihility.network.LineVfxPayload;
import net.minecraft.sounds.SoundSource;

import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.VoidSpellEntity;

import com.templenihility.TempleNihilityMod;
import com.templenihility.effect.NihilityRelicEffects;
import com.templenihility.effect.RelicBuildPolicy;
import com.templenihility.effect.VoidPhaseEvents;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.NihilityAdvancements;
import com.templenihility.effect.ExistentialErasurePolicy;
import com.templenihility.energy.NegativeEntropyPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModParticles;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.init.ModEffects;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModTags;
import com.templenihility.item.AshenAxe;
import com.templenihility.item.AshenSword;
import com.templenihility.item.NihilityAxe;
import com.templenihility.item.RiftAxe;
import com.templenihility.item.RiftBlade;
import com.templenihility.item.NihilityDagger;
import com.templenihility.item.NihilityGreatsword;
import com.templenihility.item.NihilitySword;
import com.templenihility.stasis.SpatialSeveringManager;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import com.templenihility.world.NihilityVisualEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class PlayerWeaponActions {
    private static final int MISSING_STEP_COST = 8;
    private static final int MISSING_STEP_COOLDOWN = 30;
    private static final int ZERO_SLASH_COOLDOWN = 40;
    private static final int BOUNDARY_BREAK_COST = 28;
    private static final int ZERO_THRUST_COST = 8;
    private static final int ZERO_THRUST_COOLDOWN = 22;
    private static final int BOUNDARY_BREAK_COOLDOWN = 70;
    private static final int MAX_ACTION_TARGETS = 32;
    public static final int MISSING_STEP_DURATION = 12;
    public static final int ZERO_THRUST_DURATION = 7;
    public static final int BOUNDARY_BREAK_DURATION = 39;

    private static final String MARK_UNTIL = TempleNihilityMod.MOD_ID + ".MissingMarkUntil";
    private static final String MARK_OWNER = TempleNihilityMod.MOD_ID + ".MissingMarkOwner";
    private static final String HEAL_LOCK_UNTIL = TempleNihilityMod.MOD_ID + ".HealLockUntil";
    private static final String ZERO_EQ_TOAST_NEXT = TempleNihilityMod.MOD_ID + ".ZeroEqToastNext";
    private static final String EXISTENCE_STACKS = TempleNihilityMod.MOD_ID + ".ExistenceReductionStacks";
    private static final String EXISTENCE_UNTIL = TempleNihilityMod.MOD_ID + ".ExistenceReductionUntil";
    private static final String MELEE_ENERGY_NEXT = TempleNihilityMod.MOD_ID + ".MeleeEnergyNextTick";
    private static final String MELEE_COMBO_COUNT = TempleNihilityMod.MOD_ID + ".MeleeComboCount";
    private static final String MELEE_COMBO_LAST = TempleNihilityMod.MOD_ID + ".MeleeComboLastTick";
    private static final String LAST_STRUCK_ENTITY = TempleNihilityMod.MOD_ID + ".LastStruckEntityId";
    private static final String LAST_STRUCK_TICK = TempleNihilityMod.MOD_ID + ".LastStruckTick";

    @FunctionalInterface
    public interface ClientSkillListener {
        void onSkillStart(Player player, InteractionHand hand, String skillName);
    }

    private static volatile ClientSkillListener clientSkillListener;

    public static void setClientSkillListener(ClientSkillListener listener) {
        clientSkillListener = listener;
    }

    public static void notifyClientSkillStart(Player player, InteractionHand hand, String skillName) {
        ClientSkillListener listener = clientSkillListener;
        if (listener != null) {
            listener.onSkillStart(player, hand, skillName);
        }
    }

    private static final Map<UUID, ActiveAction> ACTIVE = new HashMap<>();

    public static boolean prepareZeroSlash(Player player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel)) {
            return true;
        }
        if (!canPrepare(player, stack, 12)) {
            return false;
        }
        NihilityVisualEffects.weaponWindup(player, NihilityVisualEffects.WeaponAction.ZERO_SLASH);
        return true;
    }

    public static boolean startMissingStep(Player player, InteractionHand hand) {
        return start(player, hand, ActionType.MISSING_STEP, MISSING_STEP_COST, MISSING_STEP_COOLDOWN, 0);
    }

    public static boolean startZeroThrust(Player player, InteractionHand hand) {
        return start(player, hand, ActionType.ZERO_THRUST, ZERO_THRUST_COST, ZERO_THRUST_COOLDOWN, 0);
    }

    public static boolean startZeroSlash(Player player, InteractionHand hand, int chargeTicks) {
        int clampedCharge = Math.max(8, Math.min(24, chargeTicks));
        int tier = clampedCharge >= 24 ? 2 : clampedCharge >= 16 ? 1 : 0;
        int cost = 12 + tier * 4;
        return start(player, hand, ActionType.ZERO_SLASH, cost, ZERO_SLASH_COOLDOWN, tier);
    }

    public static boolean startBoundaryBreak(Player player, InteractionHand hand) {
        return start(player, hand, ActionType.BOUNDARY_BREAK,
            BOUNDARY_BREAK_COST, BOUNDARY_BREAK_COOLDOWN, 0);
    }

    public static void applyExistenceReductionStacks(LivingEntity target, long gameTime, int addStacks) {
        var data = target.getPersistentData();
        int current = getExistenceStacks(target, gameTime);
        int next = Math.max(1, Math.min(ExistentialErasurePolicy.FULL_CANCEL_EXISTENCE_STACKS, current + Math.max(1, addStacks)));
        data.putInt(EXISTENCE_STACKS, next);
        data.putLong(EXISTENCE_UNTIL, gameTime + 120L);
    }

    /** Returns live Existential Erasure stacks (0..4) on the player's recently struck combat target for HUD pips. */
    public static int getFocusedTargetExistenceStacks(ServerPlayer player) {
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        long struckTick = data.getLongOr(LAST_STRUCK_TICK, -1000L);
        if (now - struckTick > 100L) {
            return 0;
        }
        int id = data.getIntOr(LAST_STRUCK_ENTITY, -1);
        if (id < 0) {
            return 0;
        }
        Entity ent = player.level().getEntity(id);
        if (!(ent instanceof LivingEntity living) || !living.isAlive() || living.distanceToSqr(player) > 256.0) {
            return 0;
        }
        return getExistenceStacks(living, now);
    }

    public static int getExistenceStacks(LivingEntity target, long gameTime) {
        var data = target.getPersistentData();
        long until = data.getLongOr(EXISTENCE_UNTIL, 0L);
        if (until < gameTime) {
            if (until != 0L) {
                data.remove(EXISTENCE_UNTIL);
                data.remove(EXISTENCE_STACKS);
            }
            return 0;
        }
        return Math.max(0, Math.min(ExistentialErasurePolicy.FULL_CANCEL_EXISTENCE_STACKS, data.getIntOr(EXISTENCE_STACKS, 0)));
    }

    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        if (player.swinging && player.swingTime == 0 && isNihilityWeapon(player.getMainHandItem())) {
            VoidStasisManager.tryDeflectFrozenProjectiles(level, player);
        }

        ActiveAction action = ACTIVE.get(player.getUUID());
        if (action == null) {
            return;
        }
        if (!action.isStillValid(player)) {
            ACTIVE.remove(player.getUUID());
            stopActionPose(player, action);
            return;
        }

        long elapsed = level.getGameTime() - action.startTick;
        switch (action.type) {
            case MISSING_STEP -> tickMissingStep(player, level, action, elapsed);
            case ZERO_THRUST -> tickZeroThrust(player, level, action, elapsed);
            case ZERO_SLASH -> tickZeroSlash(player, level, action, elapsed);
            case BOUNDARY_BREAK -> tickBoundaryBreak(player, level, action, elapsed);
        }

        if (elapsed >= action.type.totalTicks) {
            ACTIVE.remove(player.getUUID());
            stopActionPose(player, action);
        }
    }

    public static void incomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (event.isCanceled() || target.level().isClientSide() || event.getAmount() <= 0.0F
            || target instanceof Player phasedPlayer && VoidPhaseEvents.hasFullPhase(phasedPlayer)) {
            return;
        }

        long gameTime = target.level().getGameTime();

        if (target instanceof Player player) {
            ActiveAction active = ACTIVE.get(player.getUUID());
            if (active != null && gameTime - active.startTick < active.type.firstActiveTick) {
                float rawIncoming = event.getAmount();
                if (active.type == ActionType.BOUNDARY_BREAK) {
                    // Greatsword Heavy Poise: 65% damage reduction during windup, only >=12 raw damage interrupts
                    event.setAmount(rawIncoming * 0.35F);
                    if (rawIncoming >= 12.0F) {
                        ACTIVE.remove(player.getUUID());
                        stopActionPose(player, active);
                        player.sendOverlayMessage(Component.translatable("message.templenihility.action_interrupted"));
                    }
                } else if (rawIncoming >= 4.0F) {
                    ACTIVE.remove(player.getUUID());
                    stopActionPose(player, active);
                    player.sendOverlayMessage(Component.translatable("message.templenihility.action_interrupted"));
                }
            }
        }

        if (!(event.getSource().getEntity() instanceof Player attacker) || target == attacker) {
            return;
        }
        ItemStack mainHand = attacker.getMainHandItem();
        if (!isNihilityWeapon(mainHand)) {
            return;
        }

        // Zero Equilibrium Precision (-5..+5 Existence): +18% conceptual damage & 30% armor pierce
        int attackerPowerBeforeHit = VoidPower.get(attacker);
        if (NegativeEntropyPolicy.isZeroEquilibrium(attackerPowerBeforeHit)) {
            event.setAmount(event.getAmount()
                * (float) NegativeEntropyPolicy.zeroEquilibriumDamageMultiplier(attackerPowerBeforeHit));
            float armorScale = NegativeEntropyPolicy.zeroEquilibriumArmorReductionScale(attackerPowerBeforeHit);
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                (container, reduction) -> reduction * armorScale);
            if (target.level() instanceof ServerLevel serverLevel) {
                NihilityVisualEffects.zeroExecuteBurst(serverLevel, target);
                long nextEqToastCheck = attacker.getPersistentData().getLongOr(ZERO_EQ_TOAST_NEXT, 0L);
                if (gameTime >= nextEqToastCheck) {
                    Vec3 dir = attacker.getLookAngle().normalize();
                    Vec3 right = new Vec3(-dir.z, 0.0, dir.x);
                    if (right.lengthSqr() < 1.0E-4) right = new Vec3(1.0, 0.0, 0.0);
                    else right = right.normalize();
                    Vec3 tc = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
                    SpatialSeveringManager.spawnSpatialCut(serverLevel, attacker,
                        tc.add(right.scale(-1.25)).add(0, -0.35, 0),
                        tc.add(right.scale(1.25)).add(0, 0.35, 0),
                        dir, 0.95F, 44, 2);
                }
            }
            long nextEqToast = attacker.getPersistentData().getLongOr(ZERO_EQ_TOAST_NEXT, 0L);
            if (gameTime >= nextEqToast) {
                attacker.getPersistentData().putLong(ZERO_EQ_TOAST_NEXT, gameTime + 30L);
                NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.ZERO_EQUILIBRIUM, 0, "");
            }
        }

        // Core melee-to-energy loop scaled by weapon tier: Tier 1 (+2), Tier 2 (+3), Tier 3 (+4)
        long nextEnergyTick = attacker.getPersistentData().getLongOr(MELEE_ENERGY_NEXT, 0L);
        if (gameTime >= nextEnergyTick) {
            int gain = meleeEnergyGain(mainHand);
            long icd = gain >= 4 ? 4L : (gain == 3 ? 5L : 6L);
            attacker.getPersistentData().putLong(MELEE_ENERGY_NEXT, gameTime + icd);
            VoidPower.add(attacker, gain);
        }

        // Sword line Existence Reduction progression: Ashen (+6% up to 1 stack) -> Rift (+9% up to 2) -> Blade of Zero (+12% up to 3)
        if (mainHand.getItem() instanceof NihilitySword) {
            int existingStacks = getExistenceStacks(target, gameTime);
            if (existingStacks > 0) {
                event.setAmount(event.getAmount() * (1.0F + existingStacks * 0.12F));
            }
            applyExistenceReductionStacks(target, gameTime, 1);
        } else if (mainHand.getItem() instanceof RiftBlade) {
            int existingStacks = Math.min(2, getExistenceStacks(target, gameTime));
            if (existingStacks > 0) {
                event.setAmount(event.getAmount() * (1.0F + existingStacks * 0.09F));
            }
            if (getExistenceStacks(target, gameTime) < 2) {
                applyExistenceReductionStacks(target, gameTime, 1);
            }
        } else if (mainHand.getItem() instanceof AshenSword) {
            int existingStacks = Math.min(1, getExistenceStacks(target, gameTime));
            if (existingStacks > 0) {
                event.setAmount(event.getAmount() * 1.06F);
            }
            if (getExistenceStacks(target, gameTime) < 1) {
                applyExistenceReductionStacks(target, gameTime, 1);
            }
        }

        // Existence Erasure Domain Resonance: +15% conceptual damage & extra existence stack inside erasure fields
        if (target.level() instanceof ServerLevel serverLevel
            && VoidStasisManager.isInsideDomainType(serverLevel, target.position(), VoidStasisPolicy.DomainType.EXISTENCE_ERASURE)) {
            event.setAmount(event.getAmount() * VoidStasisPolicy.EXISTENCE_ERASURE_COMBAT_BONUS);
            applyExistenceReductionStacks(target, gameTime, 1);
        }

        // Existential Erasure: every stack erodes armor (-8%/stack) & adds conceptual vulnerability (+6%/stack);
        // reaching 4 stacks detonates Existential Collapse (strips absorption, conceptual rupture, resets to 1 stack).
        int postStacks = getExistenceStacks(target, gameTime);
        boolean targetZeroed = target.hasEffect(ModEffects.ZEROED);
        if (postStacks > 0) {
            float stackArmorScale = ExistentialErasurePolicy.armorReductionScaleForStacks(postStacks);
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                (container, reduction) -> reduction * stackArmorScale);
            event.setAmount(event.getAmount() * ExistentialErasurePolicy.vulnerabilityMultiplierForStacks(postStacks));
        }
        attacker.getPersistentData().putInt(LAST_STRUCK_ENTITY, target.getId());
        attacker.getPersistentData().putLong(LAST_STRUCK_TICK, gameTime);

        // Normal 3rd-hit combo finisher for Rift/Nihility weapons carves a quick diagonal 3D Spatial Cut!
        if (target.level() instanceof ServerLevel comboSl
            && (mainHand.getItem() instanceof NihilitySword || mainHand.getItem() instanceof RiftBlade
                || mainHand.getItem() instanceof NihilityGreatsword || mainHand.getItem() instanceof NihilityAxe
                || mainHand.getItem() instanceof RiftAxe || mainHand.getItem() instanceof NihilityDagger)) {
            var aData = attacker.getPersistentData();
            long lastComboTick = aData.getLongOr(MELEE_COMBO_LAST, -1000L);
            int combo = (gameTime - lastComboTick <= 60L) ? aData.getIntOr(MELEE_COMBO_COUNT, 0) + 1 : 1;
            if (combo >= 3) {
                aData.putInt(MELEE_COMBO_COUNT, 0);
                Vec3 tMid = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
                Vec3 look = attacker.getLookAngle().normalize();
                Vec3 side = new Vec3(-look.z, 0.0, look.x);
                if (side.lengthSqr() < 1.0E-4) side = new Vec3(1.0, 0.0, 0.0);
                else side = side.normalize();
                Vec3 diag = side.scale(1.25).add(0.0, 0.65, 0.0);
                SpatialSeveringManager.spawnSpatialCut(comboSl, attacker,
                    tMid.subtract(diag), tMid.add(diag), look, 0.85F, 36, 2);
            } else {
                aData.putInt(MELEE_COMBO_COUNT, combo);
            }
            aData.putLong(MELEE_COMBO_LAST, gameTime);
        }

        if (postStacks >= ExistentialErasurePolicy.FULL_CANCEL_EXISTENCE_STACKS) {
            float collapseBonus = ExistentialErasurePolicy.computeExistentialCollapseDamage(
                target.getHealth(), target.getMaxHealth());
            event.setAmount(event.getAmount() + collapseBonus);
            if (target.getAbsorptionAmount() > 0.0F) {
                target.setAbsorptionAmount(Math.max(0.0F, target.getAbsorptionAmount() - 12.0F));
            }
            if (target instanceof NihilityGrandEnvoy grand) {
                grand.shatterOneRitualShield();
            }
            target.getPersistentData().putInt(EXISTENCE_STACKS, 1);
            target.getPersistentData().putLong(EXISTENCE_UNTIL, gameTime + 120L);
            if (target.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.zeroExecuteBurst(sl, target);
                sl.playSound(null, target.getX(), target.getY(), target.getZ(),
                    com.templenihility.init.ModSounds.EXISTENCE_ERASURE_PULSE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.92F, 1.15F);
            }
            NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.EXISTENTIAL_COLLAPSE,
                0, String.format("%.0f", collapseBonus));
            if (attacker instanceof ServerPlayer sp) {
                NihilityAdvancements.award(sp, "existential_collapse");
            }
        }
        if (targetZeroed || postStacks >= ExistentialErasurePolicy.IFRAME_ERASE_EXISTENCE_STACKS) {
            float remainingAbsorb = ExistentialErasurePolicy.computeRemainingAbsorption(
                target.getAbsorptionAmount(), targetZeroed, postStacks);
            if (remainingAbsorb < target.getAbsorptionAmount()) {
                target.setAbsorptionAmount(remainingAbsorb);
            }
            if (target.invulnerableTime > ExistentialErasurePolicy.ERASED_INVULN_CAP_TICKS) {
                target.invulnerableTime = ExistentialErasurePolicy.computeErasedInvulnerableTime(
                    target.invulnerableTime, targetZeroed, postStacks);
            }
        }

        // Rift Dagger passive: Backstab Crit (120-degree rear cone -> 1.45x damage & +4 extra VoidPower)
        if (mainHand.getItem() instanceof NihilityDagger) {
            Vec3 targetLook = target.getLookAngle();
            if (RelicBuildPolicy.isBackstab(
                    attacker.getX(), attacker.getZ(),
                    target.getX(), target.getZ(),
                    targetLook.x, targetLook.z)) {
                event.setAmount(event.getAmount() * 1.45F);
                VoidPower.add(attacker, 4);
                if (target.level() instanceof ServerLevel serverLevel) {
                    NihilityVisualEffects.weaponHitBurst(serverLevel, target, NihilityVisualEffects.WeaponAction.MISSING_STEP);
                }
                NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.DAGGER_BACKSTAB, 4, "");
            }
        }

        // Missing Mark detonation: percent-max-HP armor-piercing burst + 4s heal lock + +10 VP + phase cloak + CD halve
        var data = target.getPersistentData();
        long markUntil = data.getLongOr(MARK_UNTIL, 0L);
        String markOwner = data.getStringOr(MARK_OWNER, "");
        if (markUntil < gameTime || !markOwner.equals(attacker.getUUID().toString())) {
            if (markUntil < gameTime) {
                clearMissingMark(target);
            }
            return;
        }

        clearMissingMark(target);
        data.putLong(HEAL_LOCK_UNTIL, gameTime + 80L);
        float executeBonus = RelicBuildPolicy.missingMarkExecuteBonus(target.getMaxHealth());
        event.setAmount(event.getAmount() + executeBonus);
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0.0F);
        VoidPower.add(attacker, 10);
        attacker.addEffect(new MobEffectInstance(ModEffects.INTO_NIHILITY, 140, 0, true, false, true));
        if (mainHand.getItem() instanceof NihilityDagger) {
            attacker.getCooldowns().addCooldown(mainHand, MISSING_STEP_COOLDOWN / 2);
        }
        if (target.level() instanceof ServerLevel serverLevel) {
            NihilityVisualEffects.weaponHitBurst(serverLevel, target, NihilityVisualEffects.WeaponAction.MISSING_STEP);
        }
        NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.DAGGER_MARK, 10, "");
    }

    public static void livingHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        var data = entity.getPersistentData();
        long gameTime = entity.level().getGameTime();
        long healLockUntil = data.getLongOr(HEAL_LOCK_UNTIL, 0L);
        boolean healLocked = healLockUntil >= gameTime;
        if (!healLocked && healLockUntil != 0L) {
            data.remove(HEAL_LOCK_UNTIL);
        }

        boolean zeroed = entity.hasEffect(ModEffects.ZEROED);
        int stacks = getExistenceStacks(entity, gameTime);
        if (ExistentialErasurePolicy.shouldCancelHealing(zeroed, healLocked, stacks)) {
            event.setAmount(0.0F);
            event.setCanceled(true);
            if (entity.level() instanceof ServerLevel serverLevel && event.getAmount() <= 0.0F) {
                NihilityVisualEffects.stasisLockFrame(serverLevel, entity, 10);
            }
            return;
        }

        if (stacks > 0) {
            float remaining = ExistentialErasurePolicy.computeRemainingHeal(event.getAmount(), false, false, stacks);
            event.setAmount(remaining);
        }
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    public static void playerCloned(PlayerEvent.Clone event) {
        ACTIVE.remove(event.getOriginal().getUUID());
        ACTIVE.remove(event.getEntity().getUUID());
    }

    private static boolean start(Player player, InteractionHand hand, ActionType type,
                                 int energyCost, int cooldownTicks, int chargeTier) {
        if (!(player.level() instanceof ServerLevel level)) {
            return true;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!canPrepare(player, stack, energyCost)) {
            return false;
        }
        int effectiveCost = VoidPower.effectiveCost(player, energyCost);
        if (!VoidPower.tryConsume(player, energyCost)) {
            sendNoPower(player, effectiveCost);
            return false;
        }

        Vec3 direction = (type == ActionType.BOUNDARY_BREAK)
            ? horizontalLook(player)
            : player.getLookAngle().normalize();
        Vec3 origin = player.position().add(0.0, player.getBbHeight() * 0.56, 0.0);
        ActiveAction active = new ActiveAction(
            type, hand, stack.getItem(), level.dimension(), level.getGameTime(), origin, direction, energyCost, chargeTier);
        ACTIVE.put(player.getUUID(), active);
        if (type != ActionType.ZERO_SLASH && type != ActionType.ZERO_THRUST) {
            player.startUsingItem(hand);
        }
        player.getCooldowns().addCooldown(stack, cooldownTicks);
        if (type != ActionType.ZERO_SLASH && type != ActionType.ZERO_THRUST) {
            NihilityVisualEffects.weaponWindup(player, type.visual);
        }
        return true;
    }

    private static boolean canPrepare(Player player, ItemStack stack, int energyCost) {
        if (ACTIVE.containsKey(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.action_busy"));
            return false;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.item_cooldown"));
            return false;
        }
        int effectiveCost = VoidPower.effectiveCost(player, energyCost);
        if (!VoidPower.canAfford(player, energyCost)) {
            sendNoPower(player, effectiveCost);
            return false;
        }
        return true;
    }

    private static void sendNoPower(Player player, int required) {
        player.sendOverlayMessage(Component.translatable(
            "message.templenihility.not_enough_void_power", required, VoidPower.get(player), VoidPower.getMax(player)));
    }

    private static void tickMissingStep(Player player, ServerLevel level, ActiveAction action, long elapsed) {
        if (!action.activated && elapsed >= action.type.firstActiveTick) {
            action.activated = true;
            executeMissingStep(player, level, action);
        }
    }

    private static void tickZeroThrust(Player player, ServerLevel level, ActiveAction action, long elapsed) {
        if (!action.activated && elapsed >= action.type.firstActiveTick) {
            action.activated = true;
            executeZeroThrust(player, level, action);
        }
    }

    private static void tickZeroSlash(Player player, ServerLevel level, ActiveAction action, long elapsed) {
        int step = (int) Math.min(9L, Math.max(0L, elapsed));
        if (step >= action.zeroSlashStep && action.zeroSlashStep < 10) {
            while (action.zeroSlashStep <= step && action.zeroSlashStep < 10) {
                executeZeroSlashStep(player, level, action, action.zeroSlashStep);
                action.zeroSlashStep++;
            }
        }
    }

    private static void tickBoundaryBreak(Player player, ServerLevel level, ActiveAction action, long elapsed) {
        player.setSprinting(false);
        Vec3 movement = player.getDeltaMovement();
        player.setDeltaMovement(movement.x * 0.42, movement.y, movement.z * 0.42);
        player.hurtMarked = true;

        int[] waveTicks = {15, 21, 27};
        while (action.nextWave < waveTicks.length && elapsed >= waveTicks[action.nextWave]) {
            executeBoundaryWave(player, level, action, action.nextWave);
            action.nextWave++;
        }
    }

    private static void executeMissingStep(Player player, ServerLevel level, ActiveAction action) {
        Vec3 origin = player.position();
        Vec3 lookDir = player.getLookAngle().normalize();
        LivingEntity locked = findBackstabLockTarget(level, player, lookDir);

        if (locked != null) {
            Vec3 rearDestination = findSafeRearDestination(player, level, locked);
            if (rearDestination != null) {
                Vec3 spinePoint = locked.position().add(0.0, locked.getBbHeight() * 0.58, 0.0);
                float[] aim = WeaponMovementPolicy.computeYawPitchToward(
                    rearDestination.x, rearDestination.y + player.getEyeHeight(), rearDestination.z,
                    spinePoint.x, spinePoint.y, spinePoint.z);
                teleportWithCamera(player, level, rearDestination, aim[0], aim[1]);
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                player.resetFallDistance();
                player.swing(action.hand, true);

                float damage = WeaponMovementPolicy.computeBackstabStrikeDamage(
                    player.getAttributeValue(Attributes.ATTACK_DAMAGE));
                if (locked.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
                    applyMissingMark(locked, player, level.getGameTime());
                    NihilityVisualEffects.weaponHitBurst(level, locked, action.type.visual);
                    Vec3 strikeDir = locked.position().subtract(rearDestination);
                    Vec3 flatStrike = new Vec3(strikeDir.x, 0.0, strikeDir.z);
                    Vec3 push = (flatStrike.lengthSqr() > 1.0E-4 ? flatStrike.normalize() : lookDir)
                        .scale(0.26).add(0.0, 0.10, 0.0);
                    locked.setDeltaMovement(locked.getDeltaMovement().add(push));
                    locked.hurtMarked = true;
                    player.sendOverlayMessage(Component.translatable("message.templenihility.dagger_backstab_strike"));
                }
                damageActionItem(player, action);
                Vec3 stabMid = locked.position().add(0.0, locked.getBbHeight() * 0.55, 0.0);
                Vec3 stabDir = rearDestination.subtract(origin).normalize();
                Vec3 stabNorm = new Vec3(-stabDir.z, 0.25, stabDir.x).normalize();
                Vec3 blinkMid = origin.add(rearDestination).scale(0.5).add(0.0, 0.9, 0.0);
                boolean phantomPass = SpatialSeveringManager.hasActiveCutNear(level, blinkMid, 2.8);
                SpatialSeveringManager.spawnSpatialCut(level, player,
                    origin.add(0, 0.9, 0), stabMid.add(stabDir.scale(1.1)), stabNorm, 0.95F, 48, 3);
                if (phantomPass) {
                    int reducedCd = Math.max(4, Math.round(MISSING_STEP_COOLDOWN * (1.0F - com.templenihility.stasis.SpatialSeveringPolicy.DAGGER_PHANTOM_CD_REFUND_RATIO)));
                    player.getCooldowns().addCooldown(player.getItemInHand(action.hand), reducedCd);
                    VoidPower.add(player, com.templenihility.stasis.SpatialSeveringPolicy.DAGGER_PHANTOM_BLINK_VP);
                    Vec3 crossNorm = new Vec3(stabDir.x, 0.85, stabDir.z).normalize();
                    SpatialSeveringManager.spawnSpatialCut(level, player,
                        blinkMid.add(stabNorm.scale(-1.5)), blinkMid.add(stabNorm.scale(1.5)), crossNorm, 0.85F, 36, 3);
                    NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.PHANTOM_BLINK,
                        com.templenihility.stasis.SpatialSeveringPolicy.DAGGER_PHANTOM_BLINK_VP, "");
                }
                NihilityVisualEffects.daggerBackstab(level, origin, rearDestination, locked);
                return;
            }
        }

        // No lock target in cone (or rear completely sealed): true 3D look-direction shadow blink
        Vec3 destination = findSafe3DDashDestination(player, level, lookDir, WeaponMovementPolicy.DAGGER_FREE_DASH_RANGE);
        if (destination.distanceToSqr(origin) < 0.25) {
            VoidPower.add(player, action.energyCost);
            player.sendOverlayMessage(Component.translatable("message.templenihility.missing_step_blocked"));
            return;
        }

        LivingEntity clipped = nearestLivingAlongLine(level, player,
            origin.add(0.0, player.getBoundingBox().getYsize() * 0.5, 0.0),
            destination.add(0.0, player.getBoundingBox().getYsize() * 0.5, 0.0), 0.95);
        player.teleportTo(destination.x, destination.y, destination.z);
        player.setDeltaMovement(lookDir.scale(0.18));
        player.hurtMarked = true;
        player.resetFallDistance();
        player.swing(action.hand, true);

        if (clipped != null) {
            float damage = (float) Math.max(6.5, player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.05);
            if (clipped.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
                applyMissingMark(clipped, player, level.getGameTime());
                NihilityVisualEffects.weaponHitBurst(level, clipped, action.type.visual);
                player.sendOverlayMessage(Component.translatable("message.templenihility.missing_mark_applied"));
            }
        }
        damageActionItem(player, action);
        NihilityVisualEffects.missingStep(level, origin, destination);
    }

    /**
     * Blade of Zero quick-tap skill: 3D look-direction piercing sword thrust (supports vertical pitch),
     * skewering every enemy along the lance vector and stacking Existence Reduction.
     */
    private static void executeZeroThrust(Player player, ServerLevel level, ActiveAction action) {
        Vec3 origin = player.position();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 destination = findSafe3DDashDestination(player, level, dir, WeaponMovementPolicy.SWORD_THRUST_RANGE);
        if (destination.distanceToSqr(origin) < 0.30) {
            VoidPower.add(player, action.energyCost);
            player.sendOverlayMessage(Component.translatable("message.templenihility.missing_step_blocked"));
            return;
        }

        Vec3 lineStart = origin.add(0.0, player.getBbHeight() * 0.52, 0.0);
        Vec3 lineEnd = destination.add(0.0, player.getBbHeight() * 0.52, 0.0);
        List<Entity> pierced = entitiesAlongLine(level, player, lineStart, lineEnd, 1.15);

        player.teleportTo(destination.x, destination.y, destination.z);
        player.setDeltaMovement(dir.scale(0.32));
        player.hurtMarked = true;
        player.resetFallDistance();
        player.swing(action.hand, true);

        float damage = WeaponMovementPolicy.computeSwordThrustDamage(player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        long now = level.getGameTime();
        int hits = 0;
        for (Entity entity : pierced) {
            if (hits >= MAX_ACTION_TARGETS) {
                break;
            }
            if (!(entity instanceof LivingEntity living) || !canHit(player, living)) {
                continue;
            }
            if (living.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
                applyExistenceReductionStacks(living, now, 2);
                NihilityVisualEffects.weaponHitBurst(level, living, ActionType.ZERO_THRUST.visual);
                living.setDeltaMovement(living.getDeltaMovement().add(dir.scale(0.34).add(0.0, 0.14, 0.0)));
                living.hurtMarked = true;
                hits++;
            }
        }
        damageActionItem(player, action);
        Vec3 thrustNorm = new Vec3(-dir.z, 0.0, dir.x);
        if (thrustNorm.lengthSqr() < 1.0E-4) thrustNorm = new Vec3(1.0, 0.0, 0.0);
        else thrustNorm = thrustNorm.normalize();
        SpatialSeveringManager.spawnSpatialCut(level, player,
            origin.add(0, 1.0, 0), destination.add(0, 1.0, 0), thrustNorm, 1.05F, 50, 3);
        NihilityVisualEffects.zeroThrust(level, origin, destination);
    }

    /**
     * Traveling flying crescent sword-wave for Blade of Zero:
     * sweeps from -0.65 blocks (point-blank touching player) out to 10/13/16 blocks over 10 ticks,
     * slicing projectiles & enemies along its 3D crescent swath and delivering true armor-piercing
     * Execute + clean lethal finisher on low-HP non-boss targets.
     */
    private static void executeZeroSlashStep(Player player, ServerLevel level, ActiveAction action, int step) {
        double reach = 10.0 + action.chargeTier * 3.0;
        double totalSteps = 10.0;
        double prevDist = step == 0 ? -0.65 : (reach * (step / totalSteps)) - 0.75;
        double currDist = (reach * ((step + 1) / totalSteps)) + 0.65;
        double halfWidth = 1.65 + action.chargeTier * 0.35;
        double halfHeight = 1.45;

        if (step == 0) {
            player.swing(action.hand, true);
            damageActionItem(player, action);
        }

        Vec3 fwd = action.direction;
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
        if (right.lengthSqr() < 1.0E-5) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(fwd).normalize();

        Vec3 segStart = action.origin.add(fwd.scale(Math.max(-0.5, prevDist)));
        Vec3 segEnd = action.origin.add(fwd.scale(currDist));
        AABB sweepBox = new AABB(segStart, segEnd).inflate(halfWidth + 0.85, halfHeight + 0.65, halfWidth + 0.85);

        List<Entity> candidates = level.getEntities(player, sweepBox,
            candidate -> candidate.isAlive() && !candidate.isSpectator());
        candidates.sort(Comparator.comparingDouble(entity -> entity.position().distanceToSqr(action.origin)));

        long now = level.getGameTime();
        for (Entity entity : candidates) {
            if (action.zeroSlashProcessed >= MAX_ACTION_TARGETS) {
                break;
            }
            if (action.hitEntityIds.contains(entity.getId())) {
                continue;
            }

            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 rel = center.subtract(action.origin);
            double forward = rel.dot(fwd);
            double entityHalfDepth = Math.max(entity.getBbWidth(), 0.6) * 0.55;
            if (forward + entityHalfDepth < prevDist || forward - entityHalfDepth > currDist) {
                continue;
            }
            double lateral = Math.abs(rel.dot(right));
            double vertical = Math.abs(rel.dot(up));
            if (lateral > halfWidth + entity.getBbWidth() * 0.55
                || vertical > halfHeight + entity.getBbHeight() * 0.55) {
                continue;
            }

            if (entity instanceof Projectile projectile) {
                if (projectile.isPickable() && projectile.getOwner() != player) {
                    action.hitEntityIds.add(projectile.getId());
                    projectile.discard();
                    VoidPower.add(player, 4);
                    action.zeroSlashProcessed++;
                }
                continue;
            }
            if (entity instanceof VoidSpellEntity spell && spell.isSeverableSpellProjectile()) {
                action.hitEntityIds.add(spell.getId());
                Vec3 sp = spell.position();
                spell.discard();
                VoidPower.add(player, 4);
                action.zeroSlashProcessed++;
                NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE,
                    sp.x, sp.y, sp.z, sp.x + fwd.x, sp.y + fwd.y, sp.z + fwd.z, 0.90F, 10, (byte) 1);
                level.playSound(null, sp.x, sp.y, sp.z,
                    ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.82F, 1.35F);
                continue;
            }

            if (entity instanceof LivingEntity living && canHit(player, living)) {
                action.hitEntityIds.add(living.getId());
                double atk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                float slashDamage = (float) (atk * (1.20 + action.chargeTier * 0.28)
                    + 5.0 + action.chargeTier * 3.0);
                int stacksBefore = getExistenceStacks(living, now);
                float executeBonus = RelicBuildPolicy.zeroSlashExecuteBonus(
                    living.getHealth(), living.getMaxHealth(), stacksBefore);

                living.invulnerableTime = 0;
                boolean hit = living.hurtServer(level, player.damageSources().playerAttack(player), slashDamage);
                if (hit) {
                    applyExistenceReductionStacks(living, now, 1 + action.chargeTier);
                    boolean interruptImmune = level.registryAccess().lookupOrThrow(Registries.ENTITY_TYPE)
                        .wrapAsHolder(living.getType()).is(ModTags.EntityTypes.ACTION_INTERRUPT_IMMUNE);
                    int stacksAfter = getExistenceStacks(living, now);
                    boolean executeTriggered = executeBonus > 0.0F
                        || RelicBuildPolicy.shouldLethalZeroExecute(
                            living.getHealth(), living.getMaxHealth(), Math.max(stacksBefore, stacksAfter), interruptImmune);

                    if (executeTriggered && living.isAlive()) {
                        float trueExecuteDmg = executeBonus;
                        if (RelicBuildPolicy.shouldLethalZeroExecute(
                                living.getHealth(), living.getMaxHealth(), Math.max(stacksBefore, stacksAfter), interruptImmune)) {
                            trueExecuteDmg = Math.max(trueExecuteDmg * 1.6F, living.getHealth() + 8.0F);
                        }
                        living.invulnerableTime = 0;
                        living.hurtServer(level, player.damageSources().magic(), trueExecuteDmg);
                    }

                    if (executeTriggered) {
                        stripBeneficialEffects(living);
                        VoidPower.add(player, 12);
                        NihilityVisualEffects.zeroExecuteBurst(level, living);
                        if (!action.executeNotified) {
                            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.ZERO_EXECUTE, 12, "");
                            action.executeNotified = true;
                        }
                    } else {
                        NihilityVisualEffects.weaponHitBurst(level, living, action.type.visual);
                    }

                    if (living.isAlive()) {
                        if (living instanceof Mob mob && !interruptImmune) {
                            mob.getNavigation().stop();
                        }
                        Vec3 flatPush = new Vec3(fwd.x, 0.0, fwd.z);
                        if (flatPush.lengthSqr() > 1.0E-4) {
                            flatPush = flatPush.normalize().scale(0.54 + action.chargeTier * 0.14).add(0.0, 0.18, 0.0);
                            living.setDeltaMovement(living.getDeltaMovement().add(flatPush));
                            living.hurtMarked = true;
                        }
                    }
                    action.zeroSlashProcessed++;
                }
            }
        }

        double waveFront = reach * ((step + 1) / totalSteps);
        if (step == 1) {
            Vec3 slashRight = new Vec3(-fwd.z, 0.0, fwd.x);
            if (slashRight.lengthSqr() < 1.0E-4) slashRight = new Vec3(1.0, 0.0, 0.0);
            else slashRight = slashRight.normalize();
            Vec3 cutMid = action.origin.add(fwd.scale(Math.min(reach * 0.55, 4.2)));
            double span = 1.85 + action.chargeTier * 0.45;
            SpatialSeveringManager.spawnSpatialCut(level, player,
                cutMid.add(slashRight.scale(-span)), cutMid.add(slashRight.scale(span)),
                fwd, 1.15F + action.chargeTier * 0.15F, 56, 3);
        }
        NihilityVisualEffects.zeroSlashWaveStep(level, action.origin, fwd, waveFront, reach, action.chargeTier, step);
        SpatialSeveringManager.tryTriggerZeroFracture(level, player, action.origin.add(fwd.scale(waveFront)), 3.2);
    }

    /**
     * Boundary Greatsword 3-wave combo:
     * uses per-wave hit tracking and resets invulnerableTime before each wave so ALL 3 waves
     * reliably connect from point-blank (-0.65 blocks) through mid-range with escalating damage!
     */
    private static void executeBoundaryWave(Player player, ServerLevel level, ActiveAction action, int wave) {
        double minForward = -0.65;
        double maxForward = 4.2 + wave * 2.6;
        double maxLateral = 2.4 + wave * 0.75;
        AABB search = player.getBoundingBox().inflate(maxForward + 1.2, 2.8, maxForward + 1.2);
        List<LivingEntity> candidates = new ArrayList<>();
        for (Entity entity : level.getEntities(player, search,
                candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
            if (entity instanceof LivingEntity living && canHit(player, living)) {
                candidates.add(living);
            }
        }
        candidates.sort(Comparator.comparingDouble(player::distanceToSqr));

        long now = level.getGameTime();
        Set<Integer> waveHitIds = new HashSet<>();
        int hits = 0;
        float mult = RelicBuildPolicy.boundaryWaveDamageMultiplier(wave);
        float maxHpBonus = RelicBuildPolicy.boundaryWavePercentMaxHpBonus(wave);
        for (LivingEntity living : candidates) {
            if (waveHitIds.contains(living.getId()) || hits >= MAX_ACTION_TARGETS) {
                continue;
            }
            Vec3 relative = living.getBoundingBox().getCenter().subtract(player.position());
            double forward = relative.dot(action.direction);
            Vec3 lateralVector = new Vec3(relative.x, 0.0, relative.z)
                .subtract(action.direction.scale(forward));
            if (forward < minForward || forward > maxForward || lateralVector.length() > maxLateral) {
                continue;
            }

            float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * mult + living.getMaxHealth() * maxHpBonus);
            if (NihilityRelicEffects.isArmorShattered(living, now) || NihilityRelicEffects.isEchoed(living, now)) {
                damage *= 1.35F;
            }
            living.invulnerableTime = 0;
            if (living.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
                waveHitIds.add(living.getId());
                NihilityRelicEffects.applyArmorShatter(living, 100);
                NihilityVisualEffects.weaponHitBurst(level, living, action.type.visual);
                boolean interruptImmune = level.registryAccess().lookupOrThrow(Registries.ENTITY_TYPE)
                    .wrapAsHolder(living.getType()).is(ModTags.EntityTypes.ACTION_INTERRUPT_IMMUNE);
                if (living instanceof Mob mob && !interruptImmune) {
                    mob.getNavigation().stop();
                }
                double pushScale = wave == 2 ? 0.84 : (wave == 1 ? 0.28 : 0.22);
                double lift = wave == 2 ? 0.34 : 0.12;
                Vec3 push = action.direction.scale(pushScale).add(0.0, lift, 0.0);
                living.setDeltaMovement(living.getDeltaMovement().add(push));
                living.hurtMarked = true;
                hits++;
            }
        }

        player.swing(action.hand, true);
        if (wave == 0) {
            damageActionItem(player, action);
        }
        Vec3 bbFwd = action.direction.normalize();
        Vec3 bbRight = new Vec3(-bbFwd.z, 0.0, bbFwd.x);
        if (bbRight.lengthSqr() < 1.0E-4) bbRight = new Vec3(1.0, 0.0, 0.0);
        else bbRight = bbRight.normalize();
        Vec3 bbCenter = player.position().add(0.0, 1.1, 0.0).add(bbFwd.scale(2.2 + wave * 0.85));
        double tilt = (wave == 0 ? 0.55 : (wave == 1 ? -0.55 : 0.0));
        Vec3 cutSpan = wave == 2 ? bbFwd.scale(2.4) : bbRight.scale(2.35).add(0.0, tilt * 1.4, 0.0);
        Vec3 cutNorm = wave == 2 ? bbRight : bbFwd;
        SpatialSeveringManager.spawnSpatialCut(level, player,
            bbCenter.subtract(cutSpan), bbCenter.add(cutSpan), cutNorm, 1.30F, 60, 3);
        NihilityVisualEffects.boundaryBreakWave(level, player.position(), action.direction, wave);
        if (wave >= 2) {
            SpatialSeveringManager.tryTriggerZeroFracture(level, player, player.position().add(action.direction.scale(3.6)), 3.6);
        }
    }

    private static void stripBeneficialEffects(LivingEntity target) {
        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
                toRemove.add(effect);
            }
        }
        for (MobEffectInstance effect : toRemove) {
            target.removeEffect(effect.getEffect());
        }
    }

    private static Vec3 findSafeDashDestination(Player player, ServerLevel level, Vec3 direction, double maxDistance) {
        Vec3 origin = player.position();
        Vec3 flatDir = new Vec3(direction.x, 0.0, direction.z);
        if (flatDir.lengthSqr() <= 1.0E-6) {
            return origin;
        }
        flatDir = flatDir.normalize();
        AABB baseBox = player.getBoundingBox();
        double[] stepOffsets = { 0.0, 0.5, 1.0 };
        for (double distance = maxDistance; distance >= 0.75; distance -= 0.25) {
            for (double dy : stepOffsets) {
                Vec3 candidate = new Vec3(
                    origin.x + flatDir.x * distance,
                    Math.max(origin.y, Math.floor(origin.y)) + dy,
                    origin.z + flatDir.z * distance
                );
                BlockPos candidatePos = BlockPos.containing(candidate);
                if (!level.hasChunk(SectionPos.blockToSectionCoord(candidatePos.getX()),
                        SectionPos.blockToSectionCoord(candidatePos.getZ()))) {
                    continue;
                }
                AABB moved = baseBox.move(candidate.subtract(origin));
                if (level.noBlockCollision(player, moved) && level.noBorderCollision(player, moved)) {
                    return candidate;
                }
            }
        }
        return origin;
    }

    private static Vec3 findSafe3DDashDestination(Player player, ServerLevel level, Vec3 direction, double maxDistance) {
        Vec3 origin = player.position();
        if (direction.lengthSqr() <= 1.0E-6) {
            return origin;
        }
        Vec3 dir = direction.normalize();
        AABB baseBox = player.getBoundingBox();
        double[] verticalNudges = { 0.0, 0.35, -0.35, 0.75 };
        for (double distance = maxDistance; distance >= 0.75; distance -= 0.25) {
            Vec3 probe = origin.add(dir.scale(distance));
            for (double dy : verticalNudges) {
                Vec3 candidate = new Vec3(probe.x, probe.y + dy, probe.z);
                BlockPos candidatePos = BlockPos.containing(candidate);
                if (!level.hasChunk(SectionPos.blockToSectionCoord(candidatePos.getX()),
                        SectionPos.blockToSectionCoord(candidatePos.getZ()))) {
                    continue;
                }
                AABB moved = baseBox.move(candidate.subtract(origin));
                if (level.noBlockCollision(player, moved) && level.noBorderCollision(player, moved)) {
                    return candidate;
                }
            }
        }
        return origin;
    }

    private static LivingEntity findBackstabLockTarget(ServerLevel level, Player player, Vec3 lookDir) {
        Vec3 eye = player.getEyePosition();
        AABB searchBox = player.getBoundingBox().inflate(WeaponMovementPolicy.DAGGER_LOCK_RANGE);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : level.getEntities(player, searchBox,
                candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
            LivingEntity living = (LivingEntity) entity;
            if (!canHit(player, living)) {
                continue;
            }
            Vec3 targetCenter = living.position().add(0.0, living.getBbHeight() * 0.55, 0.0);
            double score = WeaponMovementPolicy.scoreBackstabCandidate(
                eye.x, eye.y, eye.z,
                lookDir.x, lookDir.y, lookDir.z,
                targetCenter.x, targetCenter.y, targetCenter.z);
            if (!Double.isNaN(score) && score < bestScore && player.hasLineOfSight(living)) {
                bestScore = score;
                best = living;
            }
        }
        return best;
    }

    private static Vec3 findSafeRearDestination(Player player, ServerLevel level, LivingEntity target) {
        Vec3 targetLook = target.getLookAngle();
        double standDist = Math.max(1.15, target.getBbWidth() * 0.85 + 0.55);
        double[][] offsets = WeaponMovementPolicy.computeRearCandidateOffsets(targetLook.x, targetLook.z, standDist);
        Vec3 origin = player.position();
        AABB baseBox = player.getBoundingBox();
        double[] yOffsets = { 0.0, 0.45, -0.45, 1.0 };
        for (double[] off : offsets) {
            for (double dy : yOffsets) {
                Vec3 candidate = new Vec3(target.getX() + off[0], target.getY() + dy, target.getZ() + off[1]);
                BlockPos pos = BlockPos.containing(candidate);
                if (!level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()),
                        SectionPos.blockToSectionCoord(pos.getZ()))) {
                    continue;
                }
                AABB moved = baseBox.move(candidate.subtract(origin));
                if (level.noBlockCollision(player, moved) && level.noBorderCollision(player, moved)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void teleportWithCamera(Player player, ServerLevel level, Vec3 dest, float yaw, float pitch) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), yaw, pitch, false);
        } else {
            player.teleportTo(dest.x, dest.y, dest.z);
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
    }

    private static LivingEntity nearestLivingAlongLine(ServerLevel level, Player player,
                                                        Vec3 start, Vec3 end, double inflation) {
        for (Entity entity : entitiesAlongLine(level, player, start, end, inflation)) {
            if (entity instanceof LivingEntity living && canHit(player, living)) {
                return living;
            }
        }
        return null;
    }

    private static List<Entity> entitiesAlongLine(ServerLevel level, Player player,
                                                   Vec3 start, Vec3 end, double inflation) {
        AABB bounds = new AABB(start, end).inflate(inflation);
        List<Entity> entities = new ArrayList<>();
        for (Entity entity : level.getEntities(player, bounds,
                candidate -> candidate.isAlive() && !candidate.isSpectator())) {
            if (entity.getBoundingBox().inflate(inflation).clip(start, end).isPresent()) {
                entities.add(entity);
            }
        }
        entities.sort(Comparator.comparingDouble(entity -> entity.position().distanceToSqr(start)));
        return entities;
    }

    private static boolean canHit(Player player, LivingEntity target) {
        return target != player && target.isAlive() && !player.isAlliedTo(target);
    }

    private static void applyMissingMark(LivingEntity target, Player owner, long gameTime) {
        var data = target.getPersistentData();
        data.putLong(MARK_UNTIL, gameTime + 80L);
        data.putString(MARK_OWNER, owner.getUUID().toString());
    }

    private static void clearMissingMark(LivingEntity target) {
        target.getPersistentData().remove(MARK_UNTIL);
        target.getPersistentData().remove(MARK_OWNER);
    }

    private static void damageActionItem(Player player, ActiveAction action) {
        ItemStack stack = player.getItemInHand(action.hand);
        if (stack.is(action.expectedItem)) {
            stack.hurtAndBreak(1, player, action.hand);
        }
    }

    private static void stopActionPose(Player player, ActiveAction action) {
        if (player.isUsingItem()
            && player.getUsedItemHand() == action.hand
            && player.getUseItem().is(action.expectedItem)) {
            player.stopUsingItem();
        }
    }

    private static boolean isNihilityWeapon(ItemStack stack) {
        return stack.getItem() instanceof NihilityDagger
            || stack.getItem() instanceof NihilitySword
            || stack.getItem() instanceof NihilityGreatsword
            || stack.getItem() instanceof NihilityAxe
            || stack.getItem() instanceof RiftBlade
            || stack.getItem() instanceof RiftAxe
            || stack.getItem() instanceof AshenSword
            || stack.getItem() instanceof AshenAxe;
    }

    private static int meleeEnergyGain(ItemStack stack) {
        if (stack.getItem() instanceof AshenSword || stack.getItem() instanceof AshenAxe) {
            return 2;
        }
        if (stack.getItem() instanceof RiftBlade || stack.getItem() instanceof RiftAxe) {
            return 3;
        }
        return 4;
    }

    private static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
        if (horizontal.lengthSqr() > 1.0E-6) {
            return horizontal.normalize();
        }
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    private enum ActionType {
        MISSING_STEP(4, MISSING_STEP_DURATION, NihilityVisualEffects.WeaponAction.MISSING_STEP),
        ZERO_THRUST(1, ZERO_THRUST_DURATION, NihilityVisualEffects.WeaponAction.ZERO_THRUST),
        ZERO_SLASH(0, 10, NihilityVisualEffects.WeaponAction.ZERO_SLASH),
        BOUNDARY_BREAK(15, BOUNDARY_BREAK_DURATION, NihilityVisualEffects.WeaponAction.BOUNDARY_BREAK);

        private final int firstActiveTick;
        private final int totalTicks;
        private final NihilityVisualEffects.WeaponAction visual;

        ActionType(int firstActiveTick, int totalTicks, NihilityVisualEffects.WeaponAction visual) {
            this.firstActiveTick = firstActiveTick;
            this.totalTicks = totalTicks;
            this.visual = visual;
        }
    }

    private static final class ActiveAction {
        private final ActionType type;
        private final InteractionHand hand;
        private final Item expectedItem;
        private final net.minecraft.resources.ResourceKey<Level> dimension;
        private final long startTick;
        private final Vec3 origin;
        private final Vec3 direction;
        private final int energyCost;
        private final int chargeTier;
        private final Set<Integer> hitEntityIds = new HashSet<>();
        private boolean activated;
        private boolean executeNotified;
        private int zeroSlashStep;
        private int zeroSlashProcessed;
        private int nextWave;

        private ActiveAction(ActionType type, InteractionHand hand, Item expectedItem,
                             net.minecraft.resources.ResourceKey<Level> dimension, long startTick,
                             Vec3 origin, Vec3 direction, int energyCost, int chargeTier) {
            this.type = type;
            this.hand = hand;
            this.expectedItem = expectedItem;
            this.dimension = dimension;
            this.startTick = startTick;
            this.origin = origin;
            this.direction = direction;
            this.energyCost = energyCost;
            this.chargeTier = chargeTier;
        }

        private boolean isStillValid(Player player) {
            return player.isAlive()
                && !player.isSpectator()
                && player.level().dimension().equals(dimension)
                && player.getItemInHand(hand).is(expectedItem);
        }
    }

    private PlayerWeaponActions() {
    }
}
