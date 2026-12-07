package com.templenihility.stasis;

import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.entity.NihilityEnvoy;
import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModParticles;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.StasisZoneSyncPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
                if (now <= z.expiresAt && VoidStasisPolicy.isInsideSphere(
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

    public static void serverStopping(ServerStoppingEvent event) {
        TIMED_ZONES.clear();
        ANCHOR_ZONES.clear();
        FROZEN.clear();
        LAST_SYNCED_COUNT.clear();
        DIRTY_SYNC_DIMS.clear();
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

        Map<UUID, FrozenRecord> frozenMap = FROZEN.computeIfAbsent(dim, k -> new HashMap<>());
        if (activeZones.isEmpty() && frozenMap.isEmpty()) {
            return;
        }

        Set<UUID> touchedThisTick = new HashSet<>();
        for (ActiveZone zone : activeZones) {
            if (now % 5L == 0L) {
                emitRefractionBoundary(level, zone, now);
            }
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
            }
        }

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
            entity.isNoGravity(),
            entity.getRemainingFireTicks(),
            fallingTime,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            now
        );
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
            // Keep projectile locked at its frozen spatial coordinate until release
            entity.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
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
        entity.setDeltaMovement(rec.savedVelocity);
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
