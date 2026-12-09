package com.templenihility.effect;

import com.templenihility.TempleNihilityMod;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModEffects;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.world.NihilityVisualEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class VoidPhaseEvents {
    private static final String ACTIVE_KEY = TempleNihilityMod.MOD_ID + ".VoidPhaseActive";
    private static final String PREV_MAYFLY_KEY = TempleNihilityMod.MOD_ID + ".VoidPhasePrevMayfly";
    private static final String PREV_FLYING_KEY = TempleNihilityMod.MOD_ID + ".VoidPhasePrevFlying";
    private static final String PREV_NO_GRAVITY_KEY = TempleNihilityMod.MOD_ID + ".VoidPhasePrevNoGravity";
    private static final String PREV_NO_PHYSICS_KEY = TempleNihilityMod.MOD_ID + ".VoidPhasePrevNoPhysics";
    private static final String PREV_INVISIBLE_KEY = TempleNihilityMod.MOD_ID + ".VoidPhasePrevInvisible";
    private static final String WEAK_ACTIVE_KEY = TempleNihilityMod.MOD_ID + ".WeakVoidPhaseActive";
    private static final String WEAK_PREV_INVISIBLE_KEY = TempleNihilityMod.MOD_ID + ".WeakVoidPhasePrevInvisible";
    private static final String PHASE_PREV_INVISIBLE_KEY = TempleNihilityMod.MOD_ID + ".PhasePrevInvisible";
    private static final Set<UUID> CLIENT_PHASED_PLAYERS = new HashSet<>();

    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        boolean fullPhase = hasFullPhase(player);
        boolean weakPhase = hasWeakPhase(player);

        if (player.level().isClientSide()) {
            updateClientCollisionState(player, fullPhase);
            if (fullPhase || weakPhase) {
                player.setInvisible(true);
                player.clearFire();
                player.resetFallDistance();
            }
            return;
        }

        rememberPhaseInvisibility(player);
        if (fullPhase) {
            if (!isPhaseActive(player)) {
                rememberAbilities(player);
            }
            applyServerFullPhase(player);
            clearNearbyMobTargets(player);
            keepAboveVoidFloor(player);
            if (player.tickCount % 28 == 0
                && (player.getDeltaMovement().horizontalDistanceSqr() > 0.0025 || player.tickCount % 84 == 0)) {
                NihilityVisualEffects.voidPhaseTrail(player);
            }
        } else if (isPhaseActive(player)) {
            restoreAbilities(player);
        }

        updateWeakPhaseInvisibility(player, weakPhase, fullPhase);
        if (weakPhase && !fullPhase) {
            clearNearbyMobTargets(player);
        }

        if (fullPhase || weakPhase) {
            player.clearFire();
            player.resetFallDistance();
        } else {
            player.getPersistentData().remove(PHASE_PREV_INVISIBLE_KEY);
        }
    }

    public static void incomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker
            && !attacker.level().isClientSide()
            && attacker.hasEffect(ModEffects.INTO_NIHILITY)) {
            breakIntoPhase(attacker);
        }

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        boolean fullPhase = hasFullPhase(player);
        if (hasWeakPhase(player) && !isEnvironmental(event.getSource())) {
            player.removeEffect(ModEffects.HIDDEN_IN_NIHILITY);
            restoreWeakPhaseInvisibility(player, fullPhase);
        }

        if (fullPhase) {
            event.setCanceled(true);
            event.setInvulnerabilityTicks(20);
            return;
        }

        if (hasWeakPhase(player) && isEnvironmental(event.getSource())) {
            event.setCanceled(true);
            event.setInvulnerabilityTicks(10);
        }
    }

    public static void invulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player player && hasFullPhase(player)) {
            event.setInvulnerable(true);
        } else if (entity instanceof Player player
            && hasWeakPhase(player)
            && isEnvironmental(event.getSource())) {
            event.setInvulnerable(true);
        }
    }

    public static void targetChange(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (!(target instanceof Player player)) {
            return;
        }
        if (hasFullPhase(player)) {
            event.setNewAboutToBeSetTarget(null);
        } else if (hasWeakPhase(player)
            && (player.isShiftKeyDown() || event.getEntity().distanceTo(player) > 5.0F)) {
            event.setCanceled(true);
            if (event.getEntity() instanceof Mob mob && mob.getTarget() == player) {
                mob.setTarget(null);
            }
        }
    }

    public static void attackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            if (player.hasEffect(ModEffects.INTO_NIHILITY)) {
                breakIntoPhase(player);
            }
            if (hasWeakPhase(player)) {
                player.removeEffect(ModEffects.HIDDEN_IN_NIHILITY);
                restoreWeakPhaseInvisibility(player, hasFullPhase(player));
            }
        }

        if (event.getTarget() instanceof Player target && hasFullPhase(target)) {
            event.setCanceled(true);
        }
    }

    public static void entityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof Player target && hasFullPhase(target)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    public static void entityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof Player target && hasFullPhase(target)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    public static void projectileImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit
            && hit.getEntity() instanceof Player player
            && hasFullPhase(player)) {
            event.setCanceled(true);
        }
    }

    public static boolean hasFullPhase(Player player) {
        return player.hasEffect(ModEffects.INTO_NIHILITY)
            || player.hasEffect(ModEffects.MELT_INTO_NIHILITY);
    }

    public static boolean hasWeakPhase(Player player) {
        return player.hasEffect(ModEffects.HIDDEN_IN_NIHILITY);
    }

    public static boolean hasAnyPhase(Player player) {
        return hasFullPhase(player) || hasWeakPhase(player);
    }

    public static void rememberPhaseInvisibility(Player player) {
        var data = player.getPersistentData();
        if (hasAnyPhase(player) && data.getIntOr(PHASE_PREV_INVISIBLE_KEY, -1) == -1) {
            data.putInt(PHASE_PREV_INVISIBLE_KEY,
                player.isInvisible() && !player.hasEffect(MobEffects.INVISIBILITY) ? 1 : 0);
        }
    }

    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        resetServerSnapshot(event.getEntity());
        NihilityNetwork.syncHud(event.getEntity());
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        resetServerSnapshot(event.getEntity());
        CLIENT_PHASED_PLAYERS.remove(event.getEntity().getUUID());
    }

    public static void playerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        resetServerSnapshot(event.getEntity());
        NihilityNetwork.syncHud(event.getEntity());
    }

    public static void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        resetServerSnapshot(event.getEntity());
        NihilityNetwork.syncHud(event.getEntity());
    }

    public static void playerChangeGameMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        resetServerSnapshot(event.getEntity());
    }

    public static void playerCloned(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        boolean originalWasPhased = isPhaseActive(original);
        resetServerSnapshot(original);
        clearSnapshot(event.getEntity());
        VoidPower.copyOnClone(original, event.getEntity(), event.isWasDeath());
        if (originalWasPhased && !event.getEntity().level().isClientSide()) {
            Player player = event.getEntity();
            player.noPhysics = player.isSpectator();
            player.setNoGravity(false);
            player.setInvisible(player.hasEffect(MobEffects.INVISIBILITY));
        }
    }

    private static void applyServerFullPhase(Player player) {
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setInvisible(true);
        Abilities abilities = player.getAbilities();
        boolean abilitiesChanged = !abilities.mayfly || !abilities.flying;
        abilities.mayfly = true;
        abilities.flying = true;
        if (abilitiesChanged) {
            player.onUpdateAbilities();
        }
        player.clearFire();
        player.resetFallDistance();
    }

    private static void breakIntoPhase(Player player) {
        if (!player.hasEffect(ModEffects.INTO_NIHILITY)
            || player.hasEffect(ModEffects.MELT_INTO_NIHILITY)) {
            return;
        }
        player.removeEffect(ModEffects.INTO_NIHILITY);
        restoreAbilities(player);
        player.sendOverlayMessage(Component.translatable("message.templenihility.into_nihility_broken"));
    }

    private static void keepAboveVoidFloor(Player player) {
        if (player.getY() < player.level().getMinY() + 2.0) {
            Vec3 movement = player.getDeltaMovement();
            player.setDeltaMovement(movement.x, Math.max(0.1, movement.y), movement.z);
        }
    }

    private static void updateWeakPhaseInvisibility(Player player, boolean weakPhase, boolean fullPhase) {
        var data = player.getPersistentData();
        boolean weakPhaseActive = data.getIntOr(WEAK_ACTIVE_KEY, 0) == 1;

        if (weakPhase && !fullPhase) {
            if (!weakPhaseActive) {
                data.putInt(WEAK_ACTIVE_KEY, 1);
                int baseline = data.getIntOr(PHASE_PREV_INVISIBLE_KEY,
                    player.isInvisible() && !player.hasEffect(MobEffects.INVISIBILITY) ? 1 : 0);
                data.putInt(WEAK_PREV_INVISIBLE_KEY, baseline);
            }
            player.setInvisible(true);
        } else if (weakPhaseActive && !fullPhase) {
            restoreWeakPhaseInvisibility(player, false);
        }
    }

    private static void restoreWeakPhaseInvisibility(Player player, boolean fullPhase) {
        var data = player.getPersistentData();
        if (fullPhase || data.getIntOr(WEAK_ACTIVE_KEY, 0) != 1) {
            return;
        }
        boolean wasInvisible = data.getIntOr(WEAK_PREV_INVISIBLE_KEY, 0) == 1;
        player.setInvisible(VoidPhaseStateResolver.restoreWeakInvisibility(
            wasInvisible,
            player.hasEffect(MobEffects.INVISIBILITY)
        ));
        data.remove(WEAK_ACTIVE_KEY);
        data.remove(WEAK_PREV_INVISIBLE_KEY);
    }

    private static void rememberAbilities(Player player) {
        var data = player.getPersistentData();
        Abilities abilities = player.getAbilities();
        boolean baselineInvisible = data.getIntOr(PHASE_PREV_INVISIBLE_KEY,
            player.isInvisible() && !player.hasEffect(MobEffects.INVISIBILITY) ? 1 : 0) == 1;
        var snapshot = new VoidPhaseStateResolver.Snapshot(
            abilities.mayfly,
            abilities.flying,
            player.isNoGravity(),
            player.noPhysics,
            baselineInvisible
        );
        data.putInt(ACTIVE_KEY, 1);
        data.putInt(PREV_MAYFLY_KEY, snapshot.mayFly() ? 1 : 0);
        data.putInt(PREV_FLYING_KEY, snapshot.flying() ? 1 : 0);
        data.putInt(PREV_NO_GRAVITY_KEY, snapshot.noGravity() ? 1 : 0);
        data.putInt(PREV_NO_PHYSICS_KEY, snapshot.noPhysics() ? 1 : 0);
        data.putInt(PREV_INVISIBLE_KEY, snapshot.invisible() ? 1 : 0);
    }

    private static void restoreAbilities(Player player) {
        if (!isPhaseActive(player)) {
            return;
        }

        var data = player.getPersistentData();
        Abilities abilities = player.getAbilities();
        var snapshot = new VoidPhaseStateResolver.Snapshot(
            data.getIntOr(PREV_MAYFLY_KEY, 0) == 1,
            data.getIntOr(PREV_FLYING_KEY, 0) == 1,
            data.getIntOr(PREV_NO_GRAVITY_KEY, 0) == 1,
            data.getIntOr(PREV_NO_PHYSICS_KEY, 0) == 1,
            data.getIntOr(PREV_INVISIBLE_KEY, 0) == 1
        );
        var restored = VoidPhaseStateResolver.resolve(
            snapshot,
            player.isSpectator(),
            abilities.mayfly,
            abilities.flying,
            player.hasEffect(MobEffects.INVISIBILITY)
        );

        player.noPhysics = restored.noPhysics();
        ensureSafeExitPosition(player);
        player.setNoGravity(restored.noGravity());
        player.setInvisible(restored.invisible());
        boolean abilitiesChanged = abilities.mayfly != restored.mayFly()
            || abilities.flying != restored.flying();
        abilities.mayfly = restored.mayFly();
        abilities.flying = restored.flying();
        if (abilitiesChanged) {
            player.onUpdateAbilities();
        }
        clearSnapshot(player);
    }

    private static boolean isPhaseActive(Player player) {
        return player.getPersistentData().getIntOr(ACTIVE_KEY, 0) == 1;
    }

    private static void resetServerSnapshot(Player player) {
        if (!player.level().isClientSide()) {
            if (isPhaseActive(player)) {
                restoreAbilities(player);
            }
            restoreWeakPhaseInvisibility(player, false);
        }
    }

    private static void clearSnapshot(Player player) {
        var data = player.getPersistentData();
        data.remove(ACTIVE_KEY);
        data.remove(PREV_MAYFLY_KEY);
        data.remove(PREV_FLYING_KEY);
        data.remove(PREV_NO_GRAVITY_KEY);
        data.remove(PREV_NO_PHYSICS_KEY);
        data.remove(PREV_INVISIBLE_KEY);
    }

    private static void updateClientCollisionState(Player player, boolean fullPhase) {
        UUID playerId = player.getUUID();
        if (fullPhase) {
            CLIENT_PHASED_PLAYERS.add(playerId);
            player.noPhysics = true;
            player.setNoGravity(true);
        } else if (CLIENT_PHASED_PLAYERS.remove(playerId)) {
            player.noPhysics = player.isSpectator();
            if (!player.isSpectator()) {
                player.setNoGravity(false);
            }
        }
    }

    private static void clearNearbyMobTargets(Player player) {
        if (player.level().isClientSide()
            || (hasFullPhase(player) && player.tickCount % 10 != 0)) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0))) {
            if (mob.getTarget() == player && (hasFullPhase(player)
                || player.isShiftKeyDown() || mob.distanceTo(player) > 5.0F)) {
                mob.setTarget(null);
            }
        }
    }

    private static void ensureSafeExitPosition(Player player) {
        boolean deflatedClear = player.level().noCollision(
            player, player.getBoundingBox().deflate(VoidPhaseStateResolver.EXIT_COLLISION_DEFLATE));
        if (!VoidPhaseStateResolver.shouldRelocateOnPhaseExit(
            player.noPhysics, player.level().isClientSide(), deflatedClear)) {
            return;
        }

        var dims = player.getDimensions(player.getPose());
        double exactX = player.getX();
        double exactY = player.getY();
        double exactZ = player.getZ();
        int minY = player.level().getMinY();
        int maxY = minY + player.level().getHeight() - 2;

        // First try pure vertical lifts at the player's exact (X, Z) so exiting a floor/slab
        // never snaps the player horizontally to a block center (x + 0.5, z + 0.5).
        for (double lift : VoidPhaseStateResolver.EXACT_XZ_VERTICAL_LIFTS) {
            double tryY = exactY + lift;
            if (tryY < minY || tryY > maxY) {
                continue;
            }
            AABB lifted = dims.makeBoundingBox(exactX, tryY, exactZ)
                .deflate(VoidPhaseStateResolver.EXIT_COLLISION_DEFLATE);
            if (player.level().noCollision(player, lifted)) {
                player.teleportTo(exactX, tryY, exactZ);
                return;
            }
        }

        BlockPos origin = BlockPos.containing(player.position());
        List<BlockPos> candidates = new ArrayList<>();
        for (int dy = -6; dy <= 6; dy++) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= 36) {
                        candidates.add(origin.offset(dx, dy, dz));
                    }
                }
            }
        }
        candidates.sort(Comparator
            .comparingInt((BlockPos pos) -> pos.getY() > origin.getY() ? 0 : pos.getY() == origin.getY() ? 1 : 2)
            .thenComparingDouble(pos -> pos.distToCenterSqr(player.position())));

        for (BlockPos candidate : candidates) {
            double x = candidate.getX() + 0.5;
            double y = candidate.getY();
            double z = candidate.getZ() + 0.5;
            if (y < minY || y > maxY || !player.level().hasChunkAt(candidate)) {
                continue;
            }
            AABB candidateBox = dims.makeBoundingBox(x, y, z)
                .deflate(VoidPhaseStateResolver.EXIT_COLLISION_DEFLATE);
            if (player.level().noCollision(player, candidateBox)) {
                player.teleportTo(x, y, z);
                return;
            }
        }
    }

    private static boolean isEnvironmental(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || source.getEntity() != null
            || source.getDirectEntity() != null
            || source.is(DamageTypeTags.IS_PROJECTILE)
            || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return true;
    }

    private VoidPhaseEvents() {
    }
}
