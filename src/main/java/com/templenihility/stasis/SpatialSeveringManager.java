package com.templenihility.stasis;

import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.energy.NegativeEntropyPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModSounds;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.SpatialCutSyncPayload;
import com.templenihility.network.SpatialCutSyncPayload.CutEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Server-side runtime authority for persistent 3D Spatial Severing cut planes.
 * Handles plane-crossing shear physics, projectile severing, TIME_STASIS tension freezing,
 * and synchronized Cross-Sever collapse detonations.
 */
public final class SpatialSeveringManager {
    private static final Map<ResourceKey<Level>, List<ActiveCut>> CUTS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<UUID, Vec3>> PREV_ENTITY_POS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Boolean> DIRTY = new HashMap<>();

    private SpatialSeveringManager() {
    }

    public static void spawnSpatialCut(ServerLevel level, Player owner,
                                       Vec3 start, Vec3 end, Vec3 planeNormal,
                                       float baseHalfWidth, int baseDurationTicks, int tier) {
        if (level == null || start == null || end == null) {
            return;
        }
        Vec3 dir = end.subtract(start);
        if (dir.lengthSqr() < 0.04) {
            return;
        }
        Vec3 safeNorm = (planeNormal != null && planeNormal.lengthSqr() > 1.0E-5)
            ? planeNormal.normalize()
            : defaultNormal(dir.normalize());

        boolean hasRiftRing = owner != null && CuriosCompat.hasCurio(owner, ModItems.NIHILITY_RIFT_RING.get());
        boolean negativeExistence = owner != null && NegativeEntropyPolicy.isNegativeDomain(VoidPower.get(owner));
        int duration = SpatialSeveringPolicy.computeCutDurationTicks(baseDurationTicks, hasRiftRing);
        float halfWidth = SpatialSeveringPolicy.computeCutHalfWidth(baseHalfWidth, negativeExistence);
        float ownerAtk = owner != null ? (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE) : 8.0F;
        boolean zeroEq = owner != null && NegativeEntropyPolicy.isZeroEquilibrium(VoidPower.get(owner));

        ResourceKey<Level> dim = level.dimension();
        List<ActiveCut> list = CUTS.computeIfAbsent(dim, k -> new ArrayList<>());
        if (list.size() >= SpatialSeveringPolicy.MAX_CUTS_PER_LEVEL) {
            list.remove(0);
        }

        long now = level.getGameTime();
        ActiveCut created = new ActiveCut(
            owner != null ? owner.getUUID() : null,
            start, end, safeNorm, halfWidth,
            now, duration, ownerAtk, zeroEq, (byte) Math.max(1, Math.min(3, tier))
        );

        // Check if this new cut forms an X-Cross intersection with an existing cut!
        int intersections = countIntersections(list, created);
        list.add(created);
        DIRTY.put(dim, Boolean.TRUE);

        if (intersections > 0) {
            Vec3 mid = created.midpoint();
            level.playSound(null, mid.x, mid.y, mid.z,
                ModSounds.STASIS_LOCK_ON.get(), SoundSource.PLAYERS, 0.72F, 1.38F);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
                mid.x, mid.y, mid.z, mid.x, mid.y, mid.z, 1.15F, 12, (byte) 0);
        }
    }

    /**
     * Locates the nearest active spatial cut belonging to a player (used by Rift Ring to drag enemies across cuts).
     */
    public static Vec3 findNearestOwnerCutMidpoint(ServerLevel level, UUID ownerId, Vec3 nearPos, double maxRange) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.isEmpty() || ownerId == null) {
            return null;
        }
        double bestDistSq = maxRange * maxRange;
        Vec3 best = null;
        for (ActiveCut cut : list) {
            if (!ownerId.equals(cut.ownerId)) {
                continue;
            }
            Vec3 mid = cut.midpoint();
            double dSq = mid.distanceToSqr(nearPos);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = mid;
            }
        }
        return best;
    }

    /**
     * Checks if a point is currently intersected by a player-owned Spatial Cut (e.g., to sever a Grand Envoy domain wall).
     */
    public static boolean hasActiveCutNear(ServerLevel level, Vec3 pos, double radius) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.isEmpty()) {
            return false;
        }
        double rSq = radius * radius;
        for (ActiveCut cut : list) {
            double dSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                pos.x, pos.y, pos.z,
                cut.start.x, cut.start.y, cut.start.z,
                cut.end.x, cut.end.y, cut.end.z);
            if (dSq <= rSq) {
                return true;
            }
        }
        return false;
    }

    public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        List<ActiveCut> list = CUTS.get(dim);
        if (list == null || list.isEmpty()) {
            if (Boolean.TRUE.equals(DIRTY.remove(dim))) {
                syncToPlayers(level, List.of());
            }
            return;
        }

        long now = level.getGameTime();
        Map<UUID, Vec3> prevMap = PREV_ENTITY_POS.computeIfAbsent(dim, k -> new HashMap<>());
        List<ActiveCut> expiring = new ArrayList<>();

        for (ActiveCut cut : list) {
            Vec3 mid = cut.midpoint();
            boolean inStasis = VoidStasisManager.isInsideDomainType(level, mid, VoidStasisPolicy.DomainType.TIME_STASIS);
            cut.frozenInStasis = inStasis;
            if (!inStasis) {
                cut.elapsedTicks++;
            }

            // 1. Physically sever hostile projectiles crossing the 3D cut plane
            AABB cutBox = new AABB(cut.start, cut.end).inflate(cut.halfWidth + 0.8);
            List<Projectile> projectiles = level.getEntitiesOfClass(Projectile.class, cutBox, Projectile::isAlive);
            for (Projectile proj : projectiles) {
                if (cut.ownerId != null && proj.getOwner() != null && cut.ownerId.equals(proj.getOwner().getUUID())) {
                    continue;
                }
                Vec3 p = proj.position();
                double dSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                    p.x, p.y, p.z,
                    cut.start.x, cut.start.y, cut.start.z,
                    cut.end.x, cut.end.y, cut.end.z);
                double planeDist = Math.abs(SpatialSeveringPolicy.signedPlaneDistance(
                    p.x, p.y, p.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z));
                if (dSq <= (cut.halfWidth + 0.5) * (cut.halfWidth + 0.5)
                    && planeDist <= SpatialSeveringPolicy.SHEAR_PLANE_THICKNESS) {
                    proj.discard();
                    NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE,
                        p.x, p.y, p.z, p.x + cut.normal.x, p.y + cut.normal.y, p.z + cut.normal.z,
                        0.75F, 10, (byte) 0);
                    level.playSound(null, p.x, p.y, p.z,
                        ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.72F, 1.55F);
                    Player owner = cut.ownerId != null ? level.getPlayerByUUID(cut.ownerId) : null;
                    if (owner != null) {
                        VoidPower.add(owner, SpatialSeveringPolicy.PROJECTILE_SEVER_VP_REFUND);
                    }
                }
            }

            // 2. Real Spatial Shear physics when living targets cross or are dragged across the plane
            int crossCount = countIntersections(list, cut);
            List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, cutBox.inflate(0.5), LivingEntity::isAlive);
            Player owner = cut.ownerId != null ? level.getPlayerByUUID(cut.ownerId) : null;
            for (LivingEntity target : nearby) {
                if (cut.ownerId != null && cut.ownerId.equals(target.getUUID())) {
                    continue;
                }
                Vec3 currPos = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                Vec3 prevPos = prevMap.getOrDefault(target.getUUID(), currPos.subtract(target.getDeltaMovement()));
                double prevSigned = SpatialSeveringPolicy.signedPlaneDistance(
                    prevPos.x, prevPos.y, prevPos.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z);
                double currSigned = SpatialSeveringPolicy.signedPlaneDistance(
                    currPos.x, currPos.y, currPos.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z);
                double axisDistSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                    currPos.x, currPos.y, currPos.z,
                    cut.start.x, cut.start.y, cut.start.z,
                    cut.end.x, cut.end.y, cut.end.z);
                double moveDist = currPos.distanceTo(prevPos);
                double speed = Math.max(moveDist, target.getDeltaMovement().length());

                long readyTick = cut.lastShearTick.getOrDefault(target.getUUID(), -100L);
                if (now >= readyTick && SpatialSeveringPolicy.didTraverseCutPlane(
                        prevSigned, currSigned, axisDistSq, cut.halfWidth, Math.max(moveDist, speed))) {
                    cut.lastShearTick.put(target.getUUID(), now + SpatialSeveringPolicy.SHEAR_COOLDOWN_TICKS);
                    float shearDmg = SpatialSeveringPolicy.computeShearDamage(
                        speed, moveDist, crossCount, cut.ownerAtk, cut.zeroEquilibrium);
                    var dmgSrc = owner != null ? owner.damageSources().indirectMagic(owner, owner) : level.damageSources().magic();
                    if (target.hurtServer(level, dmgSrc, shearDmg)) {
                        PlayerWeaponActions.applyExistenceReductionStacks(target, now, 1);
                        // Momentum severing: cuts arrest rapid hostile charges/dashes
                        if (speed > 0.35) {
                            target.setDeltaMovement(target.getDeltaMovement().scale(0.22));
                            target.hurtMarked = true;
                        }
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_CUT,
                            currPos.x, currPos.y, currPos.z, currPos.x, currPos.y, currPos.z,
                            1.15F, 10, (byte) (crossCount > 0 ? 1 : 0));
                        level.playSound(null, currPos.x, currPos.y, currPos.z,
                            ModSounds.VOID_SLASH.get(), SoundSource.PLAYERS, 0.62F, 1.42F + crossCount * 0.12F);
                    }
                }
            }

            if (cut.elapsedTicks >= cut.durationTicks) {
                expiring.add(cut);
            }
        }

        // Update tracked positions for nearby entities cleanly
        if (prevMap.size() > 256) {
            prevMap.clear();
        }
        for (ActiveCut cut : list) {
            AABB trackBox = new AABB(cut.start, cut.end).inflate(cut.halfWidth + 2.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, trackBox, LivingEntity::isAlive)) {
                prevMap.put(e.getUUID(), e.position().add(0.0, e.getBbHeight() * 0.5, 0.0));
            }
        }

        // 3. Delayed Spatial Snap & Cross-Sever Collapse Detonation!
        if (!expiring.isEmpty()) {
            for (ActiveCut closing : expiring) {
                resolveSpatialClosure(level, list, closing, now);
            }
            list.removeAll(expiring);
            DIRTY.put(dim, Boolean.TRUE);
        }

        // 4. Sync active 3D cut planes to clients
        if (now % 2L == 0L || Boolean.TRUE.equals(DIRTY.remove(dim))) {
            syncToPlayers(level, list);
        }
    }

    private static void resolveSpatialClosure(ServerLevel level, List<ActiveCut> allCuts, ActiveCut closing, long now) {
        Vec3 mid = closing.midpoint();
        Vec3 dirA = closing.end.subtract(closing.start);
        int intersecting = 0;
        double maxSinAngle = 0.0;
        for (ActiveCut other : allCuts) {
            if (other == closing) {
                continue;
            }
            if (cutsIntersect(closing, other)) {
                intersecting++;
                Vec3 dirB = other.end.subtract(other.start);
                double sinA = SpatialSeveringPolicy.segmentCrossSinAngle(
                    dirA.x, dirA.y, dirA.z, dirB.x, dirB.y, dirB.z);
                if (sinA > maxSinAngle) {
                    maxSinAngle = sinA;
                }
            }
        }

        Player owner = closing.ownerId != null ? level.getPlayerByUUID(closing.ownerId) : null;
        var dmgSrc = owner != null ? owner.damageSources().indirectMagic(owner, owner) : level.damageSources().magic();
        AABB box = new AABB(closing.start, closing.end).inflate(SpatialSeveringPolicy.CLOSURE_SQUEEZE_RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);

        boolean crossCollapse = intersecting > 0;
        if (crossCollapse) {
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
                mid.x, mid.y, mid.z, mid.x, mid.y, mid.z, 1.85F, 16, (byte) 0);
            level.playSound(null, mid.x, mid.y, mid.z,
                ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.82F, 1.28F);
        } else {
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE,
                mid.x, mid.y, mid.z, mid.x, mid.y, mid.z, 0.95F, 10, (byte) 0);
        }

        for (LivingEntity victim : victims) {
            if (closing.ownerId != null && closing.ownerId.equals(victim.getUUID())) {
                continue;
            }
            Vec3 vp = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0);
            double dist = Math.sqrt(SpatialSeveringPolicy.pointToSegmentDistanceSq(
                vp.x, vp.y, vp.z,
                closing.start.x, closing.start.y, closing.start.z,
                closing.end.x, closing.end.y, closing.end.z));
            if (dist > SpatialSeveringPolicy.CLOSURE_SQUEEZE_RADIUS) {
                continue;
            }
            float dmg = crossCollapse
                ? SpatialSeveringPolicy.computeCrossCollapseDamage(intersecting + 1, maxSinAngle, closing.ownerAtk)
                : SpatialSeveringPolicy.computeClosureSqueezeDamage(dist, closing.ownerAtk);
            if (dmg > 0.0F && victim.hurtServer(level, dmgSrc, dmg)) {
                PlayerWeaponActions.applyExistenceReductionStacks(victim, now, crossCollapse ? 2 : 1);
                // Spatial closure violently pulls target inward toward the collapsing seam!
                Vec3 pull = mid.subtract(vp);
                if (pull.lengthSqr() > 0.04) {
                    victim.setDeltaMovement(victim.getDeltaMovement().add(pull.normalize().scale(crossCollapse ? 0.42 : 0.24)));
                    victim.hurtMarked = true;
                }
            }
        }
    }

    private static int countIntersections(List<ActiveCut> list, ActiveCut subject) {
        int count = 0;
        for (ActiveCut other : list) {
            if (other != subject && cutsIntersect(subject, other)) {
                count++;
            }
        }
        return count;
    }

    private static boolean cutsIntersect(ActiveCut a, ActiveCut b) {
        Vec3 midA = a.midpoint();
        Vec3 midB = b.midpoint();
        double dSqA = SpatialSeveringPolicy.pointToSegmentDistanceSq(
            midA.x, midA.y, midA.z, b.start.x, b.start.y, b.start.z, b.end.x, b.end.y, b.end.z);
        double dSqB = SpatialSeveringPolicy.pointToSegmentDistanceSq(
            midB.x, midB.y, midB.z, a.start.x, a.start.y, a.start.z, a.end.x, a.end.y, a.end.z);
        double rSq = SpatialSeveringPolicy.CROSS_INTERSECT_RADIUS * SpatialSeveringPolicy.CROSS_INTERSECT_RADIUS;
        return Math.min(dSqA, dSqB) <= rSq;
    }

    private static void syncToPlayers(ServerLevel level, List<ActiveCut> list) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        for (ServerPlayer player : players) {
            Vec3 pp = player.position();
            List<CutEntry> nearby = new ArrayList<>();
            for (ActiveCut cut : list) {
                Vec3 mid = cut.midpoint();
                if (mid.distanceToSqr(pp) <= 72.0 * 72.0) {
                    float ageRatio = Math.max(0.0F, Math.min(1.0F, (float) cut.elapsedTicks / Math.max(1, cut.durationTicks)));
                    nearby.add(new CutEntry(
                        cut.start.x, cut.start.y, cut.start.z,
                        cut.end.x, cut.end.y, cut.end.z,
                        (float) cut.normal.x, (float) cut.normal.y, (float) cut.normal.z,
                        cut.halfWidth, ageRatio, cut.frozenInStasis, cut.tier
                    ));
                    if (nearby.size() >= SpatialSeveringPolicy.MAX_SYNCED_CUTS) {
                        break;
                    }
                }
            }
            NihilityNetwork.syncSpatialCuts(player, nearby);
        }
    }

    public static void serverStopping(ServerStoppingEvent event) {
        CUTS.clear();
        PREV_ENTITY_POS.clear();
        DIRTY.clear();
    }

    private static Vec3 defaultNormal(Vec3 dir) {
        Vec3 up = Math.abs(dir.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        return dir.cross(up).normalize();
    }

    private static final class ActiveCut {
        final UUID ownerId;
        final Vec3 start;
        final Vec3 end;
        final Vec3 normal;
        final float halfWidth;
        final long createdAt;
        final int durationTicks;
        final float ownerAtk;
        final boolean zeroEquilibrium;
        final byte tier;
        int elapsedTicks = 0;
        boolean frozenInStasis = false;
        final Map<UUID, Long> lastShearTick = new HashMap<>();

        ActiveCut(UUID ownerId, Vec3 start, Vec3 end, Vec3 normal, float halfWidth,
                  long createdAt, int durationTicks, float ownerAtk, boolean zeroEquilibrium, byte tier) {
            this.ownerId = ownerId;
            this.start = start;
            this.end = end;
            this.normal = normal;
            this.halfWidth = halfWidth;
            this.createdAt = createdAt;
            this.durationTicks = durationTicks;
            this.ownerAtk = ownerAtk;
            this.zeroEquilibrium = zeroEquilibrium;
            this.tier = tier;
        }

        Vec3 midpoint() {
            return start.add(end).scale(0.5);
        }
    }
}
