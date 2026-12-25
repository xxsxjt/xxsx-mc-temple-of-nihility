package com.templenihility.stasis;

import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.VoidSpellEntity;

import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.NihilityAdvancements;
import com.templenihility.energy.NegativeEntropyPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModSounds;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.SpatialCutSyncPayload;
import com.templenihility.network.SpatialCutSyncPayload.CutEntry;
import com.templenihility.world.TempleSanctuaryEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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
 * Handles plane-crossing shear physics, projectile severing, hostile Boss spatial cuts,
 * Cut-vs-Cut Spatial Parry, TIME_STASIS tension freezing, forced seal detonation,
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
            false,
            start, end, safeNorm, halfWidth,
            now, duration, ownerAtk, zeroEq, (byte) Math.max(1, Math.min(3, tier))
        );

        // Cut-vs-Cut Spatial Parry: slicing through a hostile Boss Spatial Cut shatters it for VP + recoil!
        int parried = 0;
        if (owner != null) {
            List<ActiveCut> parriedCuts = new ArrayList<>();
            for (ActiveCut existing : list) {
                if (existing.hostile && cutsIntersect(created, existing)) {
                    parriedCuts.add(existing);
                }
            }
            if (!parriedCuts.isEmpty()) {
                list.removeAll(parriedCuts);
                parried = parriedCuts.size();
                for (ActiveCut existing : parriedCuts) {
                    Vec3 pMid = existing.midpoint();
                    NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
                        pMid.x, pMid.y, pMid.z, pMid.x, pMid.y, pMid.z, 1.95F, 16, (byte) 0);
                    level.playSound(null, pMid.x, pMid.y, pMid.z,
                        ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.95F, 1.38F);
                    if (existing.ownerId != null) {
                        Entity bossEnt = level.getEntity(existing.ownerId);
                        if (bossEnt instanceof LivingEntity boss && boss.isAlive()) {
                            Vec3 bCore = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);
                            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL,
                                pMid.x, pMid.y, pMid.z, bCore.x, bCore.y, bCore.z, 0.42F, 14, (byte) 0);
                            boss.hurtServer(level, owner.damageSources().indirectMagic(owner, owner),
                                SpatialSeveringPolicy.SPATIAL_PARRY_BOSS_RECOIL);
                            if (boss instanceof NihilityGrandEnvoy grand) {
                                grand.shatterOneRitualShield();
                            }
                        }
                    }
                }
            }
            if (parried > 0) {
                int reward = parried * SpatialSeveringPolicy.SPATIAL_PARRY_VP_REWARD;
                VoidPower.add(owner, reward);
                NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.SPATIAL_PARRY,
                    reward, parried > 1 ? "×" + parried : "");
                if (owner instanceof ServerPlayer sp) {
                    NihilityAdvancements.award(sp, "spatial_parry");
                }
            }
        }

        // Spatial Cuts automatically slice nearby Boss Arena Resonance Nodes!
        if (owner instanceof ServerPlayer sp) {
            TempleSanctuaryEvents.tryShatterArenaNodeNear(level, sp, created.midpoint(), halfWidth + 1.65);
        }

        int intersections = countFriendlyIntersections(list, created);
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
     * Spawns a hostile 3D Spatial Cut plane carved by T5 Nihility Saint in Phase 2.
     * Forces players to weave around the fissure OR shatter it via Cut-vs-Cut Spatial Parry!
     */
    public static void spawnHostileSpatialCut(ServerLevel level, LivingEntity boss,
                                              Vec3 start, Vec3 end, Vec3 planeNormal,
                                              float halfWidth, int durationTicks) {
        if (level == null || boss == null || start == null || end == null) {
            return;
        }
        Vec3 dir = end.subtract(start);
        if (dir.lengthSqr() < 0.04) {
            return;
        }
        Vec3 safeNorm = (planeNormal != null && planeNormal.lengthSqr() > 1.0E-5)
            ? planeNormal.normalize()
            : defaultNormal(dir.normalize());
        ResourceKey<Level> dim = level.dimension();
        List<ActiveCut> list = CUTS.computeIfAbsent(dim, k -> new ArrayList<>());
        if (list.size() >= SpatialSeveringPolicy.MAX_CUTS_PER_LEVEL) {
            list.remove(0);
        }
        float bossAtk = (float) Math.max(8.0, boss.getAttributeValue(Attributes.ATTACK_DAMAGE));
        list.add(new ActiveCut(
            boss.getUUID(), true, start, end, safeNorm, Math.max(0.75F, halfWidth),
            level.getGameTime(), Math.max(24, durationTicks), bossAtk, false, (byte) 3
        ));
        DIRTY.put(dim, Boolean.TRUE);
    }

    /**
     * Actively snaps shut ALL of the player's lingering Spatial Cuts within radius
     * (invoked by Zeroing Seal & Collapse Sigil to complete the set-up -> pull -> detonate loop!).
     */
    public static int forceDetonateOwnerCuts(ServerLevel level, Player owner, Vec3 center, double radius) {
        if (level == null || owner == null || center == null) {
            return 0;
        }
        ResourceKey<Level> dim = level.dimension();
        List<ActiveCut> list = CUTS.get(dim);
        if (list == null || list.isEmpty()) {
            return 0;
        }
        double rSq = radius * radius;
        List<ActiveCut> detonating = new ArrayList<>();
        for (ActiveCut cut : list) {
            if (!cut.hostile && owner.getUUID().equals(cut.ownerId)
                && cut.midpoint().distanceToSqr(center) <= rSq) {
                detonating.add(cut);
            }
        }
        if (detonating.isEmpty()) {
            return 0;
        }
        long now = level.getGameTime();
        List<ActiveCut> closureContext = new ArrayList<>(list);
        list.removeAll(detonating);
        DIRTY.put(dim, Boolean.TRUE);
        for (ActiveCut cut : detonating) {
            resolveSpatialClosure(level, closureContext, cut, now, SpatialSeveringPolicy.FORCED_DETONATION_BONUS_MULT);
        }
        int vpRefund = detonating.size() * SpatialSeveringPolicy.FORCED_DETONATION_VP_PER_CUT;
        VoidPower.add(owner, vpRefund);
        NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.CROSS_COLLAPSE,
            vpRefund, "×" + detonating.size());
        return detonating.size();
    }

    /**
     * Zero-Point Fracture ("零界崩裂"): Heavy strikes landing on a Time Stasis field holding at least
     * one frozen Spatial Cut prematurely shatter the entire stasis dome, snapping all frozen cuts shut
     * at 1.45x damage, amplifying banked stasis damage, and refunding +8 Existence Scale!
     */
    public static int tryTriggerZeroFracture(ServerLevel level, Player owner, Vec3 center, double radius) {
        if (owner == null || center == null) {
            return 0;
        }
        ResourceKey<Level> dim = level.dimension();
        List<ActiveCut> list = CUTS.get(dim);
        if (list == null || list.isEmpty()) {
            return 0;
        }
        boolean hasFrozenCut = false;
        double rSq = (radius + 4.5) * (radius + 4.5);
        for (ActiveCut cut : list) {
            if (!cut.hostile && owner.getUUID().equals(cut.ownerId)
                    && cut.frozenInStasis && cut.midpoint().distanceToSqr(center) <= rSq) {
                hasFrozenCut = true;
                break;
            }
        }
        if (!hasFrozenCut) {
            return 0;
        }
        Vec3 domeCenter = VoidStasisManager.shatterTimeStasisNear(level, center, radius);
        if (domeCenter == null) {
            return 0;
        }
        long now = level.getGameTime();
        List<ActiveCut> snapList = new ArrayList<>();
        for (ActiveCut cut : list) {
            if (!cut.hostile && owner.getUUID().equals(cut.ownerId)
                    && cut.midpoint().distanceToSqr(domeCenter) <= 8.5 * 8.5) {
                snapList.add(cut);
            }
        }
        if (snapList.isEmpty()) {
            return 0;
        }
        List<ActiveCut> closureContext = new ArrayList<>(list);
        list.removeAll(snapList);
        DIRTY.put(dim, Boolean.TRUE);
        for (ActiveCut cut : snapList) {
            resolveSpatialClosure(level, closureContext, cut, now, SpatialSeveringPolicy.ZERO_FRACTURE_BONUS_MULT);
        }
        VoidPower.add(owner, SpatialSeveringPolicy.ZERO_FRACTURE_VP_REWARD);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
            domeCenter.x, domeCenter.y, domeCenter.z, domeCenter.x, domeCenter.y, domeCenter.z,
            3.2F, 22, (byte) 0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE,
            domeCenter.x, domeCenter.y, domeCenter.z, domeCenter.x, domeCenter.y + 2.4, domeCenter.z,
            2.4F, 22, (byte) 1);
        level.playSound(null, domeCenter.x, domeCenter.y, domeCenter.z,
            ModSounds.VOID_COLLAPSE.get(), SoundSource.PLAYERS, 1.0F, 1.12F);
        level.playSound(null, domeCenter.x, domeCenter.y, domeCenter.z,
            ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.95F, 1.25F);
        NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.ZERO_FRACTURE,
            SpatialSeveringPolicy.ZERO_FRACTURE_VP_REWARD, "×" + snapList.size());
        if (owner instanceof ServerPlayer sp) {
            NihilityAdvancements.award(sp, "zero_fracture");
        }
        return snapList.size();
    }

    public static int countActiveOwnerCuts(ServerLevel level, UUID ownerId) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.isEmpty() || ownerId == null) {
            return 0;
        }
        int count = 0;
        for (ActiveCut cut : list) {
            if (!cut.hostile && ownerId.equals(cut.ownerId)) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasOwnerCrossCut(ServerLevel level, UUID ownerId) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.size() < 2 || ownerId == null) {
            return false;
        }
        for (int i = 0; i < list.size(); i++) {
            ActiveCut a = list.get(i);
            if (a.hostile || !ownerId.equals(a.ownerId)) continue;
            for (int j = i + 1; j < list.size(); j++) {
                ActiveCut b = list.get(j);
                if (!b.hostile && ownerId.equals(b.ownerId) && cutsIntersect(a, b)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Vec3 findNearestOwnerCutMidpoint(ServerLevel level, UUID ownerId, Vec3 nearPos, double maxRange) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.isEmpty() || ownerId == null) {
            return null;
        }
        double bestDistSq = maxRange * maxRange;
        Vec3 best = null;
        for (ActiveCut cut : list) {
            if (cut.hostile || !ownerId.equals(cut.ownerId)) {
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

    public static boolean hasActiveCutNear(ServerLevel level, Vec3 pos, double radius) {
        List<ActiveCut> list = CUTS.get(level.dimension());
        if (list == null || list.isEmpty()) {
            return false;
        }
        double rSq = radius * radius;
        for (ActiveCut cut : list) {
            if (cut.hostile) continue;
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
            PREV_ENTITY_POS.remove(dim);
            return;
        }

        long now = level.getGameTime();
        Map<UUID, Vec3> prevMap = PREV_ENTITY_POS.computeIfAbsent(dim, k -> new HashMap<>());
        List<ActiveCut> expiring = new ArrayList<>();

        for (ActiveCut cut : new ArrayList<>(list)) {
            if (!list.contains(cut)) {
                continue;
            }
            Vec3 mid = cut.midpoint();
            boolean inStasis = VoidStasisManager.isInsideDomainType(level, mid, VoidStasisPolicy.DomainType.TIME_STASIS);
            boolean thawedNow = cut.frozenInStasis && !inStasis;
            cut.frozenInStasis = inStasis;
            if (!inStasis) {
                cut.elapsedTicks++;
            }
            if (thawedNow) {
                cut.elapsedTicks = cut.durationTicks;
            }

            AABB cutBox = new AABB(cut.start, cut.end).inflate(cut.halfWidth + 1.0);
            Player owner = (!cut.hostile && cut.ownerId != null) ? level.getPlayerByUUID(cut.ownerId) : null;

            // 1. Player cuts physically sever hostile projectiles & refund +3 Existence Scale
            if (!cut.hostile) {
                List<Projectile> projectiles = level.getEntitiesOfClass(Projectile.class, cutBox,
                    p -> p.isAlive() && (cut.ownerId == null || p.getOwner() == null || !cut.ownerId.equals(p.getOwner().getUUID())));
                for (Projectile proj : projectiles) {
                    Vec3 pp = proj.position();
                    double distSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                        pp.x, pp.y, pp.z,
                        cut.start.x, cut.start.y, cut.start.z,
                        cut.end.x, cut.end.y, cut.end.z);
                    double signed = Math.abs(SpatialSeveringPolicy.signedPlaneDistance(
                        pp.x, pp.y, pp.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z));
                    if (distSq <= (cut.halfWidth + 0.55) * (cut.halfWidth + 0.55) && signed <= 0.85) {
                        proj.discard();
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE,
                            pp.x, pp.y, pp.z, pp.x + cut.normal.x, pp.y + cut.normal.y, pp.z + cut.normal.z,
                            0.75F, 8, (byte) 0);
                        level.playSound(null, pp.x, pp.y, pp.z,
                            ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.72F, 1.32F);
                        if (owner != null) {
                            VoidPower.add(owner, SpatialSeveringPolicy.PROJECTILE_SEVER_VP_REFUND);
                        }
                    }
                }
                List<VoidSpellEntity> spellProjectiles = level.getEntitiesOfClass(VoidSpellEntity.class, cutBox,
                    s -> s.isAlive() && s.isSeverableSpellProjectile());
                for (VoidSpellEntity spell : spellProjectiles) {
                    Vec3 sp = spell.position();
                    double distSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                        sp.x, sp.y, sp.z,
                        cut.start.x, cut.start.y, cut.start.z,
                        cut.end.x, cut.end.y, cut.end.z);
                    double signed = Math.abs(SpatialSeveringPolicy.signedPlaneDistance(
                        sp.x, sp.y, sp.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z));
                    if (distSq <= (cut.halfWidth + 0.65) * (cut.halfWidth + 0.65) && signed <= 0.95) {
                        spell.discard();
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE,
                            sp.x, sp.y, sp.z, sp.x + cut.normal.x, sp.y + cut.normal.y, sp.z + cut.normal.z,
                            0.85F, 10, (byte) 1);
                        level.playSound(null, sp.x, sp.y, sp.z,
                            ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.78F, 1.38F);
                        if (owner != null) {
                            VoidPower.add(owner, SpatialSeveringPolicy.PROJECTILE_SEVER_VP_REFUND);
                            NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.SPATIAL_SHEAR,
                                SpatialSeveringPolicy.PROJECTILE_SEVER_VP_REFUND, "");
                        }
                    }
                }
            }

            // 2. Plane-crossing & drag-through spatial shear damage
            if (!inStasis) {
                List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, cutBox, LivingEntity::isAlive);
                int crossCount = countFriendlyIntersections(list, cut);
                for (LivingEntity target : nearby) {
                    if (cut.ownerId != null && cut.ownerId.equals(target.getUUID())) {
                        continue;
                    }
                    if (!cut.hostile && owner != null && owner.isAlliedTo(target)) {
                        continue;
                    }
                    if (cut.hostile && !(target instanceof Player)) {
                        continue;
                    }
                    if (target instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) {
                        continue;
                    }
                    long lastHit = cut.entityLastShearTick.getOrDefault(target.getUUID(), -100L);
                    if (now - lastHit < SpatialSeveringPolicy.SHEAR_COOLDOWN_TICKS) {
                        continue;
                    }
                    Vec3 currPos = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                    Vec3 prevPos = prevMap.getOrDefault(target.getUUID(), currPos.subtract(target.getDeltaMovement()));
                    double prevSigned = SpatialSeveringPolicy.signedPlaneDistance(
                        prevPos.x, prevPos.y, prevPos.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z);
                    double currSigned = SpatialSeveringPolicy.signedPlaneDistance(
                        currPos.x, currPos.y, currPos.z, mid.x, mid.y, mid.z, cut.normal.x, cut.normal.y, cut.normal.z);
                    double distAxisSq = SpatialSeveringPolicy.pointToSegmentDistanceSq(
                        currPos.x, currPos.y, currPos.z,
                        cut.start.x, cut.start.y, cut.start.z,
                        cut.end.x, cut.end.y, cut.end.z);
                    double moveDist = currPos.distanceTo(prevPos);
                    double speed = Math.max(moveDist, target.getDeltaMovement().length());

                    if (!SpatialSeveringPolicy.didTraverseCutPlane(prevSigned, currSigned, distAxisSq, cut.halfWidth, moveDist)) {
                        continue;
                    }

                    cut.entityLastShearTick.put(target.getUUID(), now);
                    float shearDmg = SpatialSeveringPolicy.computeShearDamage(
                        speed, moveDist, crossCount, cut.ownerAtk, cut.zeroEquilibrium);
                    if (cut.hostile) {
                        shearDmg = Math.min(12.0F, shearDmg * 0.58F);
                    }
                    var dmgSrc = owner != null
                        ? owner.damageSources().indirectMagic(owner, owner)
                        : level.damageSources().magic();
                    if (target.hurtServer(level, dmgSrc, shearDmg)) {
                        if (!cut.hostile) {
                            PlayerWeaponActions.applyExistenceReductionStacks(target, now, 1);
                            if (owner != null) {
                                NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.SPATIAL_SHEAR,
                                    0, String.format("%.0f", shearDmg));
                            }
                        }
                        Vec3 vel = target.getDeltaMovement();
                        if (vel.horizontalDistanceSqr() > 0.09) {
                            target.setDeltaMovement(vel.scale(0.18));
                            target.hurtMarked = true;
                        }
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_CUT,
                            currPos.x, currPos.y, currPos.z, currPos.x, currPos.y, currPos.z,
                            1.25F, 11, (byte) (crossCount > 0 ? 1 : 0));
                        level.playSound(null, currPos.x, currPos.y, currPos.z,
                            ModSounds.VOID_SLASH.get(), SoundSource.PLAYERS, 0.68F, 1.42F + crossCount * 0.12F);
                    }
                }
            }

            if (cut.elapsedTicks >= cut.durationTicks && list.contains(cut)) {
                expiring.add(cut);
            }
        }

        if (prevMap.size() > 256) {
            prevMap.clear();
        }
        for (ActiveCut cut : new ArrayList<>(list)) {
            AABB trackBox = new AABB(cut.start, cut.end).inflate(cut.halfWidth + 2.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, trackBox, LivingEntity::isAlive)) {
                prevMap.put(e.getUUID(), e.position().add(0.0, e.getBbHeight() * 0.5, 0.0));
            }
        }

        if (!expiring.isEmpty()) {
            List<ActiveCut> closureContext = new ArrayList<>(list);
            list.removeAll(expiring);
            DIRTY.put(dim, Boolean.TRUE);
            for (ActiveCut closing : expiring) {
                resolveSpatialClosure(level, closureContext, closing, now, 1.0F);
            }
        }

        if (now % 2L == 0L || Boolean.TRUE.equals(DIRTY.remove(dim))) {
            syncToPlayers(level, list);
        }
    }

    private static void resolveSpatialClosure(ServerLevel level, List<ActiveCut> allCuts, ActiveCut closing,
                                              long now, float bonusMult) {
        Vec3 mid = closing.midpoint();
        Vec3 dirA = closing.end.subtract(closing.start);
        int intersecting = 0;
        double maxSinAngle = 0.0;
        for (ActiveCut other : allCuts) {
            if (other == closing || other.hostile != closing.hostile) {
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

        Player owner = (!closing.hostile && closing.ownerId != null) ? level.getPlayerByUUID(closing.ownerId) : null;
        var dmgSrc = owner != null ? owner.damageSources().indirectMagic(owner, owner) : level.damageSources().magic();
        AABB box = new AABB(closing.start, closing.end).inflate(SpatialSeveringPolicy.CLOSURE_SQUEEZE_RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);

        boolean crossCollapse = intersecting > 0 || bonusMult > 1.01F;
        if (crossCollapse) {
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
                mid.x, mid.y, mid.z, mid.x, mid.y, mid.z, 1.85F, 16, (byte) 0);
            level.playSound(null, mid.x, mid.y, mid.z,
                ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.85F, 1.28F);
        } else {
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE,
                mid.x, mid.y, mid.z, mid.x, mid.y, mid.z, 0.95F, 10, (byte) 0);
        }

        int hitCount = 0;
        for (LivingEntity victim : victims) {
            if (closing.ownerId != null && closing.ownerId.equals(victim.getUUID())) {
                continue;
            }
            if (closing.hostile && !(victim instanceof Player)) {
                continue;
            }
            if (victim instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) {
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
            float dmg = (intersecting > 0
                ? SpatialSeveringPolicy.computeCrossCollapseDamage(intersecting + 1, maxSinAngle, closing.ownerAtk)
                : SpatialSeveringPolicy.computeClosureSqueezeDamage(dist, closing.ownerAtk)) * bonusMult;
            if (closing.hostile) {
                dmg = Math.min(13.0F, dmg * 0.55F);
            }
            if (dmg > 0.0F && victim.hurtServer(level, dmgSrc, dmg)) {
                hitCount++;
                if (crossCollapse && !closing.hostile && victim instanceof NihilityGrandEnvoy grand) {
                    grand.shatterOneRitualShield();
                }
                if (!closing.hostile) {
                    PlayerWeaponActions.applyExistenceReductionStacks(victim, now, crossCollapse ? 2 : 1);
                }
                Vec3 pull = mid.subtract(vp);
                if (pull.lengthSqr() > 0.04) {
                    victim.setDeltaMovement(victim.getDeltaMovement().add(pull.normalize().scale(crossCollapse ? 0.42 : 0.24)));
                    victim.hurtMarked = true;
                }
            }
        }
        if (hitCount > 0 && owner != null && intersecting > 0 && bonusMult <= 1.01F) {
            NihilityNetwork.sendCombatFeedback(owner, CombatFeedbackPolicy.Kind.CROSS_COLLAPSE,
                0, "×" + hitCount);
        }
    }

    private static int countFriendlyIntersections(List<ActiveCut> list, ActiveCut subject) {
        int count = 0;
        for (ActiveCut other : list) {
            if (other != subject && other.hostile == subject.hostile && cutsIntersect(subject, other)) {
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
                        cut.halfWidth, ageRatio, cut.frozenInStasis, cut.hostile, cut.tier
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
        final boolean hostile;
        final Vec3 start;
        final Vec3 end;
        final Vec3 normal;
        final float halfWidth;
        final long createdTick;
        final int durationTicks;
        final float ownerAtk;
        final boolean zeroEquilibrium;
        final byte tier;
        int elapsedTicks;
        boolean frozenInStasis;
        final Map<UUID, Long> entityLastShearTick = new HashMap<>();

        ActiveCut(UUID ownerId, boolean hostile, Vec3 start, Vec3 end, Vec3 normal, float halfWidth,
                  long createdTick, int durationTicks, float ownerAtk, boolean zeroEquilibrium, byte tier) {
            this.ownerId = ownerId;
            this.hostile = hostile;
            this.start = start;
            this.end = end;
            this.normal = normal;
            this.halfWidth = halfWidth;
            this.createdTick = createdTick;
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
