package com.templenihility.compat;

import com.templenihility.TempleNihilityMod;
import com.templenihility.blockentity.NihilityEnergyCellBlockEntity;
import com.templenihility.effect.NihilityRelicEffects;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.EntityDamageSafety;
import com.templenihility.effect.RelicBuildPolicy;
import com.templenihility.effect.VoidPhaseStateResolver;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.stasis.SpatialSeveringManager;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModEffects;
import com.templenihility.init.ModItems;
import com.templenihility.world.MagnetManager;
import com.templenihility.world.NihilityDynamicLight;
import com.templenihility.world.NihilityVisualEffects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class CuriosCompat {
    private static boolean eventsRegistered;
    private static final String STATE_PREFIX = TempleNihilityMod.MOD_ID + ".Curio.";
    private static final String AEGIS_READY_AT = STATE_PREFIX + "AegisReadyAt";
    private static final String RECOVERY_READY_AT = STATE_PREFIX + "RecoveryReadyAt";
    private static final String SOUL_ANCHOR_READY_AT = STATE_PREFIX + "SoulAnchorReadyAt";
    private static final String CROWN_READY_AT = STATE_PREFIX + "CrownReadyAt";
    private static final String CHAOS_OVERDRIVE_UNTIL = STATE_PREFIX + "ChaosOverdriveUntil";
    private static final String RIFT_RING_LAST_HIT = STATE_PREFIX + "RiftRingLastHit";
    private static final String HOURGLASS_LAST_TICK = STATE_PREFIX + "HourglassLastTick";
    private static final String GAUNTLET_STACKS = STATE_PREFIX + "GauntletStacks";
    private static final String GAUNTLET_LAST_HIT = STATE_PREFIX + "GauntletLastHit";
    private static final String BLOOD_SPLASH_READY_AT = STATE_PREFIX + "BloodSplashReadyAt";
    private static final String ABYSS_SLAM_PRIMED = STATE_PREFIX + "AbyssSlamPrimed";
    private static final String ABYSS_SLAM_READY_AT = STATE_PREFIX + "AbyssSlamReadyAt";
    private static final String WARD_MEMBRANE_READY_AT = STATE_PREFIX + "WardMembraneReadyAt";
    private static final String SLIPSTEP_READY_AT = STATE_PREFIX + "SlipstepReadyAt";
    private static final String SENTINEL_DEFLECT_READY_AT = STATE_PREFIX + "SentinelDeflectReadyAt";
    private static final String CHARM_DEFLECT_READY_AT = STATE_PREFIX + "CharmDeflectReadyAt";
    private static final String MANTLE_READY_AT = STATE_PREFIX + "MantleReadyAt";
    private static final String ECLIPSE_LAST_COMBAT_TICK = STATE_PREFIX + "EclipseLastCombatTick";
    private static final String ECLIPSE_AMBUSH_UNTIL = STATE_PREFIX + "EclipseAmbushUntil";
    private static final String LAST_COMBAT_TICK = STATE_PREFIX + "LastCombatTick";

    public static void register() {
        register(ModItems.NIHILITY_RING.get(), ring());
        register(ModItems.NIHILITY_AMULET.get(), amulet());
        register(ModItems.NIHILITY_BELT.get(), belt());
        register(ModItems.NIHILITY_CLOAK.get(), cloak());
        register(ModItems.NIHILITY_CHARM.get(), charm());
        register(ModItems.NIHILITY_MAGNET.get(), magnet());
        register(ModItems.NIHILITY_REGENERATOR.get(), regenerator());
        register(ModItems.NIHILITY_MINER_CHARM.get(), minerCharm());
        register(ModItems.NIHILITY_WARD.get(), ward());
        register(ModItems.NIHILITY_GAUNTLET.get(), gauntlet());
        register(ModItems.NIHILITY_HOURGLASS.get(), hourglass());
        register(ModItems.NIHILITY_SOUL_ANCHOR.get(), soulAnchor());
        register(ModItems.NIHILITY_LANTERN.get(), lantern());
        register(ModItems.NIHILITY_RECOVERY_ORB.get(), recoveryOrb());
        register(ModItems.NIHILITY_RIFT_RING.get(), riftRing());
        register(ModItems.NIHILITY_ECLIPSE_AMULET.get(), eclipseAmulet());
        register(ModItems.NIHILITY_AEGIS_CHARM.get(), aegisCharm());
        register(ModItems.NIHILITY_WAYFINDER.get(), wayfinder());
        register(ModItems.NIHILITY_STAR_COMPASS.get(), starCompass());
        register(ModItems.NIHILITY_CROWN.get(), crown());
        register(ModItems.NIHILITY_ABYSS_MANTLE.get(), abyssMantle());
        register(ModItems.NIHILITY_SIPHON_RING.get(), siphonRing());
        register(ModItems.NIHILITY_PEARL_BELT.get(), pearlBelt());
        register(ModItems.NIHILITY_SENTINEL_EYE.get(), sentinelEye());
        register(ModItems.NIHILITY_TRADER_SEAL.get(), traderSeal());
        register(ModItems.NIHILITY_TERMINAL.get(), new ICurioItem() {});
        register(ModItems.NIHILITY_POWER_CHARM.get(), powerCharm());
        register(ModItems.NIHILITY_CONDUIT_CHARM.get(), conduitCharm());
        register(ModItems.NIHILITY_NEGATIVE_MASS_CHARM.get(), negativeMassCharm());
        if (!eventsRegistered) {
            NeoForge.EVENT_BUS.addListener(CuriosCompat::playerTick);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::playerLoggedOut);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::attackEntity);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::offensiveDamageIncoming);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::damagePre);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::incomingDamage);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::damagePost);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::livingDeath);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::projectileImpact);
            NeoForge.EVENT_BUS.addListener(CuriosCompat::blockBreak);
            eventsRegistered = true;
        }
        TempleNihilityMod.LOGGER.info("Temple of Nihility Curios integration loaded");
    }

    private static void register(Item item, ICurioItem curio) {
        CuriosApi.registerCurio(item, curio);
    }

    public static Optional<ItemStack> findTerminal(Player player) {
        return CuriosApi.getCuriosInventory(player)
            .flatMap(handler -> handler.findFirstCurio(stack -> stack.is(ModItems.NIHILITY_TERMINAL.get())))
            .map(result -> result.stack());
    }

    public static boolean hasVoidPowerBattery(Player player) {
        return hasCurio(player, ModItems.NIHILITY_POWER_CHARM.get());
    }

    public static boolean hasVoidConduitCharm(Player player) {
        return hasCurio(player, ModItems.NIHILITY_CONDUIT_CHARM.get());
    }

    public static boolean hasTraderSeal(Player player) {
        return hasCurio(player, ModItems.NIHILITY_TRADER_SEAL.get());
    }

    public static int getOverdriveTicks(Player player, long now) {
        long until = player.getPersistentData().getLongOr(CHAOS_OVERDRIVE_UNTIL, 0L);
        return until > now ? (int) Math.min(200L, until - now) : 0;
    }

    public static int getGauntletStacks(Player player, long now) {
        if (!hasCurio(player, ModItems.NIHILITY_GAUNTLET.get())) {
            return 0;
        }
        long lastHit = player.getPersistentData().getLongOr(GAUNTLET_LAST_HIT, -1000L);
        if (now - lastHit > 100L) {
            return 0;
        }
        return player.getPersistentData().getIntOr(GAUNTLET_STACKS, 0);
    }

    public static int getWardCooldownTicks(Player player, long now) {
        if (!hasCurio(player, ModItems.NIHILITY_WARD.get())) {
            return -1;
        }
        long readyAt = player.getPersistentData().getLongOr(WARD_MEMBRANE_READY_AT, 0L);
        return readyAt <= now ? 0 : (int) Math.min(300L, readyAt - now);
    }

    public static boolean isChaosOverdriveActive(Player player) {
        long until = player.getPersistentData().getLongOr(CHAOS_OVERDRIVE_UNTIL, 0L);
        return until > 0L && until >= player.level().getGameTime();
    }

    public static void equipShowcaseLoadout(Player player, String profile) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (String slot : new String[] { "head", "necklace", "back", "belt", "hands", "ring", "charm", "curio" }) {
                handler.getStacksHandler(slot).ifPresent(stacks -> {
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        handler.setEquippedCurio(slot, i, ItemStack.EMPTY);
                    }
                });
            }
            switch (profile) {
                case "chaos" -> {
                    setCurioSafe(handler, "head", 0, new ItemStack(ModItems.NIHILITY_CROWN.get()));
                    setCurioSafe(handler, "ring", 0, new ItemStack(ModItems.NIHILITY_RING.get()));
                    setCurioSafe(handler, "hands", 0, new ItemStack(ModItems.NIHILITY_GAUNTLET.get()));
                    setCurioSafe(handler, "charm", 0, new ItemStack(ModItems.NIHILITY_CHARM.get()));
                }
                case "abyss" -> {
                    setCurioSafe(handler, "ring", 0, new ItemStack(ModItems.NIHILITY_SIPHON_RING.get()));
                    setCurioSafe(handler, "ring", 1, new ItemStack(ModItems.NIHILITY_REGENERATOR.get()));
                    setCurioSafe(handler, "back", 0, new ItemStack(ModItems.NIHILITY_ABYSS_MANTLE.get()));
                    setCurioSafe(handler, "charm", 0, new ItemStack(ModItems.NIHILITY_RECOVERY_ORB.get()));
                    setCurioSafe(handler, "necklace", 0, new ItemStack(ModItems.NIHILITY_SOUL_ANCHOR.get()));
                }
                case "void_nihility" -> {
                    setCurioSafe(handler, "ring", 0, new ItemStack(ModItems.NIHILITY_RIFT_RING.get()));
                    setCurioSafe(handler, "charm", 0, new ItemStack(ModItems.NIHILITY_SENTINEL_EYE.get()));
                    setCurioSafe(handler, "charm", 1, new ItemStack(ModItems.NIHILITY_WARD.get()));
                    setCurioSafe(handler, "belt", 0, new ItemStack(ModItems.NIHILITY_PEARL_BELT.get()));
                    setCurioSafe(handler, "necklace", 0, new ItemStack(ModItems.NIHILITY_ECLIPSE_AMULET.get()));
                }
                default -> {}
            }
        });
    }

    private static void setCurioSafe(top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler,
                                     String slot, int index, ItemStack stack) {
        handler.getStacksHandler(slot).ifPresent(stacks -> {
            if (index < stacks.getSlots()) {
                handler.setEquippedCurio(slot, index, stack);
            }
        });
    }

    private static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        var absorption = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (absorption != null) {
            Identifier baseId = id("nihility_regenerator_absorption_base");
            double base = hasCurio(player, ModItems.NIHILITY_REGENERATOR.get()) && absorption.getBaseValue() == 0.0
                ? player.getMaxHealth() * 0.20 : 0.0;
            AttributeModifier current = absorption.getModifier(baseId);
            if (current == null ? base > 0.0 : current.amount() != base) {
                absorption.removeModifier(baseId);
                if (base > 0.0) {
                    absorption.addTransientModifier(new AttributeModifier(baseId, base, AttributeModifier.Operation.ADD_VALUE));
                }
            }
        }
        if (player.tickCount % 20 == 0 && !hasLantern(player)) {
            NihilityDynamicLight.clear(player);
        }
    }

    private static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        NihilityDynamicLight.clear(event.getEntity());
        MagnetManager.clear(event.getEntity());
    }

    private static void projectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof Player player)
            || player.level().isClientSide()
            || event.isCanceled()
            || event.getProjectile().getOwner() == player) {
            return;
        }

        long now = player.level().getGameTime();
        if (hasCurio(player, ModItems.NIHILITY_SENTINEL_EYE.get())
            && ready(player, SENTINEL_DEFLECT_READY_AT, now)) {
            player.getPersistentData().putLong(SENTINEL_DEFLECT_READY_AT, now + 200L);
            event.setCanceled(true);
            event.getProjectile().discard();
            if (player.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.sentinelDeflectBurst(sl, hit.getLocation());
            }
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.SENTINEL_DEFLECT, 0, "");
            return;
        }
        // Disorder Skew Charm: 22% chance (4s CD) to truly deflect incoming projectile & ricochet conceptual shear
        if (hasCurio(player, ModItems.NIHILITY_CHARM.get())
            && ready(player, CHARM_DEFLECT_READY_AT, now)
            && player.getRandom().nextFloat() < 0.22F) {
            player.getPersistentData().putLong(CHARM_DEFLECT_READY_AT, now + 80L);
            Vec3 hitPos = hit.getLocation();
            Vec3 incoming = event.getProjectile().getDeltaMovement();
            Vec3 reflectDir = incoming.lengthSqr() > 1.0E-4 ? incoming.normalize().scale(-1.0) : player.getLookAngle();
            event.setCanceled(true);
            event.getProjectile().discard();
            VoidPower.add(player, 6);
            if (player.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.stasisProjectileDeflect(sl, hitPos, reflectDir);
                fireProbabilityRicochet(sl, player, hitPos, 8.0F, event.getProjectile().getOwner());
            }
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.FATE_CRIT, 6, "");
        }
    }

    /** Allows Sentinel Eye and Disorder Skew Charm to intercept/deflect Boss VoidSpellEntity projectiles. */
    public static boolean tryInterceptSpellWithCurios(Player player, Vec3 hitPos, Vec3 incomingVel, Entity caster) {
        if (player == null || player.level().isClientSide() || caster == player) {
            return false;
        }
        long now = player.level().getGameTime();
        if (hasCurio(player, ModItems.NIHILITY_SENTINEL_EYE.get())
            && ready(player, SENTINEL_DEFLECT_READY_AT, now)) {
            player.getPersistentData().putLong(SENTINEL_DEFLECT_READY_AT, now + 200L);
            if (player.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.sentinelDeflectBurst(sl, hitPos);
            }
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.SENTINEL_DEFLECT, 0, "");
            return true;
        }
        if (hasCurio(player, ModItems.NIHILITY_CHARM.get())
            && ready(player, CHARM_DEFLECT_READY_AT, now)
            && player.getRandom().nextFloat() < 0.22F) {
            player.getPersistentData().putLong(CHARM_DEFLECT_READY_AT, now + 80L);
            Vec3 reflectDir = incomingVel.lengthSqr() > 1.0E-4 ? incomingVel.normalize().scale(-1.0) : player.getLookAngle();
            VoidPower.add(player, 6);
            if (player.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.stasisProjectileDeflect(sl, hitPos, reflectDir);
                fireProbabilityRicochet(sl, player, hitPos, 9.5F, caster);
            }
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.FATE_CRIT, 6, "");
            return true;
        }
        return false;
    }

    private static void fireProbabilityRicochet(ServerLevel level, Player player, Vec3 origin,
                                                float damage, Entity preferredTarget) {
        LivingEntity best = (preferredTarget instanceof LivingEntity living && living.isAlive()
            && living != player && !player.isAlliedTo(living) && living.distanceToSqr(player) <= 100.0)
            ? living : null;
        if (best == null) {
            double bestDistSq = 100.0;
            for (Entity candidate : level.getEntities(player, player.getBoundingBox().inflate(10.0),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
                if (candidate instanceof LivingEntity living && !player.isAlliedTo(living)) {
                    double dSq = living.distanceToSqr(origin);
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq;
                        best = living;
                    }
                }
            }
        }
        if (best != null && EntityDamageSafety.canSafelyHurt(best)) {
            Vec3 targetCenter = best.position().add(0.0, best.getBbHeight() * 0.55, 0.0);
            NihilityVisualEffects.spellTrail(level, origin, targetCenter, 0.28F, (byte) 0);
            NihilityVisualEffects.spellImpact(level, targetCenter, 0.75F);
            best.hurtServer(level, player.damageSources().indirectMagic(player, player),
                Math.max(4.0F, Math.min(16.0F, damage)));
        }
    }

    private static void blockBreak(BreakBlockEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || !hasCurio(player, ModItems.NIHILITY_MINER_CHARM.get())) {
            return;
        }
        String path = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).getPath();
        if (path.contains("_ore") || path.equals("ancient_debris") || path.contains("nihility_ore")) {
            if (player.getRandom().nextFloat() < 0.20F) {
                VoidPower.add(player, 2);
                ExperienceOrb.award(serverLevel, Vec3.atCenterOf(event.getPos()), 3);
            }
        }
    }

    private static void attackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!event.isCanceled() && !player.level().isClientSide()) {
            markAttack(player, player.level().getGameTime());
        }
    }

    // IncomingDamage runs before armor reduction, allowing MELT's armor pierce to apply.
    private static void offensiveDamageIncoming(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.0F || event.getEntity().level().isClientSide()
            || !(event.getSource().getEntity() instanceof Player attacker) || event.getEntity() == attacker) {
            return;
        }
        long now = attacker.level().getGameTime();
        markAttack(attacker, now);
        if (attacker.hasEffect(ModEffects.MELT_INTO_NIHILITY)) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * 0.65F);
        }
        applyOffensiveCurios(attacker, event.getEntity(), event, now);
    }

    private static void damagePre(LivingDamageEvent.Pre event) {
        if (event.getNewDamage() <= 0.0F || event.getEntity().level().isClientSide()
            || !(event.getSource().getEntity() instanceof Player attacker) || event.getEntity() == attacker) {
            return;
        }
        markAttack(attacker, attacker.level().getGameTime());
        if (attacker.hasEffect(ModEffects.MELT_INTO_NIHILITY)) {
            event.setNewDamage(event.getNewDamage() * 1.25F);
        }
    }

    private static void incomingDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }

        LivingEntity target = event.getEntity();
        long now = target.level().getGameTime();

        if (!(target instanceof Player player)) {
            return;
        }
        if (event.getSource().getEntity() != null || event.getSource().getDirectEntity() != null) {
            markCombat(player, now);
        }

        // Abyss Mantle: fire & fall immunity
        if (hasCurio(player, ModItems.NIHILITY_ABYSS_MANTLE.get())
            && (event.getSource().is(DamageTypeTags.IS_FIRE)
                || event.getSource().is(DamageTypeTags.IS_FALL))) {
            event.setCanceled(true);
            event.setInvulnerabilityTicks(6);
            player.clearFire();
            player.resetFallDistance();
            return;
        }

        // Disorder Skew Charm: 22% probability deflection (4s CD) reduces incoming hit by 55% and ricochets 55% [4..16]
        if (hasCurio(player, ModItems.NIHILITY_CHARM.get())
            && event.getSource().getEntity() instanceof LivingEntity attackerEntity
            && attackerEntity != player
            && ready(player, CHARM_DEFLECT_READY_AT, now)
            && player.getRandom().nextFloat() < 0.22F) {
            player.getPersistentData().putLong(CHARM_DEFLECT_READY_AT, now + 80L);
            float rebound = Math.max(4.0F, Math.min(16.0F, event.getAmount() * 0.55F));
            event.setAmount(event.getAmount() * 0.45F);
            VoidPower.add(player, 6);
            if (player.level() instanceof ServerLevel sl) {
                Vec3 deflectPos = player.position().add(0.0, player.getBbHeight() * 0.55, 0.0);
                Vec3 dir = attackerEntity.position().subtract(player.position());
                NihilityVisualEffects.stasisProjectileDeflect(sl, deflectPos,
                    dir.lengthSqr() > 1.0E-4 ? dir.normalize() : player.getLookAngle());
                if (EntityDamageSafety.canReflectDamage(event.getSource(), player, attackerEntity, rebound)) {
                    fireProbabilityRicochet(sl, player, deflectPos, rebound, attackerEntity);
                }
            }
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.FATE_CRIT, 6, "");
        }

        // Void Cloak: -18% projectile damage
        if (hasCurio(player, ModItems.NIHILITY_CLOAK.get())
            && event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
            event.setAmount(event.getAmount() * 0.82F);
        }

        // Disorder Diadem: -10% direct DR
        if (hasCurio(player, ModItems.NIHILITY_CROWN.get())) {
            event.setAmount(event.getAmount() * 0.90F);
        }
        // Stillness Mantle: -10% direct DR + 20% emergency heal at <=50% HP (30s CD)
        if (hasCurio(player, ModItems.NIHILITY_ABYSS_MANTLE.get())) {
            event.setAmount(event.getAmount() * 0.90F);
            if (player.getHealth() - event.getAmount() <= player.getMaxHealth() * 0.50F
                && ready(player, MANTLE_READY_AT, now)) {
                player.getPersistentData().putLong(MANTLE_READY_AT, now + 600L);
                player.heal(player.getMaxHealth() * 0.20F);
                NihilityVisualEffects.itemUse(player, NihilityVisualEffects.Burst.HEAL);
            }
        }

        // Nihility Ward: -8% direct DR + 14s Zero Membrane reducing next hit by 40% & +4 VoidPower
        if (hasCurio(player, ModItems.NIHILITY_WARD.get())) {
            event.setAmount(event.getAmount() * 0.92F);
            if (ready(player, WARD_MEMBRANE_READY_AT, now)) {
                player.getPersistentData().putLong(WARD_MEMBRANE_READY_AT, now + 280L);
                event.setAmount(event.getAmount() * 0.60F);
                VoidPower.add(player, 4);
                Vec3 srcPos = event.getSource().getEntity() != null ? event.getSource().getEntity().position() : event.getSource().getSourcePosition();
                NihilityVisualEffects.wardMembraneFlash(player, srcPos);
                NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.WARD_MEMBRANE, 4, "");
            }
        }

        // Pearl Belt: Spatial Slipstep burst speed on hit (8s CD)
        if (hasCurio(player, ModItems.NIHILITY_PEARL_BELT.get())
            && event.getSource().getEntity() != null
            && ready(player, SLIPSTEP_READY_AT, now)) {
            player.getPersistentData().putLong(SLIPSTEP_READY_AT, now + 160L);
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, true));
            event.setInvulnerabilityTicks(8);
            NihilityVisualEffects.itemUse(player, NihilityVisualEffects.Burst.PHASE);
        }

        // Stillness Mantle: reflect 30% (capped at 10.0) of incoming non-explosion damage and ignite live attacker.
        if (hasCurio(player, ModItems.NIHILITY_ABYSS_MANTLE.get())
            && event.getSource().getEntity() instanceof LivingEntity attackerEntity
            && player.level() instanceof ServerLevel serverLevel) {
            float reflect = Math.min(10.0F, event.getAmount() * 0.30F);
            if (EntityDamageSafety.canReflectDamage(event.getSource(), player, attackerEntity, reflect)) {
                attackerEntity.igniteForSeconds(3.0F);
                attackerEntity.hurtServer(serverLevel, player.damageSources().thorns(player), reflect);
            }
        }

        // Nihility Aegis Charm: 24s CD, <=50% HP -> -40% damage, +20% HP shield, +15% HP heal, 5s phase
        if (hasCurio(player, ModItems.NIHILITY_AEGIS_CHARM.get())
            && player.getHealth() - event.getAmount() <= player.getMaxHealth() * 0.50F
            && ready(player, AEGIS_READY_AT, now)) {
            player.getPersistentData().putLong(AEGIS_READY_AT, now + 20L * 24L);
            event.setAmount(event.getAmount() * 0.60F);
            NihilityRelicEffects.grantSoulShield(player, player.getMaxHealth() * 0.20F, 20 * 12);
            player.heal(player.getMaxHealth() * 0.15F);
            player.addEffect(new MobEffectInstance(ModEffects.INTO_NIHILITY, 100, 0, true, false, true));
            knockbackNearby(player, 5.0, 0.62, 0.0F, false);
            NihilityVisualEffects.itemUse(player, NihilityVisualEffects.Burst.BARRIER);
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.AEGIS_SHIELD, 0, "");
        }

        // Abyss Recovery Orb: 60s CD when <=35% HP -> +6 HP, +6 Soul Shield, -45% dmg, 6-block knockback + 6s suppress
        if (hasCurio(player, ModItems.NIHILITY_RECOVERY_ORB.get())
            && player.getHealth() - event.getAmount() <= player.getMaxHealth() * 0.35F
            && ready(player, RECOVERY_READY_AT, now)) {
            player.getPersistentData().putLong(RECOVERY_READY_AT, now + 20L * 60L);
            player.heal(6.0F);
            event.setAmount(event.getAmount() * 0.55F);
            NihilityRelicEffects.grantSoulShield(player, 6.0F, 20 * 16);
            knockbackNearby(player, 6.0, 0.72, 0.0F, true);
            NihilityVisualEffects.itemUse(player, NihilityVisualEffects.Burst.HEAL);
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.RECOVERY_ORB, 0, "");
        }
    }

    private static void applyOffensiveCurios(Player attacker, LivingEntity target,
                                             LivingIncomingDamageEvent event, long now) {
        // Additive offensive bonus pool hard-capped at +65% (1.65x) so stacked Curios never snowball multiplicatively.
        float additiveBonus = 0.0F;
        float flatBonus = 0.0F;

        // Disorder Diadem Overdrive: +25% additive damage
        if (isChaosOverdriveActive(attacker)) {
            additiveBonus += 0.25F;
        }

        // Disorder Diadem passive: +10% additive damage
        if (hasCurio(attacker, ModItems.NIHILITY_CROWN.get())) {
            additiveBonus += 0.10F;
        }

        // Disorder Rift Ring: up to +35% additive based on missing HP
        if (hasCurio(attacker, ModItems.NIHILITY_RING.get())) {
            additiveBonus += (RelicBuildPolicy.chaosBloodDamageMultiplier(attacker.getHealth(), attacker.getMaxHealth()) - 1.0F);
        }

        // Disorder Fracture Gauntlet: +6% additive per stack (max +30%), 5th hit adds 4% target max HP (cap 14) + CD trim
        if (hasCurio(attacker, ModItems.NIHILITY_GAUNTLET.get())) {
            var data = attacker.getPersistentData();
            int prevStacks = data.getIntOr(GAUNTLET_STACKS, 0);
            long lastHit = data.getLongOr(GAUNTLET_LAST_HIT, -1000L);
            int nextStacks = RelicBuildPolicy.nextChaosGauntletStacks(prevStacks, now - lastHit);
            data.putInt(GAUNTLET_STACKS, nextStacks);
            data.putLong(GAUNTLET_LAST_HIT, now);
            additiveBonus += nextStacks * 0.06F;
            if (nextStacks == RelicBuildPolicy.CHAOS_GAUNTLET_MAX_STACKS) {
                flatBonus += Math.min(14.0F, target.getMaxHealth() * 0.04F);
                for (int i = 0; i < 10; i++) {
                    attacker.getCooldowns().tick();
                }
                Vec3 push = target.position().subtract(attacker.position());
                Vec3 flat = new Vec3(push.x, 0.0, push.z);
                if (flat.lengthSqr() > 1.0E-4) {
                    target.setDeltaMovement(target.getDeltaMovement().add(flat.normalize().scale(0.60).add(0.0, 0.22, 0.0)));
                    target.hurtMarked = true;
                }
                if (target.level() instanceof ServerLevel sl) {
                    NihilityVisualEffects.chaosGauntletBurst(sl, target);
                }
                NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.GAUNTLET_BURST, 0, "");
            }
        }

        // Abyss Regenerator: +10% additive damage while Soul Shield is active
        if (hasCurio(attacker, ModItems.NIHILITY_REGENERATOR.get())
            && NihilityRelicEffects.hasSoulShield(attacker)) {
            additiveBonus += 0.10F;
        }

        // Void Star Compass: +15% additive Starlight Snipe beyond 6 blocks
        if (hasCurio(attacker, ModItems.NIHILITY_STAR_COMPASS.get())
            && attacker.distanceToSqr(target) > 36.0) {
            additiveBonus += 0.15F;
        }

        // Void Sentinel Eye: 25% armor pierce against Beaconed targets
        if (hasCurio(attacker, ModItems.NIHILITY_SENTINEL_EYE.get())
            && NihilityRelicEffects.isBeaconed(target, now)) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * 0.75F);
        }

        // Nihility Eclipse Amulet: one Eclipse Ambush (+35% additive damage and +15 VoidPower)
        if (hasCurio(attacker, ModItems.NIHILITY_ECLIPSE_AMULET.get())) {
            long ambushUntil = attacker.getPersistentData().getLongOr(ECLIPSE_AMBUSH_UNTIL, 0L);
            if (ambushUntil > 0L && ambushUntil >= now) {
                attacker.getPersistentData().remove(ECLIPSE_AMBUSH_UNTIL);
                additiveBonus += 0.35F;
                int refund = 15;
                VoidPower.add(attacker, refund);
                NihilityVisualEffects.itemUse(attacker, NihilityVisualEffects.Burst.SHADOW);
                NihilityNetwork.sendCombatFeedback(attacker, CombatFeedbackPolicy.Kind.ECLIPSE_AMBUSH, refund, "");
            }
        }

        float multiplier = RelicBuildPolicy.combineAdditiveCurioBonus(additiveBonus);
        if (flatBonus > 0.0F || multiplier != 1.0F) {
            event.setAmount(event.getAmount() * multiplier + flatBonus);
        }
    }

    private static void damagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)
            || attacker.level().isClientSide() || event.getEntity() == attacker) {
            return;
        }

        LivingEntity target = event.getEntity();
        long now = attacker.level().getGameTime();

        markAttack(attacker, now);
        if (event.getHealthDamage() <= 0.0F) {
            return;
        }

        // Abyss Siphon Ring: 25% lifesteal (cap 25% max HP), overheal shield capped at 60% max HP
        if (hasCurio(attacker, ModItems.NIHILITY_SIPHON_RING.get())) {
            float[] healAndShield = RelicBuildPolicy.computeSiphonHealAndShield(
                event.getHealthDamage(),
                attacker.getHealth(),
                attacker.getMaxHealth(),
                NihilityRelicEffects.getActiveSoulShield(attacker));
            if (healAndShield[0] > 0.0F) {
                attacker.heal(healAndShield[0]);
            }
            if (healAndShield[1] > 0.0F) {
                NihilityRelicEffects.addSoulShield(attacker, healAndShield[1],
                    attacker.getMaxHealth() * RelicBuildPolicy.SIPHON_SHIELD_CAP, 20 * 14);
            }
            if ((healAndShield[0] > 0.0F || healAndShield[1] > 0.0F) && attacker.level() instanceof ServerLevel sl) {
                NihilityVisualEffects.abyssSiphonArc(sl, target, attacker);
                NihilityNetwork.syncHud(attacker);
            }
        }

        // Chaos Blood Ring: below 40% HP unleashes 3-block Chaos Splash (1s ICD)
        if (hasCurio(attacker, ModItems.NIHILITY_RING.get())
            && attacker.getHealth() <= attacker.getMaxHealth() * 0.40F
            && ready(attacker, BLOOD_SPLASH_READY_AT, now)
            && attacker.level() instanceof ServerLevel serverLevel) {
            attacker.getPersistentData().putLong(BLOOD_SPLASH_READY_AT, now + 20L);
            float splashDamage = Math.max(2.0F, event.getHealthDamage() * 0.35F);
            for (Entity nearby : serverLevel.getEntities(target, target.getBoundingBox().inflate(3.0),
                    candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
                if (nearby instanceof LivingEntity living && living != attacker && !attacker.isAlliedTo(living)
                    && EntityDamageSafety.canSafelyHurt(living)) {
                    living.hurtServer(serverLevel, attacker.damageSources().indirectMagic(attacker, attacker), splashDamage);
                }
            }
            NihilityVisualEffects.itemUse(attacker, NihilityVisualEffects.Burst.CHAOS);
        }

        // Void Rift Ring: extends Spatial Cut duration (+40%) and yanks struck enemies RIGHT ACROSS your nearest active 3D Spatial Cut!
        if (hasCurio(attacker, ModItems.NIHILITY_RIFT_RING.get())
            && ready(attacker, RIFT_RING_LAST_HIT, now)) {
            attacker.getPersistentData().putLong(RIFT_RING_LAST_HIT, now + 20L);
            Vec3 cutMid = (attacker.level() instanceof ServerLevel sl)
                ? SpatialSeveringManager.findNearestOwnerCutMidpoint(sl, attacker.getUUID(), target.position(), 12.0)
                : null;
            if (cutMid != null && attacker.level() instanceof ServerLevel sl) {
                Vec3 toCut = cutMid.subtract(target.position());
                Vec3 flat = new Vec3(toCut.x, 0.0, toCut.z);
                if (flat.lengthSqr() > 0.02) {
                    // Drive target past the cut plane so SpatialSeveringManager triggers real plane-crossing shear!
                    Vec3 impulse = flat.normalize().scale(Math.min(0.95, 0.48 + flat.length() * 0.14));
                    target.setDeltaMovement(impulse.x, Math.max(0.08, target.getDeltaMovement().y * 0.4), impulse.z);
                    target.hurtMarked = true;
                    NihilityVisualEffects.spellTrail(sl,
                        target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), cutMid, 0.24F, (byte) 0);
                }
            } else {
                Vec3 pull = attacker.position().subtract(target.position());
                if (pull.lengthSqr() > 0.04) {
                    target.setDeltaMovement(target.getDeltaMovement().scale(0.65)
                        .add(pull.normalize().scale(0.32)));
                    target.hurtMarked = true;
                }
            }
            NihilityRelicEffects.markEcho(target, 60);
            VoidPower.add(attacker, 3);
        }
    }

    private static void livingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        // Hostile kill rewards for Chaos Charm (+25% XP) & Trader Seal (20% bonus shard/emerald)
        if (!(entity instanceof Player) && entity.getType().getCategory() == MobCategory.MONSTER
            && event.getSource().getEntity() instanceof Player killer
            && entity.level() instanceof ServerLevel serverLevel) {
            if (hasCurio(killer, ModItems.NIHILITY_CHARM.get())) {
                int bonusXp = Math.max(2, Math.round(entity.getMaxHealth() * 0.12F));
                ExperienceOrb.award(serverLevel, entity.position(), bonusXp);
            }
            if (hasCurio(killer, ModItems.NIHILITY_TRADER_SEAL.get())
                && killer.getRandom().nextFloat() < 0.20F) {
                Item reward = killer.getRandom().nextBoolean() ? ModItems.NIHILITY_SHARD.get() : Items.EMERALD;
                serverLevel.addFreshEntity(new ItemEntity(
                    serverLevel, entity.getX(), entity.getY() + 0.5, entity.getZ(), new ItemStack(reward)));
            }
            return;
        }

        if (!(entity instanceof Player player)) {
            return;
        }

        long now = player.level().getGameTime();
        RelicBuildPolicy.DeathSaveChoice choice = RelicBuildPolicy.resolveDeathSave(
            hasCurio(player, ModItems.NIHILITY_CROWN.get()),
            ready(player, CROWN_READY_AT, now),
            VoidPower.get(player),
            hasCurio(player, ModItems.NIHILITY_SOUL_ANCHOR.get()),
            ready(player, SOUL_ANCHOR_READY_AT, now)
        );

        if (choice == RelicBuildPolicy.DeathSaveChoice.CHAOS_CROWN
            && VoidPower.tryConsume(player, RelicBuildPolicy.CHAOS_CROWN_ENERGY_COST)) {
            player.getPersistentData().putLong(CROWN_READY_AT, now + 20L * 120L);
            player.getPersistentData().putLong(CHAOS_OVERDRIVE_UNTIL, now + 20L * 8L);
            preventDeath(event, player, player.getMaxHealth() * 0.75F, player.getMaxHealth() * 0.50F, 80,
                "message.templenihility.nihility_crown");
            player.addEffect(new MobEffectInstance(ModEffects.MELT_INTO_NIHILITY, 180, 0, true, false, true));
            knockbackNearby(player, 6.0, 0.90, 12.0F, false);
            return;
        }

        if (choice == RelicBuildPolicy.DeathSaveChoice.SOUL_ANCHOR) {
            player.getPersistentData().putLong(SOUL_ANCHOR_READY_AT, now + 20L * 60L * 10L);
            preventDeath(event, player, player.getMaxHealth(), player.getMaxHealth() * 0.50F, 80,
                "message.templenihility.nihility_soul_anchor");
            knockbackNearby(player, 7.0, 0.85, 10.0F, false);
            applySlownessWave(player, 7.0, 80, 3);
        }
    }

    private static void preventDeath(LivingDeathEvent event, Player player, float health,
                                     float shield, int invulnTicks, String messageKey) {
        event.setCanceled(true);
        player.setHealth(Math.min(player.getMaxHealth(), health));
        player.clearFire();
        player.resetFallDistance();
        player.invulnerableTime = invulnTicks;
        NihilityRelicEffects.grantSoulShield(player, shield, 20 * 30);
        boolean isCrown = messageKey.equals("message.templenihility.nihility_crown");
        NihilityVisualEffects.itemUse(player, isCrown ? NihilityVisualEffects.Burst.CHAOS : NihilityVisualEffects.Burst.HEAL);
        NihilityNetwork.sendCombatFeedback(player,
            isCrown ? CombatFeedbackPolicy.Kind.CHAOS_CROWN : CombatFeedbackPolicy.Kind.SOUL_ANCHOR,
            isCrown ? -RelicBuildPolicy.CHAOS_CROWN_ENERGY_COST : 0, "");
    }

    private static void knockbackNearby(Player player, double radius, double force,
                                        float damage, boolean applySuppress) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        for (Entity entity : serverLevel.getEntities(player, player.getBoundingBox().inflate(radius),
                candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
            if (!(entity instanceof LivingEntity living) || player.isAlliedTo(living)) {
                continue;
            }
            Vec3 away = living.position().subtract(player.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1.0, 0.0, 0.0);
            living.setDeltaMovement(living.getDeltaMovement().add(dir.scale(force).add(0.0, 0.28, 0.0)));
            living.hurtMarked = true;
            if (damage > 0.0F && EntityDamageSafety.canSafelyHurt(living)) {
                living.hurtServer(serverLevel, player.damageSources().indirectMagic(player, player), damage);
            }
            if (applySuppress) {
                NihilityRelicEffects.suppress(living, 120);
            }
        }
    }

    private static void applySlownessWave(Player player, double radius, int durationTicks, int amplifier) {
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(radius),
                candidate -> candidate instanceof LivingEntity && candidate.isAlive() && !candidate.isSpectator())) {
            if (entity instanceof LivingEntity living && !player.isAlliedTo(living)) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, durationTicks, amplifier, true, false, true));
            }
        }
    }

    private static void markCombat(Player player, long now) {
        player.getPersistentData().putLong(LAST_COMBAT_TICK, now);
        player.getPersistentData().putLong(ECLIPSE_LAST_COMBAT_TICK, now);
    }

    private static void markAttack(Player player, long now) {
        markCombat(player, now);
        if (hasCurio(player, ModItems.NIHILITY_ECLIPSE_AMULET.get())) {
            player.removeEffect(ModEffects.INTO_NIHILITY);
        }
    }

    private static void refreshNightVision(LivingEntity entity) {
        MobEffectInstance nightVision = entity.getEffect(MobEffects.NIGHT_VISION);
        if (nightVision == null || (!nightVision.isInfiniteDuration() && nightVision.getDuration() < 320)) {
            entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 440, 0, true, false, true));
        }
    }

    private static boolean isOutOfCombat(Player player, long now) {
        long lastCombat = player.getPersistentData().getLongOr(LAST_COMBAT_TICK, -1000L);
        return now - lastCombat >= 120L;
    }

    private static boolean ready(Player player, String key, long now) {
        return player.getPersistentData().getLongOr(key, 0L) <= now;
    }

    private static boolean hasLantern(Player player) {
        return hasCurio(player, ModItems.NIHILITY_LANTERN.get());
    }

    public static boolean hasCurio(Player player, Item item) {
        return CuriosApi.getCuriosInventory(player)
            .flatMap(handler -> handler.findFirstCurio(stack -> stack.is(item)))
            .isPresent();
    }

    private static ICurioItem ring() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MAX_HEALTH,
                        new AttributeModifier(id("nihility_ring_health"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        "ring"
                    )
                    .withModifierAdded(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(id("nihility_ring_damage"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        "ring"
                    );
            }
        };
    }

    private static ICurioItem amulet() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide()) {
                    return;
                }
                if (entity.getTicksFrozen() > 0) {
                    entity.setTicksFrozen(0);
                }
                refreshNightVision(entity);
            }

            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.OXYGEN_BONUS,
                        new AttributeModifier(id("nihility_amulet_oxygen"), 3.0, AttributeModifier.Operation.ADD_VALUE),
                        "necklace"
                    )
                    .withModifierAdded(
                        Attributes.WATER_MOVEMENT_EFFICIENCY,
                        new AttributeModifier(id("nihility_amulet_water_move"), 0.45, AttributeModifier.Operation.ADD_VALUE),
                        "necklace"
                    )
                    .withModifierAdded(
                        Attributes.SUBMERGED_MINING_SPEED,
                        new AttributeModifier(id("nihility_amulet_submerged_mine"), 0.6, AttributeModifier.Operation.ADD_VALUE),
                        "necklace"
                    );
            }
        };
    }

    private static ICurioItem belt() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_belt_speed"), 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.STEP_HEIGHT,
                        new AttributeModifier(id("nihility_belt_step"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.FALL_DAMAGE_MULTIPLIER,
                        new AttributeModifier(id("nihility_belt_fall"), -0.40, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "belt"
                    );
            }
        };
    }

    private static ICurioItem cloak() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.onGround()) {
                    return;
                }
                boolean flying = entity instanceof Player p && p.getAbilities().flying;
                Vec3 movement = entity.getDeltaMovement();
                boolean slowFall = VoidPhaseStateResolver.shouldApplyCloakSlowFall(
                    false, flying, entity.noPhysics, entity.isInWater(),
                    entity.isFallFlying(), entity.onClimbable(), movement.y, entity.fallDistance);
                boolean glideActive = VoidPhaseStateResolver.shouldApplyCloakGlide(
                    false, flying, entity.noPhysics, entity.isInWater(),
                    entity.isFallFlying(), entity.onClimbable(),
                    entity.isShiftKeyDown(), movement.y, entity.fallDistance);
                if (!slowFall && !glideActive) {
                    return;
                }
                entity.resetFallDistance();
                // Apply smooth velocity damping ONLY on client (or non-player mobs) where live velocity is authoritative;
                // never send server ClientboundSetEntityMotionPacket on players (prevents horizontal rubberband yanking!).
                if (!entity.level().isClientSide() && entity instanceof Player) {
                    return;
                }
                double nextX = movement.x;
                double nextY = slowFall ? Math.max(movement.y, VoidPhaseStateResolver.CLOAK_SLOW_FALL_SPEED_CAP) : movement.y;
                double nextZ = movement.z;
                if (glideActive) {
                    Vec3 look = entity.getLookAngle();
                    Vec3 flat = new Vec3(look.x, 0.0, look.z);
                    if (flat.lengthSqr() > 1.0E-4) {
                        Vec3 glide = flat.normalize().scale(0.055);
                        nextX = Math.max(-0.55, Math.min(0.55, nextX + glide.x));
                        nextZ = Math.max(-0.55, Math.min(0.55, nextZ + glide.z));
                        nextY = Math.max(nextY, -0.24);
                    }
                }
                entity.setDeltaMovement(nextX, nextY, nextZ);
            }

            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.FALL_DAMAGE_MULTIPLIER,
                    new AttributeModifier(id("nihility_cloak_fall"), -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    "back"
                );
            }
        };
    }

    private static ICurioItem charm() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.LUCK,
                    new AttributeModifier(id("nihility_charm_luck"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                    "charm"
                );
            }
        };
    }

    private static ICurioItem magnet() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity instanceof Player player) {
                    MagnetManager.tick(player);
                }
            }
        };
    }

    private static ICurioItem regenerator() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide() || entity.getHealth() >= entity.getMaxHealth()) {
                    return;
                }
                if (entity.tickCount % 60 == 0) {
                    float fraction = entity.getHealth() < entity.getMaxHealth() * 0.50F ? 0.06F : 0.04F;
                    entity.heal(entity.getMaxHealth() * fraction);
                }
            }

            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.MAX_ABSORPTION,
                    new AttributeModifier(id("nihility_regenerator_absorption"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                    "ring"
                );
            }
        };
    }

    private static ICurioItem minerCharm() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MINING_EFFICIENCY,
                        new AttributeModifier(id("nihility_miner_efficiency"), 5.0, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.BLOCK_BREAK_SPEED,
                        new AttributeModifier(id("nihility_miner_break_speed"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "charm"
                    );
            }
        };
    }

    private static ICurioItem ward() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.ARMOR,
                        new AttributeModifier(id("nihility_ward_armor"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(id("nihility_ward_knockback"), 0.20, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    );
            }
        };
    }

    private static ICurioItem gauntlet() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(id("nihility_gauntlet_damage"), 1.5, AttributeModifier.Operation.ADD_VALUE),
                        "hands"
                    )
                    .withModifierAdded(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(id("nihility_gauntlet_speed"), 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        "hands"
                    )
                    .withModifierAdded(
                        Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(id("nihility_gauntlet_knockback"), 0.15, AttributeModifier.Operation.ADD_VALUE),
                        "hands"
                    );
            }
        };
    }

    private static ICurioItem hourglass() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity instanceof Player player && !entity.level().isClientSide() && entity.tickCount % 2 == 0) {
                    long now = player.level().getGameTime();
                    if (player.getPersistentData().getLongOr(HOURGLASS_LAST_TICK, -1L) != now) {
                        player.getPersistentData().putLong(HOURGLASS_LAST_TICK, now);
                        player.getCooldowns().tick();
                    }
                }
            }
        };
    }

    private static ICurioItem soulAnchor() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(id("nihility_soul_anchor_knockback"), 0.35, AttributeModifier.Operation.ADD_VALUE),
                    "charm"
                );
            }
        };
    }

    private static ICurioItem negativeMassCharm() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(id("nihility_negative_mass_knockback"), 0.20, AttributeModifier.Operation.ADD_VALUE),
                    "charm"
                );
            }
        };
    }

    private static ICurioItem lantern() {
        return new ICurioItem() {
            @Override
            public void onEquip(SlotContext slotContext, ItemStack oldStack, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity instanceof Player player && !player.level().isClientSide()) {
                    NihilityDynamicLight.update(player);
                    NihilityVisualEffects.lanternPulse(player);
                    player.sendOverlayMessage(Component.translatable("message.templenihility.nihility_lantern"));
                }
            }

            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide()) {
                    return;
                }
                if (entity instanceof Player player && entity.tickCount % 5 == 0) {
                    NihilityDynamicLight.update(player);
                }
            }

            @Override
            public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
                if (slotContext.entity() instanceof Player player) {
                    NihilityDynamicLight.clear(player);
                }
            }
        };
    }

    private static ICurioItem recoveryOrb() {
        return new ICurioItem() {};
    }

    private static ICurioItem riftRing() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(id("nihility_rift_ring_damage"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        "ring"
                    )
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_rift_ring_speed"), 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        "ring"
                    );
            }
        };
    }

    private static ICurioItem eclipseAmulet() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide()) {
                    return;
                }
                refreshNightVision(entity);
                if (!(entity instanceof Player player)) {
                    return;
                }
                long now = player.level().getGameTime();
                var data = player.getPersistentData();
                long lastCombatTick = data.getLongOr(ECLIPSE_LAST_COMBAT_TICK, 0L);
                if (lastCombatTick == 0L) {
                    data.putLong(ECLIPSE_LAST_COMBAT_TICK, now);
                    return;
                }
                if (player.tickCount % 10 == 0
                    && RelicBuildPolicy.shouldEnterEclipsePhase(now, lastCombatTick)
                    && !player.hasEffect(ModEffects.MELT_INTO_NIHILITY)) {
                    player.addEffect(new MobEffectInstance(ModEffects.INTO_NIHILITY, 220, 0, true, false, true));
                    data.putLong(ECLIPSE_AMBUSH_UNTIL, now + RelicBuildPolicy.ECLIPSE_AMBUSH_WINDOW_TICKS);
                }
            }
        };
    }

    private static ICurioItem aegisCharm() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.ARMOR,
                        new AttributeModifier(id("nihility_aegis_armor"), 2.5, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.MAX_HEALTH,
                        new AttributeModifier(id("nihility_aegis_health"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(id("nihility_aegis_knockback"), 0.25, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    );
            }
        };
    }

    private static ICurioItem wayfinder() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (!(entity instanceof Player player) || player.level().isClientSide() || player.tickCount % 20 != 0) {
                    return;
                }
                if (isOutOfCombat(player, player.level().getGameTime())) {
                    player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, true, false, true));
                }
            }

            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_wayfinder_speed_charm"), 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_wayfinder_speed_belt"), 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.FALL_DAMAGE_MULTIPLIER,
                        new AttributeModifier(id("nihility_wayfinder_fall_charm"), -0.50, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.FALL_DAMAGE_MULTIPLIER,
                        new AttributeModifier(id("nihility_wayfinder_fall_belt"), -0.50, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.LUCK,
                        new AttributeModifier(id("nihility_wayfinder_luck_charm"), 1.5, AttributeModifier.Operation.ADD_VALUE),
                        "charm"
                    )
                    .withModifierAdded(
                        Attributes.LUCK,
                        new AttributeModifier(id("nihility_wayfinder_luck_belt"), 1.5, AttributeModifier.Operation.ADD_VALUE),
                        "belt"
                    );
            }
        };
    }

    private static ICurioItem starCompass() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide() || entity.tickCount % 60 != 0) {
                    return;
                }
                for (Entity nearby : entity.level().getEntities(entity, entity.getBoundingBox().inflate(22.0),
                        target -> target instanceof LivingEntity && target.isAlive())) {
                    if (nearby instanceof LivingEntity living && !(living instanceof Player)) {
                        living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, true, false, true));
                        NihilityRelicEffects.markEcho(living, 120);
                    }
                }
            }
        };
    }

    private static ICurioItem crown() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MAX_HEALTH,
                        new AttributeModifier(id("nihility_crown_health"), 4.0, AttributeModifier.Operation.ADD_VALUE),
                        "head"
                    )
                    .withModifierAdded(
                        Attributes.LUCK,
                        new AttributeModifier(id("nihility_crown_luck"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        "head"
                    )
                    .withModifierAdded(
                        Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(id("nihility_crown_knockback"), 0.20, AttributeModifier.Operation.ADD_VALUE),
                        "head"
                    );
            }
        };
    }

    private static ICurioItem abyssMantle() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                boolean flying = entity instanceof Player p && p.getAbilities().flying;
                Vec3 movement = entity.getDeltaMovement();
                boolean slowFall = VoidPhaseStateResolver.shouldApplyAbyssMantleSlowFall(
                    entity.onGround(), flying, entity.noPhysics,
                    entity.isInWater(), entity.isFallFlying(), entity.onClimbable(),
                    entity.isShiftKeyDown(), movement.y, entity.fallDistance);
                if (entity.level().isClientSide()) {
                    // Client-authoritative smooth fall cap (preserves true horizontal sprint/jump momentum, zero yanking!)
                    if (slowFall) {
                        entity.setDeltaMovement(movement.x, VoidPhaseStateResolver.ABYSS_SLOW_FALL_SPEED_CAP, movement.z);
                        entity.resetFallDistance();
                    }
                    return;
                }
                if (entity instanceof Player player) {
                    var data = player.getPersistentData();
                    long now = player.level().getGameTime();
                    if (VoidPhaseStateResolver.shouldCancelPrimedAbyssSlam(
                        player.getAbilities().flying, player.noPhysics,
                        player.isInWater(), player.isFallFlying(), player.onClimbable())) {
                        data.remove(ABYSS_SLAM_PRIMED);
                    } else if (!player.onGround()) {
                        if (VoidPhaseStateResolver.canPrimeAbyssSlam(
                            false, player.getAbilities().flying, player.noPhysics,
                            player.isInWater(), player.isFallFlying(), player.onClimbable(),
                            player.isShiftKeyDown(), movement.y, player.fallDistance)) {
                            data.putBoolean(ABYSS_SLAM_PRIMED, true);
                        }
                    } else if (data.getBooleanOr(ABYSS_SLAM_PRIMED, false)) {
                        data.remove(ABYSS_SLAM_PRIMED);
                        if (ready(player, ABYSS_SLAM_READY_AT, now)) {
                            data.putLong(ABYSS_SLAM_READY_AT, now + 80L);
                            knockbackNearby(player, 5.0, 0.70, 8.0F, false);
                            if (player.level() instanceof ServerLevel sl) {
                                NihilityVisualEffects.abyssSlamWave(sl, player);
                            }
                            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.ABYSS_SLAM, 0, "");
                        }
                    }
                }
                // Server only resets fall distance when genuinely falling; NEVER call hurtMarked = true on players!
                if (slowFall || (!entity.onGround() && !entity.isShiftKeyDown() && entity.fallDistance >= VoidPhaseStateResolver.MIN_ABYSS_SLOW_FALL_DISTANCE)) {
                    entity.resetFallDistance();
                }
            }

            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MAX_HEALTH,
                        new AttributeModifier(id("nihility_abyss_mantle_health"), 3.0, AttributeModifier.Operation.ADD_VALUE),
                        "back"
                    )
                    .withModifierAdded(
                        Attributes.FALL_DAMAGE_MULTIPLIER,
                        new AttributeModifier(id("nihility_abyss_mantle_fall"), -0.65, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "back"
                    )
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_abyss_mantle_speed"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        "back"
                    )
                    .withModifierAdded(
                        Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(id("nihility_abyss_mantle_knockback"), 0.15, AttributeModifier.Operation.ADD_VALUE),
                        "back"
                    );
            }
        };
    }

    private static ICurioItem siphonRing() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(id("nihility_siphon_ring_damage"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        "ring"
                    )
                    .withModifierAdded(
                        Attributes.MAX_ABSORPTION,
                        new AttributeModifier(id("nihility_siphon_ring_absorption"), 4.0, AttributeModifier.Operation.ADD_VALUE),
                        "ring"
                    );
            }
        };
    }

    private static ICurioItem pearlBelt() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY
                    .withModifierAdded(
                        Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("nihility_pearl_belt_speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.STEP_HEIGHT,
                        new AttributeModifier(id("nihility_pearl_belt_step"), 1.1, AttributeModifier.Operation.ADD_VALUE),
                        "belt"
                    )
                    .withModifierAdded(
                        Attributes.JUMP_STRENGTH,
                        new AttributeModifier(id("nihility_pearl_belt_jump"), 0.16, AttributeModifier.Operation.ADD_VALUE),
                        "belt"
                    );
            }
        };
    }

    private static ICurioItem sentinelEye() {
        return new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity.level().isClientSide() || entity.tickCount % 50 != 0) {
                    return;
                }
                for (Entity nearby : entity.level().getEntities(entity, entity.getBoundingBox().inflate(26.0),
                        target -> target instanceof LivingEntity && target.isAlive())) {
                    if (nearby instanceof LivingEntity living && !(living instanceof Player)) {
                        living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false, true));
                        NihilityRelicEffects.markBeacon(living, 100);
                    }
                }
            }
        };
    }

    private static ICurioItem traderSeal() {
        return new ICurioItem() {
            @Override
            public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
                return CurioAttributeModifiers.EMPTY.withModifierAdded(
                    Attributes.LUCK,
                    new AttributeModifier(id("nihility_trader_seal_luck"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                    "charm"
                );
            }
        };
    }

    private static ICurioItem powerCharm() {
        return new ICurioItem() {
            @Override
            public void onEquip(SlotContext slotContext, ItemStack oldStack, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity instanceof Player player && !player.level().isClientSide()) {
                    VoidPower.syncArmorTooltipPower(player);
                    player.sendOverlayMessage(Component.translatable(
                        "message.templenihility.power_charm_equipped", VoidPower.getMax(player)));
                }
            }

            @Override
            public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
                if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
                    VoidPower.set(player, VoidPower.get(player));
                }
            }
        };
    }

    private static ICurioItem conduitCharm() {
        return new ICurioItem() {
            @Override
            public void onEquip(SlotContext slotContext, ItemStack oldStack, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (entity instanceof Player player && !player.level().isClientSide()) {
                    VoidPower.syncArmorTooltipPower(player);
                    player.sendOverlayMessage(Component.translatable(
                        "message.templenihility.conduit_charm_equipped", VoidPower.getMax(player)));
                }
            }

            @Override
            public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
                if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
                    VoidPower.set(player, VoidPower.get(player));
                }
            }

            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                if (!(entity instanceof Player player) || player.level().isClientSide() || player.tickCount % 20 != 0) {
                    return;
                }
                transferWithNearbyCells(player);
            }
        };
    }

    private static void transferWithNearbyCells(Player player) {
        BlockPos base = player.blockPosition();
        int range = 4;
        int perSecond = 24;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-range, -range, -range), base.offset(range, range, range))) {
            if (!(player.level().getBlockEntity(pos) instanceof NihilityEnergyCellBlockEntity cell)) {
                continue;
            }
            if (player.isShiftKeyDown()) {
                int extracted = Math.min(perSecond, VoidPower.get(player));
                if (extracted <= 0) {
                    return;
                }
                int accepted = cell.addEnergy(extracted);
                if (accepted > 0) {
                    VoidPower.tryConsume(player, accepted);
                    return;
                }
            } else {
                int need = VoidPower.getMax(player) - VoidPower.get(player);
                if (need <= 0) {
                    return;
                }
                int extracted = cell.extractEnergy(Math.min(perSecond, need));
                if (extracted > 0) {
                    VoidPower.add(player, extracted);
                    return;
                }
            }
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, path);
    }

    private static void notifyTriggered(LivingEntity entity, String messageKey, NihilityVisualEffects.Burst burst) {
        if (entity instanceof Player player && !player.level().isClientSide()) {
            player.sendOverlayMessage(Component.translatable(messageKey));
            NihilityVisualEffects.itemUse(player, burst);
        }
    }

    private CuriosCompat() {
    }
}
