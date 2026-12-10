package com.templenihility.stasis;

import com.templenihility.TempleNihilityMod;
import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.effect.VoidPhaseEvents;
import com.templenihility.entity.NihilityEnvoy;
import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModParticles;
import com.templenihility.item.NihilityArmorEvents;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.StasisZoneSyncPayload;
import com.templenihility.energy.VoidPower;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Server-side timeless Void Stasis simulation engine.
 *
 * <p>Holds active timed stasis lenses/boss zones and redstone/right-click Stasis Anchors.
 * Entities inside any zone preserve their momentum, gravity flag, falling-block timer,
 * item lifetime, and fire duration; the exact tick they exit or the zone closes, their
 * original velocity resumes seamlessly.
 *
 * <p>Also automatically wakes up active Stasis Anchors embedded in naturally generated
 * Wilderness Stasis Remnants (or reloaded chunks) when players walk near, and syncs
 * active zone geometries to nearby clients for 3D world-space Spatial Distortion rendering.
 */
public final class VoidStasisManager {
    private static final Map<ResourceKey<Level>, List<TimedZone>> TIMED_ZONES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Double>> ANCHOR_ZONES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<UUID, FrozenRecord>> FROZEN = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SYNCED_COUNT = new HashMap<>();
    private static final Set<ResourceKey<Level>> DIRTY_SYNC_DIMS = new HashSet<>();
    private static final Set<UUID> AFFECTED_PLAYERS = new HashSet<>();
    private static final Identifier PLAYER_STASIS_MOVE_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_player_move");
    private static final Identifier PLAYER_STASIS_JUMP_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_player_jump");
    private static final Identifier PLAYER_STASIS_ATTACK_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_player_attack");
    private static final Identifier PLAYER_STASIS_BREAK_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_player_break");
    private static final Identifier PLAYER_STASIS_GRAVITY_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_player_gravity");

    private VoidStasisManager() {
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double radius, int durationTicks) {
        addTimedZone(level, center, radius, durationTicks, SpatialDistortionPolicy.KIND_LENS);
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double radius, int durationTicks, byte kind) {
        addDynamicTimedZone(level, center, radius, radius, durationTicks, kind);
    }

    public static void addDynamicTimedZone(ServerLevel level, Vec3 center, double startRadius, double endRadius,
                                           int durationTicks, byte kind) {
        if (durationTicks <= 0 || (startRadius <= 0.0 && endRadius <= 0.0)) {
            return;
        }
        List<TimedZone> list = TIMED_ZONES.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
        if (list.size() >= VoidStasisPolicy.MAX_ZONES_PER_LEVEL) {
            list.remove(0);
        }
        long createdAt = level.getGameTime();
        long expiresAt = createdAt + durationTicks;
        list.add(new TimedZone(center, startRadius, endRadius, createdAt, expiresAt, kind));
        DIRTY_SYNC_DIMS.add(level.dimension());
    }

    public static void registerAnchor(ServerLevel level, BlockPos pos, double radius) {
        Double prev = ANCHOR_ZONES.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(pos.immutable(), radius);
        if (prev == null || Double.compare(prev, radius) != 0) {
            DIRTY_SYNC_DIMS.add(level.dimension());
        }
    }

    public static void unregisterAnchor(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Double> map = ANCHOR_ZONES.get(level.dimension());
        if (map != null && map.remove(pos) != null) {
            DIRTY_SYNC_DIMS.add(level.dimension());
        }
    }

    public static boolean isPositionInStasis(ServerLevel level, Vec3 pos) {
        ResourceKey<Level> dim = level.dimension();
        List<TimedZone> timed = TIMED_ZONES.get(dim);
        if (timed != null) {
            long now = level.getGameTime();
            for (TimedZone z : timed) {
                if (now <= z.expiresAt
                    && SpatialDistortionPolicy.doesKindApplyStasis(z.kind)
                    && VoidStasisPolicy.isInsideSphere(
                        z.center.x, z.center.y, z.center.z, pos.x, pos.y, pos.z, z.radiusAt(now))) {
                    return true;
                }
            }
        }
        Map<BlockPos, Double> anchors = ANCHOR_ZONES.get(dim);
        if (anchors != null) {
            for (Map.Entry<BlockPos, Double> e : anchors.entrySet()) {
                BlockPos p = e.getKey();
                if (VoidStasisPolicy.isInsideSphere(
                        p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, pos.x, pos.y, pos.z, e.getValue())) {
                    return true;
                }
            }
        }
        return false;
    }


    public static VoidStasisPolicy.StasisImprintResult tryStasisImprint(ServerLevel level, Player player) {
        Vec3 pos = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        boolean inStasis = isPositionInStasis(level, pos);
        int frozenNearby = 0;
        if (inStasis) {
            Map<UUID, FrozenRecord> frozenMap = FROZEN.get(level.dimension());
            if (frozenMap != null && !frozenMap.isEmpty()) {
                double maxDistSq = VoidStasisPolicy.STASIS_IMPRINT_SEARCH_RADIUS * VoidStasisPolicy.STASIS_IMPRINT_SEARCH_RADIUS;
                for (FrozenRecord rec : frozenMap.values()) {
                    double dx = rec.frozenX - pos.x;
                    double dy = rec.frozenY - pos.y;
                    double dz = rec.frozenZ - pos.z;
                    if (dx * dx + dy * dy + dz * dz <= maxDistSq) {
                        frozenNearby++;
                    }
                }
            }
        }
        boolean canPay = player.getAbilities().instabuild
            || VoidPower.get(player) >= VoidStasisPolicy.STASIS_IMPRINT_ENERGY_COST;
        VoidStasisPolicy.StasisImprintResult result =
            VoidStasisPolicy.evaluateStasisImprint(inStasis, frozenNearby, canPay);
        if (result == VoidStasisPolicy.StasisImprintResult.SUCCESS && !player.getAbilities().instabuild) {
            if (!VoidPower.tryConsume(player, VoidStasisPolicy.STASIS_IMPRINT_ENERGY_COST)) {
                return VoidStasisPolicy.StasisImprintResult.INSUFFICIENT_ENERGY;
            }
        }
        return result;
    }

    public static boolean isEntityFrozen(Entity entity) {
        if (entity == null || entity.level().isClientSide()) {
            return false;
        }
        Map<UUID, FrozenRecord> frozenMap = FROZEN.get(entity.level().dimension());
        return frozenMap != null && frozenMap.containsKey(entity.getUUID());
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (AFFECTED_PLAYERS.remove(player.getUUID())) {
            clearPlayerStasisModifiers(player);
        }
        LAST_SYNCED_COUNT.remove(player.getUUID());
    }

    public static void serverStopping(ServerStoppingEvent event) {
        TIMED_ZONES.clear();
        ANCHOR_ZONES.clear();
        FROZEN.clear();
        LAST_SYNCED_COUNT.clear();
        DIRTY_SYNC_DIMS.clear();
        AFFECTED_PLAYERS.clear();
        StasisTransmutationEngine.clearAll();
    }

    public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        long now = level.getGameTime();

        // Auto-wake naturally generated Wilderness Stasis Remnants & reloaded Stasis Anchors near players
        if (now % 40L == 0L && !level.players().isEmpty()) {
            discoverNearbyWorldgenAnchors(level);
        }

        List<ActiveZone> activeZones = collectAndPruneZones(level, dim, now);

        // Sync immediately on zone creation/removal/expiry (0-tick latency) plus periodic 10-tick refresh
        boolean dirty = DIRTY_SYNC_DIMS.remove(dim);
        long syncInterval = hasDynamicTimedZone(dim) ? 2L : 10L;
        if ((dirty || now % syncInterval == 0L) && !level.players().isEmpty()) {
            syncZonesToPlayers(level, activeZones);
        }

        updatePlayersInStasis(level, activeZones, now);

        Map<UUID, FrozenRecord> frozenMap = FROZEN.computeIfAbsent(dim, k -> new HashMap<>());
        if (activeZones.isEmpty() && frozenMap.isEmpty()) {
            StasisTransmutationEngine.tickDimension(level, List.of(), now);
            return;
        }

        Set<UUID> touchedThisTick = new HashSet<>();
        List<StasisTransmutationEngine.ZoneSnapshot> transmutationZones = new ArrayList<>();
        for (ActiveZone zone : activeZones) {
            if (!SpatialDistortionPolicy.doesKindApplyStasis(zone.kind)) {
                continue;
            }
            if (now % 5L == 0L) {
                emitRefractionBoundary(level, zone, now);
            }
            List<ItemEntity> zoneItems = new ArrayList<>();
            boolean zoneHasNonItemFrozen = false;
            AABB box = new AABB(
                zone.center.x - zone.radius, zone.center.y - zone.radius, zone.center.z - zone.radius,
                zone.center.x + zone.radius, zone.center.y + zone.radius, zone.center.z + zone.radius);
            List<Entity> candidates = level.getEntities((Entity) null, box, Entity::isAlive);
            for (Entity entity : candidates) {
                if (!VoidStasisPolicy.isInsideSphere(
                        zone.center.x, zone.center.y, zone.center.z,
                        entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                        zone.radius)) {
                    continue;
                }
                boolean isNihilityBoss = VoidStasisPolicy.isStasisImmuneNihilityEntity(
                    entity instanceof NihilitySaint || entity instanceof NihilityGrandEnvoy,
                    entity instanceof NihilityEnvoy);
                boolean isMob = entity instanceof Mob;
                if (VoidStasisPolicy.shouldApplyDomainViscosity(zone.kind, isMob, isNihilityBoss)) {
                    applyDomainViscosityFrame(level, (Mob) entity, zone.kind, now);
                    continue;
                }
                boolean allowMobFreeze = isMob && VoidStasisPolicy.shouldHardFreezeMobInZone(zone.kind, isNihilityBoss);
                boolean shouldFreeze = VoidStasisPolicy.shouldFreezeEntityType(
                    entity instanceof Player,
                    entity.isSpectator(),
                    entity instanceof Projectile,
                    entity instanceof FallingBlockEntity,
                    entity instanceof ItemEntity,
                    allowMobFreeze,
                    isNihilityBoss);
                if (!shouldFreeze) {
                    continue;
                }
                UUID id = entity.getUUID();
                touchedThisTick.add(id);
                FrozenRecord record = frozenMap.get(id);
                if (record == null) {
                    record = captureRecord(entity, now);
                    frozenMap.put(id, record);
                }
                applyStasisFrame(level, entity, record, now);
                if (entity instanceof ItemEntity itemEntity) {
                    zoneItems.add(itemEntity);
                } else {
                    zoneHasNonItemFrozen = true;
                }
            }
            String zoneKey = StasisTransmutationPolicy.computeZoneKey(zone.center.x, zone.center.y, zone.center.z);
            transmutationZones.add(new StasisTransmutationEngine.ZoneSnapshot(
                zoneKey, zone.center, zone.radius, zoneItems, zoneHasNonItemFrozen));
        }

        StasisTransmutationEngine.tickDimension(level, transmutationZones, now);

        // Release any entity that exited all stasis zones or whose zone expired/deactivated
        Iterator<Map.Entry<UUID, FrozenRecord>> it = frozenMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, FrozenRecord> entry = it.next();
            if (touchedThisTick.contains(entry.getKey())) {
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (entity != null && entity.isAlive()) {
                releaseEntity(level, entity, entry.getValue());
            }
            it.remove();
        }
    }

    private static void discoverNearbyWorldgenAnchors(ServerLevel level) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Map<BlockPos, Double> anchors = ANCHOR_ZONES.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        for (ServerPlayer player : level.players()) {
            BlockPos center = player.blockPosition();
            for (int dx = -VoidStasisPolicy.ANCHOR_DISCOVERY_XZ; dx <= VoidStasisPolicy.ANCHOR_DISCOVERY_XZ; dx++) {
                for (int dz = -VoidStasisPolicy.ANCHOR_DISCOVERY_XZ; dz <= VoidStasisPolicy.ANCHOR_DISCOVERY_XZ; dz++) {
                    for (int dy = VoidStasisPolicy.ANCHOR_DISCOVERY_MIN_Y; dy <= VoidStasisPolicy.ANCHOR_DISCOVERY_MAX_Y; dy++) {
                        cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (!level.isLoaded(cursor)) {
                            continue;
                        }
                        BlockState state = level.getBlockState(cursor);
                        if (state.getBlock() instanceof StasisAnchorBlock && state.getValue(StasisAnchorBlock.ACTIVE)) {
                            anchors.putIfAbsent(cursor.immutable(), VoidStasisPolicy.ANCHOR_RADIUS);
                        }
                    }
                }
            }
        }
    }

    private static void syncZonesToPlayers(ServerLevel level, List<ActiveZone> activeZones) {
        double rangeSq = SpatialDistortionPolicy.SYNC_RANGE_BLOCKS * SpatialDistortionPolicy.SYNC_RANGE_BLOCKS;
        for (ServerPlayer player : level.players()) {
            List<StasisZoneSyncPayload.ZoneEntry> nearby = new ArrayList<>();
            for (ActiveZone zone : activeZones) {
                double dx = zone.center.x - player.getX();
                double dy = zone.center.y - player.getY();
                double dz = zone.center.z - player.getZ();
                if (dx * dx + dy * dy + dz * dz <= rangeSq) {
                    nearby.add(new StasisZoneSyncPayload.ZoneEntry(
                        zone.center.x, zone.center.y, zone.center.z, (float) zone.radius, zone.kind));
                    if (nearby.size() >= SpatialDistortionPolicy.MAX_SYNCED_ZONES) {
                        break;
                    }
                }
            }
            int prev = LAST_SYNCED_COUNT.getOrDefault(player.getUUID(), 0);
            if (!nearby.isEmpty() || prev > 0) {
                NihilityNetwork.syncStasisZones(player, nearby);
                LAST_SYNCED_COUNT.put(player.getUUID(), nearby.size());
            }
        }
    }

    private static List<ActiveZone> collectAndPruneZones(ServerLevel level, ResourceKey<Level> dim, long now) {
        List<ActiveZone> active = new ArrayList<>();

        List<TimedZone> timed = TIMED_ZONES.get(dim);
        if (timed != null) {
            Iterator<TimedZone> it = timed.iterator();
            while (it.hasNext()) {
                TimedZone z = it.next();
                if (now > z.expiresAt) {
                    it.remove();
                    DIRTY_SYNC_DIMS.add(dim);
                } else {
                    active.add(new ActiveZone(z.center, z.radiusAt(now), z.kind));
                }
            }
        }

        Map<BlockPos, Double> anchors = ANCHOR_ZONES.get(dim);
        if (anchors != null) {
            Iterator<Map.Entry<BlockPos, Double>> it = anchors.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<BlockPos, Double> e = it.next();
                BlockPos pos = e.getKey();
                if (!level.isLoaded(pos)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (!(state.getBlock() instanceof StasisAnchorBlock) || !state.getValue(StasisAnchorBlock.ACTIVE)) {
                    it.remove();
                    DIRTY_SYNC_DIMS.add(dim);
                    continue;
                }
                active.add(new ActiveZone(Vec3.atCenterOf(pos), e.getValue(), SpatialDistortionPolicy.KIND_ANCHOR));
            }
        }
        return active;
    }

    private static FrozenRecord captureRecord(Entity entity, long now) {
        Vec3 raw = entity.getDeltaMovement();
        double[] clamped = VoidStasisPolicy.clampStoredVelocity(raw.x, raw.y, raw.z);
        int fallingTime = entity instanceof FallingBlockEntity fb ? Math.max(1, fb.time) : 0;
        return new FrozenRecord(
            new Vec3(clamped[0], clamped[1], clamped[2]),
            VoidStasisPolicy.sanitizeFrozenRotation(entity.getYRot()),
            VoidStasisPolicy.sanitizeFrozenRotation(entity.getXRot()),
            entity.isNoGravity(),
            entity.getRemainingFireTicks(),
            fallingTime,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            now
        );
    }

    private static void updatePlayersInStasis(ServerLevel level, List<ActiveZone> activeZones, long now) {
        if (level.players().isEmpty()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()
                || !VoidStasisPolicy.shouldAffectPlayerInStasis(
                    player.isCreative(), player.isSpectator(), VoidPhaseEvents.hasFullPhase(player))) {
                if (AFFECTED_PLAYERS.remove(player.getUUID())) {
                    clearPlayerStasisModifiers(player);
                }
                continue;
            }
            byte dominantKind = -1;
            int dominantSeverity = 0;
            double px = player.getX();
            double py = player.getY() + player.getBbHeight() * 0.5;
            double pz = player.getZ();
            for (ActiveZone zone : activeZones) {
                if (!SpatialDistortionPolicy.doesKindApplyStasis(zone.kind)) {
                    continue;
                }
                if (VoidStasisPolicy.isInsideSphere(zone.center.x, zone.center.y, zone.center.z, px, py, pz, zone.radius)) {
                    int severity = VoidStasisPolicy.playerZoneSeverity(zone.kind);
                    if (severity > dominantSeverity) {
                        dominantSeverity = severity;
                        dominantKind = zone.kind;
                    }
                }
            }
            if (dominantKind < 0) {
                if (AFFECTED_PLAYERS.remove(player.getUUID())) {
                    clearPlayerStasisModifiers(player);
                }
                continue;
            }
            boolean enteredThisTick = AFFECTED_PLAYERS.add(player.getUUID());
            boolean hasTier3FourPiece = NihilityArmorEvents.getArmorSetBonus(player).fourPieceTier() == 3;
            applyPlayerStasisModifiers(player, dominantKind, hasTier3FourPiece);
            player.resetFallDistance();
            if (enteredThisTick) {
                Vec3 motion = player.getDeltaMovement();
                if (VoidStasisPolicy.shouldDampPlayerEntryBurst(motion.lengthSqr())) {
                    double damp = hasTier3FourPiece ? 0.60 : 0.35;
                    player.setDeltaMovement(motion.scale(damp));
                    player.hurtMarked = true;
                }
            }
            if (now % 10L == 0L || enteredThisTick) {
                int slowAmp = VoidStasisPolicy.playerSlownessAmplifier(dominantKind, hasTier3FourPiece);
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 22, slowAmp, true, false, true));
            }
            if (now % 14L == 0L) {
                level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                    player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(),
                    1, 0.22, 0.28, 0.22, 0.0);
            }
        }
    }

    private static void applyPlayerStasisModifiers(Player player, byte zoneKind, boolean hasTier3FourPiece) {
        setTransientMultipliedModifier(player, Attributes.MOVEMENT_SPEED, PLAYER_STASIS_MOVE_ID,
            VoidStasisPolicy.playerMoveSpeedModifier(zoneKind, hasTier3FourPiece));
        setTransientMultipliedModifier(player, Attributes.JUMP_STRENGTH, PLAYER_STASIS_JUMP_ID,
            VoidStasisPolicy.playerJumpStrengthModifier(zoneKind, hasTier3FourPiece));
        setTransientMultipliedModifier(player, Attributes.ATTACK_SPEED, PLAYER_STASIS_ATTACK_ID,
            VoidStasisPolicy.playerActionSpeedModifier(zoneKind, hasTier3FourPiece));
        setTransientMultipliedModifier(player, Attributes.BLOCK_BREAK_SPEED, PLAYER_STASIS_BREAK_ID,
            VoidStasisPolicy.playerActionSpeedModifier(zoneKind, hasTier3FourPiece));
        setTransientMultipliedModifier(player, Attributes.GRAVITY, PLAYER_STASIS_GRAVITY_ID,
            VoidStasisPolicy.playerGravityModifier(zoneKind, hasTier3FourPiece));
    }

    private static void clearPlayerStasisModifiers(Player player) {
        removeModifier(player, Attributes.MOVEMENT_SPEED, PLAYER_STASIS_MOVE_ID);
        removeModifier(player, Attributes.JUMP_STRENGTH, PLAYER_STASIS_JUMP_ID);
        removeModifier(player, Attributes.ATTACK_SPEED, PLAYER_STASIS_ATTACK_ID);
        removeModifier(player, Attributes.BLOCK_BREAK_SPEED, PLAYER_STASIS_BREAK_ID);
        removeModifier(player, Attributes.GRAVITY, PLAYER_STASIS_GRAVITY_ID);
    }

    private static void setTransientMultipliedModifier(Player player, Holder<Attribute> attribute,
                                                       Identifier id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (current != null && Double.compare(current.amount(), amount) == 0) {
            return;
        }
        instance.removeModifier(id);
        if (Double.compare(amount, 0.0) != 0) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void applyDomainViscosityFrame(ServerLevel level, Mob mob, byte zoneKind, long now) {
        // Fair spatial viscosity: slows approach without stunlocking so enemies can still lunge & retaliate
        double drag = VoidStasisPolicy.viscosityDragForZone(zoneKind);
        Vec3 motion = mob.getDeltaMovement();
        mob.setDeltaMovement(
            motion.x * drag,
            motion.y,
            motion.z * drag
        );
        if (now % 10L == 0L) {
            int amp = zoneKind == SpatialDistortionPolicy.KIND_COLLAPSE ? 2 : 1;
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 22, amp, true, false, false));
        }
        if (now % 16L == 0L) {
            level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(),
                1, 0.16, 0.14, 0.16, 0.0);
        }
    }

    private static void applyStasisFrame(ServerLevel level, Entity entity, FrozenRecord rec, long now) {
        entity.setNoGravity(true);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        entity.resetFallDistance();

        if (rec.savedFireTicks > 0) {
            entity.setRemainingFireTicks(rec.savedFireTicks);
        }

        if (entity instanceof Projectile) {
            // Keep projectile locked at its frozen coordinate and exact flight orientation until release
            entity.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
            entity.xo = rec.frozenX;
            entity.yo = rec.frozenY;
            entity.zo = rec.frozenZ;
            entity.setYRot(rec.savedYRot);
            entity.setXRot(rec.savedXRot);
            entity.yRotO = rec.savedYRot;
            entity.xRotO = rec.savedXRot;
        } else if (entity instanceof FallingBlockEntity fb) {
            fb.time = Math.min(rec.savedFallingTime, 2);
            fb.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
        } else if (entity instanceof ItemEntity item) {
            // Timeless Void: prevent item despawn decay while frozen
            if (item.getAge() > 60 && item.lifespan < Integer.MAX_VALUE - 40) {
                item.lifespan += 1;
            }
            item.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
        } else if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setSpeed(0.0F);
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 10, true, false, false));
        }

        if (now % 12L == 0L) {
            level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                1, 0.12, 0.12, 0.12, 0.0);
        }
    }

    private static void releaseEntity(ServerLevel level, Entity entity, FrozenRecord rec) {
        entity.setNoGravity(rec.hadNoGravity);
        if (entity instanceof Projectile) {
            entity.setYRot(rec.savedYRot);
            entity.setXRot(rec.savedXRot);
            entity.yRotO = rec.savedYRot;
            entity.xRotO = rec.savedXRot;
        }
        entity.setDeltaMovement(rec.savedVelocity);
        entity.needsSync = true;
        entity.hurtMarked = true;
        level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
            1, 0.0, 0.0, 0.0, 0.0);
    }

    private static void emitRefractionBoundary(ServerLevel level, ActiveZone zone, long now) {
        double phase = (now * 0.03) % (Math.PI * 2.0);
        int points = 8;
        for (int i = 0; i < points; i++) {
            double[] off = VoidStasisPolicy.computeBoundaryRingOffset(i, points, zone.radius, phase);
            level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                zone.center.x + off[0],
                zone.center.y + 0.6 + off[1],
                zone.center.z + off[2],
                1, 0.0, 0.0, 0.0, 0.0);
        }
        if (now % 20L == 0L) {
            level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                zone.center.x, zone.center.y + 0.35, zone.center.z,
                1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static boolean hasDynamicTimedZone(ResourceKey<Level> dim) {
        List<TimedZone> timed = TIMED_ZONES.get(dim);
        if (timed == null) {
            return false;
        }
        for (TimedZone z : timed) {
            if (Double.compare(z.startRadius, z.endRadius) != 0) {
                return true;
            }
        }
        return false;
    }

    private record TimedZone(Vec3 center, double startRadius, double endRadius,
                             long createdAt, long expiresAt, byte kind) {
        double radiusAt(long now) {
            return VoidStasisPolicy.interpolateRadius(startRadius, endRadius, createdAt, expiresAt, now);
        }
    }

    private record ActiveZone(Vec3 center, double radius, byte kind) {
    }

    private record FrozenRecord(
        Vec3 savedVelocity,
        float savedYRot,
        float savedXRot,
        boolean hadNoGravity,
        int savedFireTicks,
        int savedFallingTime,
        double frozenX,
        double frozenY,
        double frozenZ,
        long frozenAtTick
    ) {
    }
}
