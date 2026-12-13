package com.templenihility.stasis;

import com.templenihility.TempleNihilityMod;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.effect.VoidPhaseEvents;
import com.templenihility.energy.VoidPower;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.entity.VoidSpellEntity;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.item.NihilityArmorEvents;
import com.templenihility.mixin.MobEffectInstanceDurationAccessor;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.world.TempleSanctuaryEvents;
import com.templenihility.world.TempleSanctuaryPolicy;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.world.NihilityVisualEffects;
import com.templenihility.network.StasisZoneSyncPayload;
import com.templenihility.stasis.VoidStasisPolicy.AuthorityOutcome;
import com.templenihility.stasis.VoidStasisPolicy.DomainType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Runtime authority for Temple of Nihility's multi-type, multi-tier spatial domains:
 *  - TIME_STASIS (Lens / Anchor): freezes entity physics AND internal timeline (fire/sunlight/poison/drown
 *    immunity, paused potion durations, frozen air supply, frozen Creeper swell & TNT fuse, item transmutation,
 *    and banked combat damage unleashed all at once upon thaw!).
 *  - EXISTENCE_ERASURE (Saint Collapse / Altar Stripping): strips beneficial buffs, applies Existence Reduction,
 *    and compresses lower-tier entities inward.
 *  - ORDER_VISCOSITY (Grand Envoy Domain / Barrier): freezes projectiles/falling blocks/TNT while imposing
 *    tier-scaled physical viscosity on mobs and players.
 */
public final class VoidStasisManager {
    private static final Map<ResourceKey<Level>, List<TimedZone>> TIMED_ZONES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Double>> ANCHOR_ZONES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<UUID, FrozenRecord>> FROZEN = new HashMap<>();
    private static final Set<UUID> AFFECTED_PLAYERS = new HashSet<>();
    private static final Set<ResourceKey<Level>> DIRTY_SYNC_DIMS = new HashSet<>();
    private static final ThreadLocal<Boolean> RELEASING_BANKED_DAMAGE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final Identifier PLAYER_STASIS_MOVE_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_move");
    private static final Identifier PLAYER_STASIS_JUMP_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_jump");
    private static final Identifier PLAYER_STASIS_ATTACK_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_attack");
    private static final Identifier PLAYER_STASIS_BREAK_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_break");
    private static final Identifier PLAYER_STASIS_GRAVITY_ID =
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "void_stasis_gravity");

    private VoidStasisManager() {
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double radius, int durationTicks) {
        addTimedZone(level, center, radius, durationTicks, SpatialDistortionPolicy.KIND_LENS, null,
            VoidStasisPolicy.defaultDomainTierForKind(SpatialDistortionPolicy.KIND_LENS, radius > VoidStasisPolicy.LENS_RADIUS + 0.25));
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double radius, int durationTicks, byte kind) {
        addTimedZone(level, center, radius, radius, durationTicks, kind, null,
            VoidStasisPolicy.defaultDomainTierForKind(kind, false));
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double radius, int durationTicks,
                                    byte kind, UUID ownerId, int domainTier) {
        addTimedZone(level, center, radius, radius, durationTicks, kind, ownerId, domainTier);
    }

    public static void addDynamicTimedZone(ServerLevel level, Vec3 center, double startRadius,
                                           double endRadius, int durationTicks, byte kind) {
        addTimedZone(level, center, startRadius, endRadius, durationTicks, kind, null,
            VoidStasisPolicy.defaultDomainTierForKind(kind, false));
    }

    public static void addTimedZone(ServerLevel level, Vec3 center, double startRadius, double endRadius,
                                    int durationTicks, byte kind, UUID ownerId, int domainTier) {
        if (Math.max(startRadius, endRadius) <= 0.0 || durationTicks <= 0) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        List<TimedZone> list = TIMED_ZONES.computeIfAbsent(dim, k -> new ArrayList<>());
        if (list.size() >= VoidStasisPolicy.MAX_ZONES_PER_LEVEL) {
            list.remove(0);
        }
        long now = level.getGameTime();
        list.add(new TimedZone(center, startRadius, endRadius, now, now + durationTicks, kind,
            ownerId, Math.max(1, Math.min(5, domainTier))));
        DIRTY_SYNC_DIMS.add(dim);
    }

    public static void registerAnchor(ServerLevel level, BlockPos pos, double radius) {
        if (radius <= 0.0) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        ANCHOR_ZONES.computeIfAbsent(dim, k -> new HashMap<>()).put(pos.immutable(), radius);
        DIRTY_SYNC_DIMS.add(dim);
    }

    public static void unregisterAnchor(ServerLevel level, BlockPos pos) {
        ResourceKey<Level> dim = level.dimension();
        Map<BlockPos, Double> map = ANCHOR_ZONES.get(dim);
        if (map != null) {
            if (map.remove(pos) != null) {
                DIRTY_SYNC_DIMS.add(dim);
            }
            if (map.isEmpty()) {
                ANCHOR_ZONES.remove(dim);
            }
        }
    }

    public static boolean isPositionInStasis(ServerLevel level, Vec3 pos) {
        ResourceKey<Level> dim = level.dimension();
        long now = level.getGameTime();
        List<TimedZone> timed = TIMED_ZONES.get(dim);
        if (timed != null) {
            for (TimedZone z : timed) {
                if (z.expiresAt >= now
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

    /**
     * Intercepts damage against entities frozen inside a TIME_STASIS domain:
     *  1) Environmental time-dependent damage (sunlight burn, fire, lava, poison, wither, drown, suffocate)
     *     is completely nullified — time does not advance for frozen beings!
     *  2) Combat attacks (players/mobs/projectiles) are BANKED into the frozen timeline and unleashed
     *     in one dramatic burst the exact moment time resumes!
     */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (event.isCanceled() || target.level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        if (Boolean.TRUE.equals(RELEASING_BANKED_DAMAGE.get())) {
            return;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        Map<UUID, FrozenRecord> frozenMap = FROZEN.get(level.dimension());
        if (frozenMap == null) {
            return;
        }
        FrozenRecord rec = frozenMap.get(target.getUUID());
        if (rec == null || !rec.timeStasis) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        boolean isTimeEnvironmental = isTimeDependentEnvironmental(source);
        if (VoidStasisPolicy.shouldBlockEnvironmentalTimeDamage(true, isTimeEnvironmental)) {
            event.setCanceled(true);
            return;
        }
        boolean isCombat = source.getEntity() != null || source.getDirectEntity() != null;
        if (VoidStasisPolicy.shouldBankCombatDamage(true, isCombat, false)) {
            float incoming = event.getAmount();
            rec.bankedDamage = VoidStasisPolicy.accumulateBankedDamage(rec.bankedDamage, incoming);
            rec.bankedHits++;
            Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
            if (attacker != null) {
                rec.lastBankedAttacker = attacker.getUUID();
                Vec3 pushDir = target.position().subtract(attacker.position());
                Vec3 flat = new Vec3(pushDir.x, 0.0, pushDir.z);
                if (flat.lengthSqr() > 1e-4) {
                    rec.bankedImpulse = rec.bankedImpulse.add(flat.normalize().scale(0.18).add(0.0, 0.06, 0.0));
                }
            }
            event.setCanceled(true);
            Vec3 hitCenter = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_CUT,
                hitCenter.x, hitCenter.y, hitCenter.z, hitCenter.x, hitCenter.y, hitCenter.z,
                Math.max(0.85F, target.getBbWidth() * 1.05F), 90, (byte) (rec.bankedHits & 7));
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.52F,
                Math.min(1.9F, 1.15F + rec.bankedHits * 0.12F));
            if (attacker instanceof Player player) {
                player.sendOverlayMessage(Component.translatable(
                    "message.templenihility.stasis_damage_banked",
                    String.format("%.1f", rec.bankedDamage)));
            }
        }
    }

    public static void serverStopping(ServerStoppingEvent event) {
        TIMED_ZONES.clear();
        ANCHOR_ZONES.clear();
        FROZEN.clear();
        AFFECTED_PLAYERS.clear();
        DIRTY_SYNC_DIMS.clear();
        StasisTransmutationEngine.clearAll();
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (AFFECTED_PLAYERS.remove(player.getUUID())) {
            clearPlayerStasisModifiers(player);
        }
    }

    public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        long now = level.getGameTime();

        boolean zoneExpired = pruneExpiredZones(dim, now);
        List<ActiveZone> activeZones = collectActiveZones(dim, now);

        boolean hasDynamic = hasDynamicTimedZone(dim);
        if (zoneExpired || DIRTY_SYNC_DIMS.remove(dim) || (hasDynamic && now % 2L == 0L) || now % 10L == 0L) {
            syncZonesToPlayers(level, activeZones);
        }

        Map<UUID, FrozenRecord> frozenMap = FROZEN.computeIfAbsent(dim, k -> new HashMap<>());
        updatePlayersInStasis(level, activeZones, now);
        if (activeZones.isEmpty() && frozenMap.isEmpty()) {
            return;
        }

        Set<UUID> stillFrozen = new HashSet<>();
        Set<UUID> viscosityHandled = new HashSet<>();
        List<StasisTransmutationEngine.ZoneSnapshot> transmutationZones = new ArrayList<>();

        for (ActiveZone zone : activeZones) {
            if (!SpatialDistortionPolicy.doesKindApplyStasis(zone.kind)) {
                continue;
            }
            DomainType domainType = VoidStasisPolicy.domainTypeForKind(zone.kind);
            AABB box = new AABB(zone.center, zone.center).inflate(zone.radius + 0.5);
            List<Entity> candidates = level.getEntities((Entity) null, box,
                e -> e.isAlive() && !e.isRemoved() && !e.isSpectator());

            for (Entity entity : candidates) {
                if (entity instanceof Player) {
                    continue;
                }
                if (!VoidStasisPolicy.isInsideSphere(
                        zone.center.x, zone.center.y, zone.center.z,
                        entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                        zone.radius)) {
                    continue;
                }

                // Projectiles, severable Guardian/Boss spells, FallingBlocks, PrimedTnt, and ItemEntities freeze in domains
                boolean isSeverableSpell = entity instanceof VoidSpellEntity spell && spell.isSeverableSpellProjectile();
                boolean isNonLivingFrozen = entity instanceof Projectile
                    || isSeverableSpell
                    || entity instanceof FallingBlockEntity
                    || entity instanceof PrimedTnt
                    || entity instanceof ItemEntity;
                if (domainType == DomainType.ORDER_VISCOSITY && (entity instanceof Projectile || isSeverableSpell)
                    && (!(entity instanceof Projectile pOwnerCheck)
                        || zone.ownerId == null || pOwnerCheck.getOwner() == null || !zone.ownerId.equals(pOwnerCheck.getOwner().getUUID()))) {
                    Entity proj = entity;
                    Vec3 radial = proj.position().subtract(zone.center);
                    double rDist = radial.length();
                    if (rDist >= zone.radius * 0.84 && !SpatialSeveringManager.hasActiveCutNear(level, proj.position(), 2.2)) {
                        Vec3 outDir = radial.scale(1.0 / Math.max(1.0E-4, rDist));
                        double spd = Math.max(0.95, proj.getDeltaMovement().length());
                        proj.setDeltaMovement(outDir.scale(spd));
                        proj.hurtMarked = true;
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE,
                            proj.getX(), proj.getY(), proj.getZ(),
                            proj.getX() + outDir.x, proj.getY() + outDir.y, proj.getZ() + outDir.z,
                            0.95F, 10, (byte) 0);
                        level.playSound(null, proj.getX(), proj.getY(), proj.getZ(),
                            ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.HOSTILE, 0.65F, 1.32F);
                        continue;
                    }
                }
                if (isNonLivingFrozen) {
                    FrozenRecord rec = frozenMap.computeIfAbsent(entity.getUUID(),
                        id -> captureRecord(entity, now, domainType == DomainType.TIME_STASIS));
                    if (domainType == DomainType.TIME_STASIS) {
                        rec.timeStasis = true;
                    }
                    stillFrozen.add(entity.getUUID());
                    applyStasisFrame(level, entity, rec, now);
                    continue;
                }

                if (!(entity instanceof Mob mob)) {
                    continue;
                }
                int entityTier = resolveMobAuthorityTier(mob);
                AuthorityOutcome outcome = VoidStasisPolicy.evaluateLivingOutcome(domainType, zone.domainTier, entityTier);
                if (outcome == AuthorityOutcome.IMMUNE) {
                    continue;
                }
                if (outcome == AuthorityOutcome.HARD_FREEZE) {
                    FrozenRecord rec = frozenMap.computeIfAbsent(mob.getUUID(),
                        id -> captureRecord(mob, now, true));
                    rec.timeStasis = true;
                    stillFrozen.add(mob.getUUID());
                    applyStasisFrame(level, mob, rec, now);
                } else if (viscosityHandled.add(mob.getUUID())) {
                    boolean sameTier = zone.domainTier == entityTier;
                    applyDomainEffectFrame(level, mob, zone, domainType, sameTier, now);
                }
            }

            if (domainType == DomainType.TIME_STASIS) {
                List<ItemEntity> zoneItems = new ArrayList<>();
                boolean hasNonItem = false;
                for (Entity e : candidates) {
                    if (!VoidStasisPolicy.isInsideSphere(
                            zone.center.x, zone.center.y, zone.center.z,
                            e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
                            zone.radius)) {
                        continue;
                    }
                    if (e instanceof ItemEntity itemEntity) {
                        zoneItems.add(itemEntity);
                    } else if (!(e instanceof Player)) {
                        hasNonItem = true;
                    }
                }
                String zoneKey = StasisTransmutationPolicy.computeZoneKey(zone.center.x, zone.center.y, zone.center.z);
                transmutationZones.add(new StasisTransmutationEngine.ZoneSnapshot(
                    zoneKey, zone.center, zone.radius, zoneItems, hasNonItem));
            }
            if (now % 4L == 0L) {
                emitRefractionBoundary(level, zone, now);
            }
        }

        StasisTransmutationEngine.tickDimension(level, transmutationZones, now);

        // Release any entity that exited all stasis zones or whose zone expired (and fire banked damage!)
        Iterator<Map.Entry<UUID, FrozenRecord>> it = frozenMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, FrozenRecord> entry = it.next();
            UUID uuid = entry.getKey();
            if (stillFrozen.contains(uuid)) {
                continue;
            }
            Entity entity = level.getEntity(uuid);
            if (entity != null && entity.isAlive()) {
                releaseEntity(level, entity, entry.getValue());
            }
            it.remove();
        }
        if (frozenMap.isEmpty()) {
            FROZEN.remove(dim);
        }
    }

    private static int resolveMobAuthorityTier(Mob mob) {
        if (mob instanceof NihilityCreature creature) {
            return Math.max(1, Math.min(5, creature.getTier()));
        }
        return 0;
    }

    public static int resolvePlayerAuthorityTier(Player player) {
        boolean creativeOrSpec = player.isCreative() || player.isSpectator();
        boolean fullPhase = VoidPhaseEvents.hasFullPhase(player);
        boolean weakPhase = VoidPhaseEvents.hasWeakPhase(player);
        int fourPc = NihilityArmorEvents.getArmorSetBonus(player).fourPieceTier();
        boolean endgameRelic = CuriosCompat.hasCurio(player, ModItems.NIHILITY_ABYSS_MANTLE.get())
            || player.getMainHandItem().is(ModItems.COLLAPSE_SIGIL.get())
            || player.getOffhandItem().is(ModItems.COLLAPSE_SIGIL.get());
        int baseTier = VoidStasisPolicy.playerAuthorityTier(fourPc, endgameRelic, weakPhase, fullPhase, creativeOrSpec);
        return TempleSanctuaryPolicy.effectiveAuthorityTierWithSurge(baseTier, TempleSanctuaryEvents.hasSanctuarySurge(player));
    }

    /**
     * Prematurely shatters a timed TIME_STASIS zone near {@code pos}, amplifying banked damage
     * on frozen entities inside by 1.25x and immediately thawing them for Zero-Point Fracture!
     */
    public static Vec3 shatterTimeStasisNear(ServerLevel level, Vec3 pos, double searchRadius) {
        ResourceKey<Level> dim = level.dimension();
        List<TimedZone> zones = TIMED_ZONES.get(dim);
        if (zones == null || zones.isEmpty() || pos == null) {
            return null;
        }
        long now = level.getGameTime();
        TimedZone matched = null;
        double bestDistSq = Double.MAX_VALUE;
        for (TimedZone z : zones) {
            if (now >= z.expiresAt) continue;
            if (VoidStasisPolicy.domainTypeForKind(z.kind) != DomainType.TIME_STASIS) continue;
            double r = z.radiusAt(now);
            double dSq = z.center.distanceToSqr(pos);
            double maxAllowed = (r + searchRadius) * (r + searchRadius);
            if (dSq <= maxAllowed && dSq < bestDistSq) {
                bestDistSq = dSq;
                matched = z;
            }
        }
        if (matched == null) {
            return null;
        }
        zones.remove(matched);
        DIRTY_SYNC_DIMS.add(dim);
        double shatterRadius = matched.radiusAt(now) + 1.0;
        Map<UUID, FrozenRecord> frozenMap = FROZEN.get(dim);
        if (frozenMap != null && !frozenMap.isEmpty()) {
            Iterator<Map.Entry<UUID, FrozenRecord>> it = frozenMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, FrozenRecord> entry = it.next();
                Entity entity = level.getEntity(entry.getKey());
                if (entity != null && entity.isAlive()
                        && entity.position().distanceToSqr(matched.center) <= shatterRadius * shatterRadius) {
                    FrozenRecord rec = entry.getValue();
                    if (rec.bankedDamage > 0.0F) {
                        rec.bankedDamage *= 1.25F;
                    }
                    releaseEntity(level, entity, rec);
                    it.remove();
                }
            }
        }
        return matched.center;
    }

    public static boolean isInsideDomainType(ServerLevel level, Vec3 pos, DomainType type) {
        List<ActiveZone> zones = collectActiveZones(level.dimension(), level.getGameTime());
        for (ActiveZone zone : zones) {
            if (VoidStasisPolicy.domainTypeForKind(zone.kind) != type) {
                continue;
            }
            if (VoidStasisPolicy.isInsideSphere(zone.center.x, zone.center.y, zone.center.z,
                    pos.x, pos.y, pos.z, zone.radius)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Active Time-Stasis counterplay: swinging a Nihility weapon redirects frozen projectiles
     * in front of the player along their look vector at 1.45x speed, flipping ownership so they
     * fire back at enemies the instant stasis thaws.
     */
    public static int tryDeflectFrozenProjectiles(ServerLevel level, Player player) {
        Map<UUID, FrozenRecord> frozenMap = FROZEN.get(level.dimension());
        if (frozenMap == null || frozenMap.isEmpty()) {
            return 0;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        double maxDistSq = VoidStasisPolicy.DEFLECT_REACH_BLOCKS * VoidStasisPolicy.DEFLECT_REACH_BLOCKS;
        int deflected = 0;

        for (Map.Entry<UUID, FrozenRecord> entry : frozenMap.entrySet()) {
            FrozenRecord rec = entry.getValue();
            if (!rec.timeStasis) {
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            boolean isProj = entity instanceof Projectile;
            boolean isSpell = entity instanceof VoidSpellEntity spell && spell.isSeverableSpellProjectile();
            if ((!isProj && !isSpell) || !entity.isAlive()) {
                continue;
            }
            Vec3 toProj = entity.position().subtract(eye);
            double distSq = toProj.lengthSqr();
            if (distSq > maxDistSq) {
                continue;
            }
            if (distSq > 2.25 && toProj.normalize().dot(look) < 0.25) {
                continue;
            }
            double[] newVel = VoidStasisPolicy.computeDeflectedVelocity(
                rec.savedVelocity.x, rec.savedVelocity.y, rec.savedVelocity.z,
                look.x, look.y, look.z);
            rec.savedVelocity = new Vec3(newVel[0], newVel[1], newVel[2]);
            double horiz = Math.sqrt(newVel[0] * newVel[0] + newVel[2] * newVel[2]);
            float newYaw = (float) (Math.atan2(newVel[0], newVel[2]) * (180.0 / Math.PI));
            float newPitch = (float) (Math.atan2(newVel[1], Math.max(1e-5, horiz)) * (180.0 / Math.PI));
            rec.savedYRot = VoidStasisPolicy.sanitizeFrozenRotation(newYaw);
            rec.savedXRot = VoidStasisPolicy.sanitizeFrozenRotation(newPitch);
            if (entity instanceof Projectile projectile) {
                projectile.setOwner(player);
            } else if (entity instanceof VoidSpellEntity spell) {
                spell.markPlayerDeflected(player);
            }
            entity.setYRot(rec.savedYRot);
            entity.setXRot(rec.savedXRot);
            entity.yRotO = rec.savedYRot;
            entity.xRotO = rec.savedXRot;
            NihilityVisualEffects.stasisProjectileDeflect(level, entity.position(), look);
            deflected++;
        }
        if (deflected > 0) {
            VoidPower.add(player, deflected * 3);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.STASIS_DEFLECT_PING.get(), SoundSource.PLAYERS, 0.78F, 1.65F);
            player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_projectile_deflected", deflected));
        }
        return deflected;
    }

    private static boolean isTimeDependentEnvironmental(DamageSource source) {
        return source.is(DamageTypes.ON_FIRE)
            || source.is(DamageTypes.IN_FIRE)
            || source.is(DamageTypes.LAVA)
            || source.is(DamageTypes.DROWN)
            || source.is(DamageTypes.IN_WALL)
            || source.is(DamageTypes.STARVE)
            || source.is(DamageTypes.MAGIC) && source.getEntity() == null
            || source.is(DamageTypes.WITHER)
            || source.is(DamageTypes.FREEZE)
            || source.is(DamageTypes.CACTUS);
    }

    private static void syncZonesToPlayers(ServerLevel level, List<ActiveZone> activeZones) {
        if (level.players().isEmpty()) {
            return;
        }
        double maxDistSq = SpatialDistortionPolicy.SYNC_RANGE_BLOCKS * SpatialDistortionPolicy.SYNC_RANGE_BLOCKS;
        for (ServerPlayer player : level.players()) {
            List<StasisZoneSyncPayload.ZoneEntry> nearby = new ArrayList<>();
            for (ActiveZone zone : activeZones) {
                double dx = zone.center.x - player.getX();
                double dy = zone.center.y - player.getY();
                double dz = zone.center.z - player.getZ();
                if (dx * dx + dy * dy + dz * dz <= maxDistSq) {
                    nearby.add(new StasisZoneSyncPayload.ZoneEntry(
                        zone.center.x, zone.center.y, zone.center.z, (float) zone.radius, zone.kind));
                }
            }
            if (nearby.size() > SpatialDistortionPolicy.MAX_SYNCED_ZONES) {
                nearby.sort(Comparator.comparingDouble(z -> {
                    double dx = z.x() - player.getX();
                    double dy = z.y() - player.getY();
                    double dz = z.z() - player.getZ();
                    return dx * dx + dy * dy + dz * dz;
                }));
                nearby = nearby.subList(0, SpatialDistortionPolicy.MAX_SYNCED_ZONES);
            }
            NihilityNetwork.syncStasisZones(player, nearby);
        }
    }

    private static boolean pruneExpiredZones(ResourceKey<Level> dim, long now) {
        List<TimedZone> list = TIMED_ZONES.get(dim);
        if (list == null) {
            return false;
        }
        boolean removed = list.removeIf(z -> z.expiresAt < now);
        if (list.isEmpty()) {
            TIMED_ZONES.remove(dim);
        }
        return removed;
    }

    private static List<ActiveZone> collectActiveZones(ResourceKey<Level> dim, long now) {
        List<ActiveZone> active = new ArrayList<>();
        List<TimedZone> timed = TIMED_ZONES.get(dim);
        if (timed != null) {
            for (TimedZone z : timed) {
                active.add(new ActiveZone(z.center, z.radiusAt(now), z.kind, z.ownerId, z.domainTier));
            }
        }
        Map<BlockPos, Double> anchors = ANCHOR_ZONES.get(dim);
        if (anchors != null) {
            for (Map.Entry<BlockPos, Double> e : anchors.entrySet()) {
                BlockPos pos = e.getKey();
                active.add(new ActiveZone(Vec3.atCenterOf(pos), e.getValue(),
                    SpatialDistortionPolicy.KIND_ANCHOR, null,
                    VoidStasisPolicy.defaultDomainTierForKind(SpatialDistortionPolicy.KIND_ANCHOR, false)));
            }
        }
        return active;
    }

    private static FrozenRecord captureRecord(Entity entity, long now, boolean timeStasis) {
        Vec3 raw = entity.getDeltaMovement();
        double[] clamped = VoidStasisPolicy.clampStoredVelocity(raw.x, raw.y, raw.z);
        int fallingTime = entity instanceof FallingBlockEntity fb ? Math.max(1, fb.time) : 0;
        int tntFuse = entity instanceof PrimedTnt tnt ? tnt.getFuse() : -1;
        int airSupply = entity instanceof LivingEntity living ? living.getAirSupply() : 300;
        int creeperDir = entity instanceof Creeper creeper ? creeper.getSwellDir() : 0;
        return new FrozenRecord(
            new Vec3(clamped[0], clamped[1], clamped[2]),
            VoidStasisPolicy.sanitizeFrozenRotation(entity.getYRot()),
            VoidStasisPolicy.sanitizeFrozenRotation(entity.getXRot()),
            entity.isNoGravity(),
            entity.getRemainingFireTicks(),
            fallingTime,
            tntFuse,
            airSupply,
            creeperDir,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            now,
            timeStasis
        );
    }

    private static void updatePlayersInStasis(ServerLevel level, List<ActiveZone> activeZones, long now) {
        if (level.players().isEmpty()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            int basePlayerTier = resolvePlayerAuthorityTier(player);
            if (!player.isAlive() || basePlayerTier >= 5) {
                if (AFFECTED_PLAYERS.remove(player.getUUID())) {
                    clearPlayerStasisModifiers(player);
                }
                continue;
            }
            ActiveZone strongestZone = null;
            int strongestGap = Integer.MIN_VALUE;
            int effectiveTierForStrongest = basePlayerTier;
            double px = player.getX();
            double py = player.getY() + player.getBbHeight() * 0.5;
            double pz = player.getZ();

            for (ActiveZone zone : activeZones) {
                if (!SpatialDistortionPolicy.doesKindApplyStasis(zone.kind)) {
                    continue;
                }
                if (VoidStasisPolicy.isInsideSphere(zone.center.x, zone.center.y, zone.center.z, px, py, pz, zone.radius)) {
                    int casterAffinity = (zone.ownerId != null && zone.ownerId.equals(player.getUUID())) ? 1 : 0;
                    int effTier = Math.min(5, basePlayerTier + casterAffinity);
                    int gap = zone.domainTier - effTier;
                    if (gap >= 0 && gap > strongestGap) {
                        strongestGap = gap;
                        strongestZone = zone;
                        effectiveTierForStrongest = effTier;
                    }
                }
            }
            if (strongestZone == null) {
                if (AFFECTED_PLAYERS.remove(player.getUUID())) {
                    clearPlayerStasisModifiers(player);
                }
                continue;
            }
            boolean enteredThisTick = AFFECTED_PLAYERS.add(player.getUUID());
            applyPlayerStasisModifiers(player, strongestZone.domainTier, effectiveTierForStrongest);
            player.resetFallDistance();

            DomainType domainType = VoidStasisPolicy.domainTypeForKind(strongestZone.kind);
            if (domainType == DomainType.EXISTENCE_ERASURE && now % 20L == 0L && strongestGap >= 1) {
                stripBeneficialDurations(player, 25);
                PlayerWeaponActions.applyExistenceReductionStacks(player, now, 1);
            }
            if (now % 10L == 0L || enteredThisTick) {
                int slowAmp = VoidStasisPolicy.playerTieredSlownessAmplifier(strongestZone.domainTier, effectiveTierForStrongest);
                if (slowAmp >= 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 22, slowAmp, true, false, true));
                }
            }

        }
    }

    private static void applyPlayerStasisModifiers(Player player, int domainTier, int effectivePlayerTier) {
        setTransientMultipliedModifier(player, Attributes.MOVEMENT_SPEED, PLAYER_STASIS_MOVE_ID,
            VoidStasisPolicy.playerTieredMoveModifier(domainTier, effectivePlayerTier));
        setTransientMultipliedModifier(player, Attributes.JUMP_STRENGTH, PLAYER_STASIS_JUMP_ID,
            VoidStasisPolicy.playerTieredJumpModifier(domainTier, effectivePlayerTier));
        setTransientMultipliedModifier(player, Attributes.ATTACK_SPEED, PLAYER_STASIS_ATTACK_ID,
            VoidStasisPolicy.playerTieredActionModifier(domainTier, effectivePlayerTier));
        setTransientMultipliedModifier(player, Attributes.BLOCK_BREAK_SPEED, PLAYER_STASIS_BREAK_ID,
            VoidStasisPolicy.playerTieredActionModifier(domainTier, effectivePlayerTier));
        setTransientMultipliedModifier(player, Attributes.GRAVITY, PLAYER_STASIS_GRAVITY_ID,
            VoidStasisPolicy.playerTieredGravityModifier(domainTier, effectivePlayerTier));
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

    /**
     * Non-hard-freeze domain behaviors:
     *  - EXISTENCE_ERASURE: strips beneficial buffs, stacks Existence Reduction, pulls inward, heavy drag
     *  - ORDER_VISCOSITY / same-tier contest: tier-scaled velocity drag & Slowness
     */
    private static void applyDomainEffectFrame(ServerLevel level, Mob mob, ActiveZone zone,
                                               DomainType domainType, boolean sameTier, long now) {
        double drag = sameTier
            ? VoidStasisPolicy.SAME_TIER_VISCOSITY_DRAG
            : VoidStasisPolicy.viscosityDragForZone(zone.kind);
        Vec3 motion = mob.getDeltaMovement();
        Vec3 nextMotion = new Vec3(motion.x * drag, motion.y, motion.z * drag);
        if (domainType == DomainType.EXISTENCE_ERASURE && !sameTier) {
            Vec3 toCenter = zone.center.subtract(mob.position());
            if (toCenter.lengthSqr() > 1.2) {
                nextMotion = nextMotion.add(toCenter.normalize().scale(0.035));
            }
            if (now % 15L == 0L) {
                stripBeneficialDurations(mob, 40);
                if (mob.getAbsorptionAmount() > 0.0F) {
                    mob.setAbsorptionAmount(Math.max(0.0F, mob.getAbsorptionAmount() - 3.0F));
                }
                PlayerWeaponActions.applyExistenceReductionStacks(mob, now, 1);
                Vec3 mp = mob.position().add(0.0, mob.getBbHeight() * 0.55, 0.0);
                NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL,
                    mp.x, mp.y, mp.z, zone.center.x, zone.center.y + 0.5, zone.center.z,
                    0.28F, 12, (byte) 0);
            }
        }
        mob.setDeltaMovement(nextMotion);
        if (now % 10L == 0L) {
            int amp = sameTier ? 0 : (domainType == DomainType.EXISTENCE_ERASURE ? 2 : 1);
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 22, amp, true, false, false));
        }
    }

    private static void stripBeneficialDurations(LivingEntity living, int stripTicks) {
        for (MobEffectInstance inst : living.getActiveEffects()) {
            if (inst.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL
                && !inst.isInfiniteDuration() && inst.getDuration() > 2) {
                MobEffectInstanceDurationAccessor acc = (MobEffectInstanceDurationAccessor) inst;
                acc.templenihility$setDuration(Math.max(1, acc.templenihility$getDuration() - stripTicks));
            }
        }
    }

    /**
     * Genuine Time Stasis frame: freezes physics AND internal timeline
     * (fire/sunlight ticks suppressed, potion timers frozen, air locked, TNT & Creeper fuses paused).
     */
    private static void applyStasisFrame(ServerLevel level, Entity entity, FrozenRecord rec, long now) {
        entity.setNoGravity(true);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        entity.resetFallDistance();

        if (rec.timeStasis) {
            // Suppress fire progression so undead/burning mobs NEVER take sunlight or burn damage during Time Stasis!
            if (entity.getRemainingFireTicks() > 0) {
                entity.setRemainingFireTicks(0);
            }
        }

        if (entity instanceof Projectile) {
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
        } else if (entity instanceof PrimedTnt tnt) {
            tnt.setFuse(Math.max(2, rec.savedTntFuse));
            tnt.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
        } else if (entity instanceof ItemEntity item) {
            if (item.getAge() > 60 && item.lifespan < Integer.MAX_VALUE - 40) {
                item.lifespan += 1;
            }
            item.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
        } else if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setSpeed(0.0F);
            mob.setPos(rec.frozenX, rec.frozenY, rec.frozenZ);
            mob.setYRot(rec.savedYRot);
            mob.setXRot(rec.savedXRot);
            mob.yHeadRot = rec.savedYRot;
            mob.yBodyRot = rec.savedYRot;
            if (rec.timeStasis) {
                // Freeze oxygen & potion timers & Creeper fuse!
                mob.setAirSupply(rec.savedAirSupply);
                for (MobEffectInstance inst : mob.getActiveEffects()) {
                    if (!inst.isInfiniteDuration()) {
                        MobEffectInstanceDurationAccessor acc = (MobEffectInstanceDurationAccessor) inst;
                        acc.templenihility$setDuration(acc.templenihility$getDuration() + 1);
                    }
                }
                if (mob instanceof Creeper creeper) {
                    creeper.setSwellDir(0);
                }
            }
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 10, true, false, false));
        }

        if (rec.timeStasis && (entity instanceof Mob || entity instanceof PrimedTnt || entity instanceof Projectile)
            && (now == rec.frozenAtTick || (now - rec.frozenAtTick) % 14L == 0L)) {
            NihilityVisualEffects.stasisLockFrame(level, entity, 16);
        }
    }

    private static void releaseEntity(ServerLevel level, Entity entity, FrozenRecord rec) {
        entity.setNoGravity(rec.hadNoGravity);
        if (rec.savedFireTicks > 0 && entity.getRemainingFireTicks() <= 0) {
            entity.setRemainingFireTicks(rec.savedFireTicks);
        }
        if (entity instanceof Projectile) {
            entity.setYRot(rec.savedYRot);
            entity.setXRot(rec.savedXRot);
            entity.yRotO = rec.savedYRot;
            entity.xRotO = rec.savedXRot;
        } else if (entity instanceof Creeper creeper && rec.savedCreeperSwellDir > 0) {
            creeper.setSwellDir(rec.savedCreeperSwellDir);
        }
        Vec3 restoredVel = rec.savedVelocity;
        if (entity instanceof LivingEntity living && rec.bankedDamage > 0.01F) {
            restoredVel = restoredVel.add(rec.bankedImpulse);
            DamageSource delayedSource = resolveDelayedDamageSource(level, rec.lastBankedAttacker);
            RELEASING_BANKED_DAMAGE.set(Boolean.TRUE);
            try {
                living.invulnerableTime = 0;
                living.hurtServer(level, delayedSource, rec.bankedDamage);
            } finally {
                RELEASING_BANKED_DAMAGE.set(Boolean.FALSE);
            }
            Vec3 center = living.position().add(0.0, living.getBbHeight() * 0.55, 0.0);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
                center.x, center.y, center.z, center.x, center.y, center.z,
                Math.max(1.1F, living.getBbWidth() * 1.35F), 14, (byte) 0);
            level.playSound(null, living.getX(), living.getY(), living.getZ(),
                ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.88F, 1.05F);
        }
        entity.setDeltaMovement(restoredVel);
        entity.needsSync = true;
        entity.hurtMarked = true;
        if (rec.bankedDamage <= 0.01F && (entity instanceof Mob || entity instanceof Projectile || entity instanceof PrimedTnt)) {
            Vec3 c = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_LOCK_BOX,
                c.x, c.y, c.z, c.x, c.y, c.z,
                Math.max(0.5F, entity.getBbWidth() * 0.85F), 6, (byte) 0);
        }
    }

    private static DamageSource resolveDelayedDamageSource(ServerLevel level, UUID attackerUuid) {
        if (attackerUuid != null) {
            Entity attacker = level.getEntity(attackerUuid);
            if (attacker instanceof Player player) {
                return player.damageSources().playerAttack(player);
            }
            if (attacker instanceof LivingEntity living) {
                return living.damageSources().mobAttack(living);
            }
        }
        return level.damageSources().magic();
    }

    private static void emitRefractionBoundary(ServerLevel level, ActiveZone zone, long now) {
        // Rendered purely by client 3D SpatialDistortionRenderer (no legacy billboard particle clouds).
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
                             long createdAt, long expiresAt, byte kind,
                             UUID ownerId, int domainTier) {
        double radiusAt(long now) {
            return VoidStasisPolicy.interpolateRadius(startRadius, endRadius, createdAt, expiresAt, now);
        }
    }

    private record ActiveZone(Vec3 center, double radius, byte kind, UUID ownerId, int domainTier) {
    }

    private static final class FrozenRecord {
        Vec3 savedVelocity;
        float savedYRot;
        float savedXRot;
        final boolean hadNoGravity;
        final int savedFireTicks;
        final int savedFallingTime;
        final int savedTntFuse;
        final int savedAirSupply;
        final int savedCreeperSwellDir;
        final double frozenX;
        final double frozenY;
        final double frozenZ;
        final long frozenAtTick;
        boolean timeStasis;
        float bankedDamage;
        int bankedHits;
        Vec3 bankedImpulse = Vec3.ZERO;
        UUID lastBankedAttacker;

        private FrozenRecord(Vec3 savedVelocity, float savedYRot, float savedXRot,
                             boolean hadNoGravity, int savedFireTicks, int savedFallingTime,
                             int savedTntFuse, int savedAirSupply, int savedCreeperSwellDir,
                             double frozenX, double frozenY, double frozenZ,
                             long frozenAtTick, boolean timeStasis) {
            this.savedVelocity = savedVelocity;
            this.savedYRot = savedYRot;
            this.savedXRot = savedXRot;
            this.hadNoGravity = hadNoGravity;
            this.savedFireTicks = savedFireTicks;
            this.savedFallingTime = savedFallingTime;
            this.savedTntFuse = savedTntFuse;
            this.savedAirSupply = savedAirSupply;
            this.savedCreeperSwellDir = savedCreeperSwellDir;
            this.frozenX = frozenX;
            this.frozenY = frozenY;
            this.frozenZ = frozenZ;
            this.frozenAtTick = frozenAtTick;
            this.timeStasis = timeStasis;
        }
    }
}
