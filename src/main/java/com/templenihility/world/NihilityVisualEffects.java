package com.templenihility.world;

import com.templenihility.init.ModSounds;
import com.templenihility.action.CreatureActionPolicy.ActionType;
import com.templenihility.entity.CreatureDispositionPolicy.Disposition;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.init.ModParticles;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * Unified pure-Nihility visual & audio emitter.
 * All weapons, bosses, creatures, curios, active artifacts, altars, and stasis interactions
 * broadcast crisp achromatic 3D geometric erasure lines via {@link LineVfxPayload},
 * leaving only ultra-minimal geometric motes as subtle spatial anchors.
 */
public final class NihilityVisualEffects {
    private static final Map<String, Long> LAST_SHARED_SFX_TICK = new ConcurrentHashMap<>();

    public static void onServerStopping(ServerStoppingEvent event) {
        LAST_SHARED_SFX_TICK.clear();
    }

    public enum WeaponAction {
        MISSING_STEP,
        ZERO_THRUST,
        ZERO_SLASH,
        BOUNDARY_BREAK
    }

    public enum Burst {
        SHADOW,
        PURIFY,
        ECHO,
        BARRIER,
        PHASE,
        GRAVITY,
        WAR,
        HEAL,
        NULLIFY,
        STASIS,
        RIFT,
        VOID_BEACON,
        CHAOS
    }

    public static void weaponWindup(Player player, WeaponAction action) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = player.position().add(0.0, 1.0, 0.0);
        switch (action) {
            case MISSING_STEP -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 0.65F, 8, (byte) 1);
                sound(level, player.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.32F, 1.24F);
            }
            case ZERO_THRUST -> {
                sound(level, player.blockPosition(), ModSounds.VOID_THRUST_PIERCE.get(), 0.45F, 1.55F);
            }
            case ZERO_SLASH -> {
                Vec3 tip = center.add(player.getLookAngle().scale(0.85));
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, tip, tip, 0.42F, 8, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.28F, 1.18F);
            }
            case BOUNDARY_BREAK -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center.add(0, -0.7, 0), center, 1.35F, 14, (byte) 1);
                sound(level, player.blockPosition(), ModSounds.EXISTENCE_ERASURE_PULSE.get(), 0.42F, 0.72F);
            }
        }
    }

    public static void missingStep(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 a = from.add(0.0, 0.95, 0.0);
        Vec3 b = to.add(0.0, 0.95, 0.0);
        lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, a, b, 0.55F, 11, (byte) 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, b, b, 0.65F, 8, (byte) 0);
        sound(level, BlockPos.containing(to), ModSounds.DAGGER_PHASE_BLINK.get(), 0.52F, 1.26F);
    }

    public static void daggerBackstab(ServerLevel level, Vec3 from, Vec3 to, LivingEntity target) {
        Vec3 a = from.add(0.0, 0.95, 0.0);
        Vec3 b = to.add(0.0, 0.95, 0.0);
        Vec3 t = target.position().add(0.0, target.getBbHeight() * 0.58, 0.0);
        lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, a, b, 0.50F, 10, (byte) 1);
        lineVfx(level, LineVfxPayload.KIND_DAGGER_BACKSTAB, b, t, (float) Math.max(0.85, target.getBbHeight() * 0.65), 14, (byte) 0);
        sound(level, BlockPos.containing(to), ModSounds.DAGGER_PHASE_BLINK.get(), 0.45F, 1.28F);
        sound(level, target.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.85F, 1.20F);
    }

    public static void zeroThrust(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 a = from.add(0.0, 1.0, 0.0);
        Vec3 b = to.add(0.0, 1.0, 0.0);
        lineVfx(level, LineVfxPayload.KIND_SWORD_THRUST, a, b, 0.95F, 13, (byte) 0);
        sound(level, BlockPos.containing(from), ModSounds.VOID_THRUST_PIERCE.get(), 0.72F, 1.25F);
        sound(level, BlockPos.containing(to), ModSounds.VOID_SLASH.get(), 0.68F, 1.38F);
    }

    public static void riftSlashArc(ServerLevel level, Vec3 origin, Vec3 forward, double radius) {
        Vec3 end = origin.add(forward.normalize().scale(radius));
        lineVfx(level, LineVfxPayload.KIND_RIFT_SLASH, origin, end, (float) radius, 12, (byte) 0);
        sound(level, BlockPos.containing(origin), ModSounds.VOID_SLASH.get(), 0.78F, 1.15F);
        sound(level, BlockPos.containing(origin), ModSounds.RITUAL_RESONANCE.get(), 0.55F, 0.85F);
    }

    public static void axeShatter(ServerLevel level, Vec3 origin, Vec3 forward, double reach, boolean tier3) {
        Vec3 end = origin.add(forward.normalize().scale(reach));
        lineVfx(level, LineVfxPayload.KIND_AXE_SHATTER, origin, end, (float) reach, tier3 ? 16 : 12, (byte) (tier3 ? 1 : 0));
        sound(level, BlockPos.containing(origin), ModSounds.AXE_SHATTER_IMPACT.get(), tier3 ? 0.42F : 0.30F, tier3 ? 0.75F : 1.05F);
        sound(level, BlockPos.containing(origin), ModSounds.VOID_SLASH.get(), 0.75F, 0.68F);
    }

    public static void saintCollapse(ServerLevel level, Vec3 center, double radius) {
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
            center.x, center.y, center.z, center.x, center.y, center.z,
            (float) Math.max(1.8, radius), 24, (byte) 1);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
            center.x, center.y + 0.3, center.z, center.x, center.y + 0.3, center.z,
            (float) Math.max(1.6, radius * 0.65), 18, (byte) 0);
    }

    public static void bossSummonRitual(ServerLevel level, Vec3 center, boolean saint) {
        double height = saint ? 7.5 : 5.5;
        float radius = saint ? 4.4F : 3.2F;
        lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, center, center.add(0.0, height, 0.0),
            radius, saint ? 36 : 28, (byte) (saint ? 1 : 0));
        sound(level, BlockPos.containing(center), ModSounds.BOSS_DOMAIN_SHIFT.get(), 0.95F, saint ? 0.65F : 0.88F);
        sound(level, BlockPos.containing(center), ModSounds.STASIS_DEFLECT_PING.get(), 0.90F, saint ? 0.78F : 1.08F);
    }

    public static void stasisLockFrame(ServerLevel level, Entity target, int durationTicks) {
        Vec3 base = target.position();
        Vec3 top = base.add(0.0, Math.max(0.6, target.getBbHeight()), 0.0);
        float hw = Math.max(0.32F, target.getBbWidth() * 0.58F);
        lineVfx(level, LineVfxPayload.KIND_STASIS_LOCK_BOX, base, top, hw, durationTicks, (byte) 0);
    }

    public static void stasisProjectileDeflect(ServerLevel level, Vec3 pos, Vec3 newDir) {
        Vec3 tip = pos.add(newDir.normalize().scale(1.8));
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, pos, tip, 0.95F, 12, (byte) 1);
        sound(level, BlockPos.containing(pos), ModSounds.STASIS_DEFLECT_PING.get(), 0.85F, 1.24F);
        sound(level, BlockPos.containing(pos), ModSounds.STASIS_LOCK_ON.get(), 0.72F, 1.35F);
    }

    public static void spellTrail(ServerLevel level, Vec3 from, Vec3 to, float width, byte variant) {
        lineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL, from, to, width, 6, variant);
    }

    public static void spellImpact(ServerLevel level, Vec3 pos, float radius) {
        lineVfx(level, LineVfxPayload.KIND_STASIS_CUT, pos, pos, radius, 10, (byte) 1);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, pos, pos, radius * 0.9F, 9, (byte) 0);
    }

    public static void zeroSlash(ServerLevel level, Vec3 start, Vec3 direction, double reach, int chargeTier) {
        chargeTier = Math.max(0, Math.min(3, chargeTier));
        Vec3 fwd = direction.normalize();
        Vec3 mid = start.add(fwd.scale(reach * 0.45));
        Vec3 end = start.add(fwd.scale(reach));
        lineVfx(level, LineVfxPayload.KIND_SWORD_CRESCENT, mid, end, (float) (1.8 + chargeTier * 0.4), 12, (byte) chargeTier);
        lineVfx(level, LineVfxPayload.KIND_SWORD_THRUST, start, end, 0.75F, 10, (byte) 0);
        sound(level, BlockPos.containing(start), ModSounds.VOID_SLASH.get(), 0.85F, 0.72F + chargeTier * 0.08F);
        sound(level, BlockPos.containing(end), SoundEvents.AMETHYST_BLOCK_BREAK, 0.55F, 1.35F);
    }

    public static void zeroSlashWaveStep(ServerLevel level, Vec3 origin, Vec3 direction,
                                         double waveFront, double reach, int chargeTier, int step) {
        chargeTier = Math.max(0, Math.min(3, chargeTier));
        Vec3 fwd = direction.normalize();
        double arcRadius = 1.75 + chargeTier * 0.38 + step * 0.08;
        Vec3 center = origin.add(fwd.scale(waveFront));
        if (step % 2 == 0) {
            Vec3 tip = center.add(fwd.scale(1.6));
            lineVfx(level, LineVfxPayload.KIND_SWORD_CRESCENT, center, tip,
                (float) arcRadius, 10, (byte) ((chargeTier + step / 2) & 3));
        }
        if (step == 0) {
            sound(level, BlockPos.containing(origin), ModSounds.VOID_SLASH.get(), 0.9F, 0.72F + chargeTier * 0.08F);
            sound(level, BlockPos.containing(origin), ModSounds.VOID_THRUST_PIERCE.get(), 0.55F, 1.35F);
        } else if (step == 9) {
            Vec3 end = origin.add(fwd.scale(reach));
            lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, end, end, (float) (1.1 + chargeTier * 0.25), 10, (byte) 0);
            sound(level, BlockPos.containing(end), SoundEvents.AMETHYST_BLOCK_BREAK, 0.62F, 1.35F);
        }
    }

    public static void zeroExecuteBurst(ServerLevel level, LivingEntity target) {
        Vec3 c = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        lineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE, c, c, (float) Math.max(1.15, target.getBbHeight() * 0.75), 16, (byte) 0);
        sound(level, target.blockPosition(), ModSounds.AXE_SHATTER_IMPACT.get(), 0.48F, 1.55F);
        sound(level, target.blockPosition(), ModSounds.STASIS_DEFLECT_PING.get(), 0.85F, 0.78F);
    }

    public static void boundaryBreakWave(ServerLevel level, Vec3 origin, Vec3 direction, int wave) {
        wave = Math.max(0, Math.min(3, wave));
        double distance = 2.3 + wave * 2.55;
        double halfWidth = 2.25 + wave * 0.85;
        Vec3 center = origin.add(direction.scale(distance)).add(0.0, 0.16, 0.0);
        Vec3 tip = center.add(direction.scale(2.4));
        lineVfx(level, LineVfxPayload.KIND_GREATSWORD_CLEAVE, center, tip, (float) halfWidth, 16, (byte) wave);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, (float) (1.45 + wave * 0.45), 12, (byte) 0);
        sound(level, BlockPos.containing(center),
            ModSounds.VOID_COLLAPSE.get(), 0.48F + wave * 0.08F, 0.82F - wave * 0.08F);
    }

    public static void itemUse(Player player, Burst burst) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = player.position().add(0.0, 1.0, 0.0);
        Vec3 look = player.getLookAngle().normalize();
        switch (burst) {
            case SHADOW -> {
                lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, center, center.add(look.scale(2.6)), 0.55F, 12, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.55F, 1.22F);
            }
            case PURIFY -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 2.25F, 16, (byte) 0);
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, center, center.add(0, 1.2, 0), 1.4F, 14, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.STASIS_DEFLECT_PING.get(), 0.9F, 1.25F);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.45F, 1.2F);
            }
            case ECHO -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 2.6F, 16, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.65F, 1.22F);
            }
            case BARRIER -> {
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, center, center, 1.35F, 16, (byte) 1);
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, player.position().add(0, 0.14, 0), center, 1.45F, 14, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.75F, 1.05F);
            }
            case PHASE -> {
                lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, center.subtract(look.scale(1.4)), center.add(look.scale(2.2)), 0.45F, 11, (byte) 1);
                sound(level, player.blockPosition(), ModSounds.BOSS_BEAM_CHARGE.get(), 0.5F, 1.35F);
            }
            case GRAVITY -> {
                Vec3 field = center.add(look.scale(8.0)).add(0.0, 0.4, 0.0);
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, field, field, 2.6F, 18, (byte) 1);
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, center, field, 1.2F, 12, (byte) 0);
                sound(level, BlockPos.containing(field), ModSounds.BOSS_BEAM_CHARGE.get(), 0.7F, 0.75F);
            }
            case WAR -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 3.2F, 16, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 1.0F, 0.78F);
            }
            case HEAL -> {
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, center, center.add(0, 1.4, 0), 1.15F, 14, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.55F, 1.25F);
            }
            case NULLIFY -> {
                lineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE, center, center, 1.85F, 14, (byte) 0);
                sound(level, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, 0.6F, 0.65F);
            }
            case STASIS -> {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 2.2F, 16, (byte) 1);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.55F, 0.76F);
            }
            case RIFT -> {
                lineVfx(level, LineVfxPayload.KIND_RIFT_SLASH, center, center.add(look.scale(2.8)), 2.2F, 12, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.BOSS_BEAM_CHARGE.get(), 0.65F, 0.85F);
            }
            case VOID_BEACON -> {
                lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, player.position(), player.position().add(0, 4.0, 0), 2.6F, 20, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.8F, 1.20F);
            }
            case CHAOS -> {
                lineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE, center, center, 1.8F, 14, (byte) 0);
                sound(level, player.blockPosition(), ModSounds.RITUAL_RESONANCE.get(), 0.7F, 1.28F);
            }
        }
    }

    public static void lanternPulse(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = player.position().add(0.0, 1.0, 0.0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 0.85F, 10, (byte) 0);
        sound(level, player.blockPosition(), ModSounds.STASIS_DEFLECT_PING.get(), 0.35F, 1.24F);
    }

    public static void voidPhaseTrail(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        spark(level, player.position().add(0.0, 0.35, 0.0), mote(), 0.0, 0.005, 0.0);
        if (player.tickCount % 48 == 0) {
            Vec3 base = player.position().add(0.0, 0.12, 0.0);
            lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, base, base, 0.65F, 12, (byte) 0);
        }
    }

    public static void magnetPulse(Player player, int targetCount) {
        if (!(player.level() instanceof ServerLevel level) || targetCount <= 0) {
            return;
        }
        Vec3 center = player.position().add(0.0, 0.75, 0.0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 0.95F, 10, (byte) 1);
    }

    public static void creatureFlow(NihilityCreature creature) {
        if (!(creature.level() instanceof ServerLevel level)) {
            return;
        }
        int tier = Math.max(1, Math.min(5, creature.getTier()));
        if (creature.tickCount % (tier >= 4 ? 14 : 22) != 0) {
            return;
        }
        double height = Math.max(1.5, creature.getBbHeight() * 0.75);
        double radius = 0.24 + tier * 0.05;
        double angle = (creature.tickCount * 0.14) + tier;
        Vec3 pt = new Vec3(
            creature.getX() + Math.cos(angle) * radius,
            creature.getY() + 0.3 + ((creature.tickCount % 3) * 0.28) * height,
            creature.getZ() + Math.sin(angle) * radius
        );
        spark(level, pt, mote(), -Math.sin(angle) * 0.004, 0.003, Math.cos(angle) * 0.004);
    }

    public static void creatureActionWindup(NihilityCreature creature, ActionType action, LivingEntity target) {
        if (!(creature.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = creature.position().add(0.0, creature.getBbHeight() * 0.56, 0.0);
        Vec3 aim = target != null
            ? target.position().add(0.0, target.getBbHeight() * 0.55, 0.0)
            : center.add(creature.getLookAngle().scale(3.0));
        switch (action) {
            case FOLLOWER_INTERCEPT, ENVOY_BACKSTEP ->
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, creature.position().add(0, 0.18, 0), center, 1.55F, 12, (byte) 1);
            case ENVOY_RIFT_DIRECTION ->
                lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_TELEGRAPH, center, aim, 0.45F, 12, (byte) 0);
            case GRAND_ENVOY_DOMAIN, GRAND_ENVOY_SHIELD ->
                lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, creature.position(), creature.position().add(0, 3.6, 0), 2.4F, 16, (byte) 0);
            case SAINT_ERASURE_LINE ->
                lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_TELEGRAPH, center, aim, 0.95F, 14, (byte) 1);
            case SAINT_MISSING_ZONE, SAINT_VOID_TERMINUS ->
                lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, creature.position(), creature.position().add(0, 5.5, 0), 3.2F, 20, (byte) 1);
            default ->
                lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, center, aim, 0.85F, 10, (byte) 0);
        }
    }

    public static void weaponHitBurst(ServerLevel level, LivingEntity target, WeaponAction action) {
        Vec3 c = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        float rad = action == WeaponAction.BOUNDARY_BREAK ? 1.25F : 0.78F;
        lineVfx(level, LineVfxPayload.KIND_STASIS_CUT, c, c, rad, 9, (byte) action.ordinal());
    }

    public static void creatureMeleeStrike(NihilityCreature creature, Entity target) {
        if (!(creature.level() instanceof ServerLevel level)) {
            return;
        }
        int tier = creature.getTier();
        Vec3 from = creature.position().add(0.0, creature.getBbHeight() * 0.58, 0.0);
        Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        Vec3 dir = to.subtract(from);
        if (dir.lengthSqr() < 1.0E-5) dir = creature.getLookAngle();
        dir = dir.normalize();
        float radius = (float) (1.2 + tier * 0.24);
        if (tier >= 5) {
            lineVfx(level, LineVfxPayload.KIND_SWORD_CRESCENT, from.add(dir.scale(0.8)), to.add(dir.scale(1.2)), radius, 10, (byte) (creature.tickCount & 3));
        } else if (tier == 3) {
            lineVfx(level, LineVfxPayload.KIND_DAGGER_BACKSTAB, from, to, radius * 0.75F, 10, (byte) 0);
        } else if (tier == 2) {
            lineVfx(level, LineVfxPayload.KIND_RIFT_SLASH, from, from.add(dir.scale(radius * 1.4)), radius, 10, (byte) 0);
        } else {
            lineVfx(level, LineVfxPayload.KIND_STASIS_CUT, to, to, radius * 0.65F, 9, (byte) tier);
        }
        sound(level, creature.blockPosition(), ModSounds.VOID_SLASH.get(),
            0.52F + tier * 0.06F, Math.max(0.62F, 1.32F - tier * 0.12F));
    }

    public static void creatureIntercept(NihilityCreature creature, LivingEntity target, boolean hit) {
        if (!(creature.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = creature.position().add(0.0, 1.0, 0.0);
        Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
        lineVfx(level, LineVfxPayload.KIND_SWORD_THRUST, from, to, 0.72F, 10, (byte) (hit ? 1 : 0));
        if (hit) {
            lineVfx(level, LineVfxPayload.KIND_STASIS_CUT, to, to, 0.9F, 10, (byte) 2);
            sound(level, target.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.65F, 1.2F);
        }
    }

    public static void creatureBackstep(NihilityCreature creature, LivingEntity target) {
        if (!(creature.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = creature.position().add(0.0, 0.9, 0.0);
        Vec3 away = from.subtract(target.position().add(0.0, 0.9, 0.0));
        Vec3 to = from.add((away.lengthSqr() > 1.0E-4 ? away.normalize() : creature.getLookAngle().scale(-1)).scale(2.4));
        lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, from, to, 0.45F, 10, (byte) 0);
        sound(level, creature.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.35F, 1.22F);
    }

    public static void saintChallengeStart(NihilityCreature saint, BlockPos origin) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 c = Vec3.atBottomCenterOf(origin);
        lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, c, c.add(0, 8.5, 0), 5.2F, 36, (byte) 1);
        sound(level, origin, ModSounds.BOSS_DOMAIN_SHIFT.get(), 1.0F, 0.62F);
    }

    public static void saintChallengeDeclarationPulse(NihilityCreature saint) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 c = saint.position().add(0, 1.6, 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c, c, 3.6F, 16, (byte) 0);
    }

    public static void saintChallengeBoundary(NihilityCreature saint, BlockPos origin) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 c = Vec3.atBottomCenterOf(origin).add(0, 0.2, 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c, c, 12.0F, 20, (byte) 0);
    }

    public static void saintChallengeEnd(NihilityCreature saint, boolean victory) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 c = saint.position().add(0, 1.4, 0);
        lineVfx(level, victory ? LineVfxPayload.KIND_ZERO_EXECUTE : LineVfxPayload.KIND_STASIS_RELEASE, c, c, 4.2F, 28, (byte) 0);
        sound(level, saint.blockPosition(), ModSounds.EXISTENCE_ERASURE_PULSE.get(), 0.95F, victory ? 1.15F : 0.65F);
    }

    public static void saintErasureLineTelegraph(NihilityCreature saint, Vec3 origin, Vec3 direction) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 end = origin.add(direction.normalize().scale(22.0));
        lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_TELEGRAPH, origin, end, 1.25F, 12, (byte) 1);
    }

    public static void saintErasureLineResolve(NihilityCreature saint, Vec3 origin,
                                               Vec3 direction, boolean anyHit) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        Vec3 end = origin.add(direction.normalize().scale(anyHit ? 24.0 : 20.0));
        lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_RESOLVE, origin, end, 1.35F, 18, (byte) 1);
        sound(level, BlockPos.containing(origin), ModSounds.BOSS_BEAM_FIRE.get(), 0.9F, 0.62F);
        sound(level, BlockPos.containing(origin), SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.55F);
    }

    public static void saintMissingZonesTelegraph(NihilityCreature saint, Vec3[] centers) {
        if (!(saint.level() instanceof ServerLevel level) || centers == null) return;
        for (Vec3 c : centers) {
            if (c != null) {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c.add(0, 0.14, 0), c, 2.8F, 16, (byte) 1);
            }
        }
    }

    public static void saintMissingZonesActivate(NihilityCreature saint, Vec3[] centers) {
        if (!(saint.level() instanceof ServerLevel level) || centers == null) return;
        for (Vec3 c : centers) {
            if (c != null) {
                lineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE, c.add(0, 1.2, 0), c, 2.4F, 18, (byte) 0);
                sound(level, BlockPos.containing(c), ModSounds.EXISTENCE_ERASURE_PULSE.get(), 0.72F, 0.72F);
            }
        }
    }

    public static void saintMissingZonesPulse(NihilityCreature saint, Vec3[] centers) {
        if (!(saint.level() instanceof ServerLevel level) || centers == null) return;
        for (Vec3 c : centers) {
            if (c != null) {
                lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c.add(0, 0.18, 0), c, 2.6F, 12, (byte) 0);
            }
        }
    }

    public static void saintVoidTerminusTelegraph(NihilityCreature saint, Vec3 center) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, center, center.add(0, 12.0, 0), 6.0F, 24, (byte) 1);
    }

    public static void saintVoidTerminusActivate(NihilityCreature saint, Vec3 center) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_RESOLVE, center.add(0, 14.0, 0), center, 3.2F, 26, (byte) 1);
        lineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE, center.add(0, 1.0, 0), center, 6.2F, 24, (byte) 1);
        sound(level, BlockPos.containing(center), ModSounds.VOID_COLLAPSE.get(), 1.0F, 0.55F);
        sound(level, BlockPos.containing(center), ModSounds.EXISTENCE_ERASURE_PULSE.get(), 0.95F, 0.58F);
    }

    public static void saintVoidTerminusPulse(NihilityCreature saint, Vec3 center, double radius) {
        if (!(saint.level() instanceof ServerLevel level)) return;
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center.add(0, 0.22, 0), center, (float) radius, 12, (byte) 1);
    }

    public static void grandEnvoyDomainStart(NihilityCreature envoy, BlockPos origin) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        Vec3 c = Vec3.atBottomCenterOf(origin);
        lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, c, c.add(0, 6.0, 0), 4.6F, 28, (byte) 0);
        sound(level, origin, ModSounds.RITUAL_RESONANCE.get(), 0.95F, 0.78F);
    }

    public static void grandEnvoyDomainPulse(ServerLevel level, Vec3 center, double radius) {
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center.add(0, 0.16, 0), center, (float) radius, 14, (byte) 0);
    }

    public static void grandEnvoyDomainDrag(Player player, Vec3 center) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 p = player.position().add(0, 0.9, 0);
        lineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL, p, center.add(0, 0.9, 0), 0.35F, 8, (byte) 0);
    }

    public static void grandEnvoyShieldRaised(NihilityCreature envoy, int charges) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        Vec3 c = envoy.position().add(0, 1.4, 0);
        lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, c, c, 1.9F + charges * 0.2F, 16, (byte) 1);
        sound(level, envoy.blockPosition(), ModSounds.STASIS_LOCK_ON.get(), 0.9F, 0.78F);
    }

    public static void grandEnvoyShieldPulse(NihilityCreature envoy, int charges) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        Vec3 c = envoy.position().add(0, 1.3, 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c, c, 1.65F + charges * 0.15F, 12, (byte) 0);
    }

    public static void grandEnvoyShieldImpact(NihilityCreature envoy, int chargesLeft) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        Vec3 c = envoy.position().add(0, 1.4, 0);
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, c, c.add(envoy.getLookAngle().scale(2.0)), 1.5F, 12, (byte) 0);
        sound(level, envoy.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F, 0.95F + chargesLeft * 0.1F);
    }

    public static void grandEnvoyRecall(NihilityCreature envoy, NihilityCreature ally,
                                        Vec3 from, Vec3 to) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        lineVfx(level, LineVfxPayload.KIND_DAGGER_DASH, from.add(0, 1.0, 0), to.add(0, 1.0, 0), 0.75F, 14, (byte) 0);
        sound(level, BlockPos.containing(to), ModSounds.DAGGER_PHASE_BLINK.get(), 0.65F, 0.92F);
    }

    public static void followerProjectileGuard(NihilityCreature follower, NihilityCreature protectedAlly,
                                               Vec3 impactPos) {
        if (!(follower.level() instanceof ServerLevel level)) return;
        Vec3 dir = impactPos.subtract(follower.position().add(0, 1.1, 0));
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, impactPos, impactPos.add(dir), 1.15F, 12, (byte) 0);
        sound(level, BlockPos.containing(impactPos), ModSounds.STASIS_LOCK_ON.get(), 0.78F, 1.15F);
    }

    public static void envoyProjectileDeflect(NihilityCreature envoy, Vec3 position, Vec3 reflected) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, position, position.add(reflected.scale(2.5)), 1.05F, 12, (byte) 1);
        sound(level, BlockPos.containing(position), ModSounds.STASIS_DEFLECT_PING.get(), 0.75F, 1.24F);
    }

    public static void envoyRiftTelegraph(NihilityCreature envoy, LivingEntity target) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        Vec3 a = envoy.position().add(0, 1.1, 0);
        Vec3 b = target.position().add(0, target.getBbHeight() * 0.55, 0);
        lineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_TELEGRAPH, a, b, 0.55F, 10, (byte) 0);
    }

    public static void envoyRiftDirection(NihilityCreature envoy, LivingEntity target,
                                          Vec3 from, Vec3 to, boolean moved) {
        if (!(envoy.level() instanceof ServerLevel level)) return;
        lineVfx(level, moved ? LineVfxPayload.KIND_DAGGER_DASH : LineVfxPayload.KIND_DAGGER_BACKSTAB, from.add(0, 1.0, 0), to.add(0, 1.0, 0), 1.15F, 12, (byte) 0);
        sound(level, BlockPos.containing(to), ModSounds.DAGGER_PHASE_BLINK.get(), 0.65F, 1.24F);
    }

    public static void gravityFieldPulse(ServerLevel level, Vec3 center, int age, int targetCount) {
        if (NihilityVfxPolicy.shouldEmitFieldPulse(age)) {
            lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 3.2F,
                NihilityVfxPolicy.FIELD_PULSE_DURATION_TICKS, (byte) 1);
        }
    }

    public static void vaultOpen(ServerLevel level, BlockPos pos, int vaultCount) {
        Vec3 c = Vec3.atCenterOf(pos);
        lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, c, c.add(0, 0.8, 0), 0.95F, 12, (byte) 0);
        sound(level, pos, ModSounds.STASIS_DEFLECT_PING.get(), 0.45F, 1.25F);
    }

    public static void vaultUpgrade(ServerLevel level, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        lineVfx(level, LineVfxPayload.KIND_SUMMON_RITUAL, c.add(0, -0.4, 0), c.add(0, 1.8, 0), 1.25F, 18, (byte) 0);
        sound(level, pos, ModSounds.RITUAL_RESONANCE.get(), 0.65F, 1.22F);
    }

    public static void barrierPulse(Player player, int charges) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c, c, 1.15F + charges * 0.12F, 10, (byte) 0);
    }

    public static void barrierImpact(Player player, Vec3 impact) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 dir = impact.subtract(player.position().add(0, 1.0, 0));
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, impact, impact.add(dir), 0.95F, 10, (byte) 0);
        sound(level, player.blockPosition(), ModSounds.STASIS_LOCK_ON.get(), 0.65F, 1.35F);
    }

    public static void barrierBreak(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE, c, c, 1.65F, 12, (byte) 0);
        sound(level, player.blockPosition(), SoundEvents.GLASS_BREAK, 0.72F, 0.85F);
    }

    public static void nullificationPulse(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE, c, c, 1.65F, 12, (byte) 0);
    }

    public static void stasisPulse(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) return;
        stasisLockFrame(level, target, 12);
    }

    public static void soulShieldImpact(Player player, float absorbed) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, c, c, Math.min(1.8F, 0.9F + absorbed * 0.08F), 10, (byte) 0);
    }

    public static void riftFieldPulse(ServerLevel level, Vec3 center, int age, int targetCount) {
        if (NihilityVfxPolicy.shouldEmitFieldPulse(age)) {
            lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, center, center, 2.8F,
                NihilityVfxPolicy.FIELD_PULSE_DURATION_TICKS, (byte) 0);
        }
    }

    public static void drumPulse(Player player, int hits) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 0.25, 0);
        lineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING, c, c, 3.6F, 16, (byte) 0);
        sound(level, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.9F, 0.65F);
    }

    public static void phaseDodgeBurst(Player player, boolean playAudio) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE, c, c.add(0, 0.8, 0), 1.05F, 12, (byte) 1);
        if (playAudio) {
            sound(level, player.blockPosition(), ModSounds.DAGGER_PHASE_BLINK.get(), 0.45F, 1.26F);
        }
    }

    public static void wardMembraneFlash(Player player, Vec3 attackerPos) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Vec3 c = player.position().add(0, 1.1, 0);
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, c, attackerPos, 1.05F, 11, (byte) 0);
        sound(level, player.blockPosition(), ModSounds.STASIS_DEFLECT_PING.get(), 0.65F, 1.20F);
    }

    public static void abyssSiphonArc(ServerLevel level, LivingEntity target, Player attacker) {
        Vec3 from = target.position().add(0, target.getBbHeight() * 0.55, 0);
        Vec3 to = attacker.position().add(0, 1.0, 0);
        lineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL, from, to, 0.45F, 10, (byte) 0);
    }

    public static void chaosGauntletBurst(ServerLevel level, LivingEntity target) {
        Vec3 c = target.position().add(0, target.getBbHeight() * 0.55, 0);
        lineVfx(level, LineVfxPayload.KIND_STASIS_CUT, c, c, 0.95F, 10, (byte) 3);
    }

    public static void abyssSlamWave(ServerLevel level, Player player) {
        Vec3 c = player.position().add(0, 0.16, 0);
        lineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE, c, c, 4.4F, 18, (byte) 0);
        sound(level, player.blockPosition(), ModSounds.VOID_COLLAPSE.get(), 0.72F, 0.75F);
    }

    public static void sentinelDeflectBurst(ServerLevel level, Vec3 hitLoc) {
        lineVfx(level, LineVfxPayload.KIND_DEFLECT_PLANE, hitLoc, hitLoc.add(0, 1.2, 0), 1.15F, 12, (byte) 1);
        sound(level, BlockPos.containing(hitLoc), ModSounds.STASIS_DEFLECT_PING.get(), 0.75F, 1.26F);
    }

    private static void lineVfx(ServerLevel level, byte kind, Vec3 a, Vec3 b, float radius, int durationTicks, byte variant) {
        NihilityNetwork.broadcastLineVfx(level, kind, a.x, a.y, a.z, b.x, b.y, b.z, radius, durationTicks, variant);
    }

    private static void spark(ServerLevel level, Vec3 point, ParticleOptions particle,
                              double vx, double vy, double vz) {
        level.sendParticles(particle, point.x, point.y, point.z, 0, vx, vy, vz, 1.0);
    }

    private static ParticleOptions mote() {
        return ModParticles.NIHILITY_MOTE.get();
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        String sharedKey = sharedSfxKey(sound);
        float finalPitch = pitch;
        if (sharedKey != null) {
            finalPitch = NihilityVfxPolicy.clampSharedSfxPitch(pitch);
            String throttleKey = level.dimension().identifier() + ":" + sharedKey;
            if (!NihilityVfxPolicy.shouldEmitSharedSfx(
                    LAST_SHARED_SFX_TICK, throttleKey, level.getGameTime(),
                    NihilityVfxPolicy.SHARED_SFX_COOLDOWN_TICKS)) {
                return;
            }
        }
        level.playSound(null, pos, sound, SoundSource.PLAYERS, volume, finalPitch);
    }

    private static String sharedSfxKey(SoundEvent sound) {
        if (sound == ModSounds.STASIS_DEFLECT_PING.get()) {
            return "stasis_deflect_ping";
        }
        if (sound == ModSounds.DAGGER_PHASE_BLINK.get()) {
            return "dagger_phase_blink";
        }
        if (sound == ModSounds.RITUAL_RESONANCE.get()) {
            return "ritual_resonance";
        }
        return null;
    }

    private NihilityVisualEffects() {
    }
}
