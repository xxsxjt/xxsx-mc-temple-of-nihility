package com.templenihility.stasis;

import com.templenihility.TempleNihilityMod;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.stasis.StasisTransmutationPolicy.IngredientSpec;
import com.templenihility.stasis.StasisTransmutationPolicy.MatchResult;
import com.templenihility.stasis.StasisTransmutationPolicy.RecipeSpec;
import com.templenihility.stasis.StasisTransmutationPolicy.TriggerMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * World-space Stasis Transmutation simulation engine ("停滞凝变").
 *
 * <p>Operates directly on suspended {@link ItemEntity} stacks inside active Void Stasis fields:
 * <ul>
 *   <li>{@link TriggerMode#AUTO_COMPLETE} recipes charge mid-air and condense automatically.</li>
 *   <li>{@link TriggerMode#RELEASE_SNAP} recipes charge to a primed halo state and snap-forge
 *       at the 3D centroid the exact tick the stasis field collapses / thaws.</li>
 * </ul>
 */
public final class StasisTransmutationEngine {
    private static final String IMMUNE_UNTIL_KEY = TempleNihilityMod.MOD_ID + ".StasisTransmuteImmuneUntil";
    private static final Map<ResourceKey<Level>, Map<String, ZoneReaction>> REACTIONS = new HashMap<>();

    public record ZoneSnapshot(String key, Vec3 center, double radius,
                               List<ItemEntity> frozenItems, boolean hasNonItemFrozenEntity) {
    }

    private static final class ZoneReaction {
        String recipeId;
        int chargeTicks;
        boolean primed;
        boolean notifiedPrimed;
        Vec3 lastCentroid;
        List<UUID> participatingItemIds = List.of();
        long lastSeenTick;
    }

    private StasisTransmutationEngine() {
    }

    public static void clearAll() {
        REACTIONS.clear();
    }

    /**
     * Advances all active stasis-field item transmutations for this tick, and executes any
     * primed {@link TriggerMode#RELEASE_SNAP} reactions whose stasis field just closed/thawed.
     */
    public static void tickDimension(ServerLevel level, List<ZoneSnapshot> activeZones, long now) {
        ResourceKey<Level> dim = level.dimension();
        Map<String, ZoneReaction> dimMap = REACTIONS.computeIfAbsent(dim, k -> new HashMap<>());
        Set<String> activeKeys = new HashSet<>();

        for (ZoneSnapshot zone : activeZones) {
            activeKeys.add(zone.key());
            processActiveZone(level, dimMap, zone, now);
        }

        // Any zone key that was present previously and is now gone just thawed/collapsed!
        Iterator<Map.Entry<String, ZoneReaction>> it = dimMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ZoneReaction> entry = it.next();
            if (activeKeys.contains(entry.getKey())) {
                continue;
            }
            ZoneReaction reaction = entry.getValue();
            if (reaction.primed && reaction.recipeId != null) {
                RecipeSpec spec = StasisTransmutationPolicy.findById(reaction.recipeId);
                if (spec != null && spec.triggerMode() == TriggerMode.RELEASE_SNAP) {
                    executeThawSnap(level, spec, reaction, now);
                }
            }
            it.remove();
        }
    }

    private static void processActiveZone(ServerLevel level, Map<String, ZoneReaction> dimMap,
                                          ZoneSnapshot zone, long now) {
        List<ItemEntity> eligible = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        for (ItemEntity item : zone.frozenItems()) {
            if (!item.isAlive() || item.getItem().isEmpty()) {
                continue;
            }
            long immuneUntil = item.getPersistentData().getLongOr(IMMUNE_UNTIL_KEY, 0L);
            if (now < immuneUntil) {
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
            eligible.add(item);
            counts.merge(id, item.getItem().getCount(), Integer::sum);
        }

        MatchResult match = StasisTransmutationPolicy.findBestMatch(counts);
        if (match == null) {
            dimMap.remove(zone.key());
            return;
        }

        RecipeSpec spec = match.recipe();
        ZoneReaction reaction = dimMap.computeIfAbsent(zone.key(), k -> new ZoneReaction());
        if (!spec.id().equals(reaction.recipeId)) {
            reaction.recipeId = spec.id();
            reaction.chargeTicks = 0;
            reaction.primed = false;
            reaction.notifiedPrimed = false;
        }
        reaction.lastSeenTick = now;

        List<ItemEntity> participants = collectParticipants(eligible, spec);
        Vec3 centroid = computeCentroid(participants, zone.center());
        reaction.lastCentroid = centroid;
        reaction.participatingItemIds = participants.stream().map(Entity::getUUID).toList();

        int step = StasisTransmutationPolicy.computeChargeStep(spec, zone.hasNonItemFrozenEntity());
        reaction.chargeTicks = Math.min(spec.chargeTicks(), reaction.chargeTicks + step);
        float progress = Math.min(1.0F, (float) reaction.chargeTicks / Math.max(1.0F, (float) spec.chargeTicks()));

        emitChargingVisuals(level, participants, centroid, progress, reaction.primed, now);

        if (StasisTransmutationPolicy.isChargeReady(reaction.chargeTicks, spec)) {
            if (spec.triggerMode() == TriggerMode.AUTO_COMPLETE) {
                if (performTransmutation(level, spec, participants, match.batchCount(), centroid, now, false)) {
                    dimMap.remove(zone.key());
                }
            } else {
                reaction.primed = true;
                if (!reaction.notifiedPrimed) {
                    reaction.notifiedPrimed = true;
                    level.playSound(null, centroid.x, centroid.y, centroid.z,
                        ModSounds.ALTAR_RITUAL_CHIME.get(), SoundSource.BLOCKS, 0.85F, 1.38F);
                    level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                        centroid.x, centroid.y, centroid.z, 3, 0.15, 0.15, 0.15, 0.0);
                    level.sendParticles(ModParticles.ZERO_SIGIL.get(),
                        centroid.x, centroid.y, centroid.z, 6, 0.35, 0.25, 0.35, 0.0);
                    notifyNearbyPlayers(level, centroid,
                        Component.translatable("message.templenihility.stasis_transmute_primed"));
                }
            }
        }
    }

    private static void executeThawSnap(ServerLevel level, RecipeSpec spec, ZoneReaction reaction, long now) {
        List<ItemEntity> liveParticipants = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        for (UUID id : reaction.participatingItemIds) {
            Entity entity = level.getEntity(id);
            if (entity instanceof ItemEntity item && item.isAlive() && !item.getItem().isEmpty()) {
                String itemId = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
                liveParticipants.add(item);
                counts.merge(itemId, item.getItem().getCount(), Integer::sum);
            }
        }
        int batches = Math.min(
            StasisTransmutationPolicy.MAX_BATCH_PER_TRIGGER,
            StasisTransmutationPolicy.computeMaxBatches(spec, counts));
        if (batches <= 0) {
            return;
        }
        Vec3 centroid = computeCentroid(liveParticipants, reaction.lastCentroid != null ? reaction.lastCentroid : Vec3.ZERO);
        performTransmutation(level, spec, liveParticipants, batches, centroid, now, true);
    }

    private static boolean performTransmutation(ServerLevel level, RecipeSpec spec,
                                                List<ItemEntity> participants, int batches,
                                                Vec3 centroid, long now, boolean isThawSnap) {
        if (batches <= 0) {
            return false;
        }
        Identifier outId = Identifier.tryParse(spec.outputItemId());
        if (outId == null) {
            return false;
        }
        Item outItem = BuiltInRegistries.ITEM.getValue(outId);
        if (outItem == Items.AIR) {
            return false;
        }

        // Verify exact counts again before mutating anything (zero duping, zero item loss)
        Map<String, Integer> needed = new HashMap<>();
        for (IngredientSpec ing : spec.ingredients()) {
            needed.merge(ing.itemId(), ing.count() * batches, Integer::sum);
        }
        Map<String, Integer> available = new HashMap<>();
        for (ItemEntity item : participants) {
            if (!item.isAlive() || item.getItem().isEmpty()) {
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
            available.merge(id, item.getItem().getCount(), Integer::sum);
        }
        for (Map.Entry<String, Integer> req : needed.entrySet()) {
            if (available.getOrDefault(req.getKey(), 0) < req.getValue()) {
                return false;
            }
        }

        // Consume exact ingredient amounts cleanly
        for (Map.Entry<String, Integer> req : needed.entrySet()) {
            int remaining = req.getValue();
            for (ItemEntity item : participants) {
                if (remaining <= 0 || !item.isAlive() || item.getItem().isEmpty()) {
                    continue;
                }
                String id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
                if (!id.equals(req.getKey())) {
                    continue;
                }
                ItemStack stack = item.getItem();
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
                if (stack.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(stack);
                }
            }
        }

        // Spawn forged output stack(s) respecting max stack size, immune to immediate re-consumption
        int totalOut = spec.outputCount() * batches;
        int maxStack = Math.max(1, outItem.getDefaultMaxStackSize());
        int spawned = totalOut;
        while (spawned > 0) {
            int chunk = Math.min(spawned, maxStack);
            ItemStack resultStack = new ItemStack(outItem, chunk);
            ItemEntity resultEntity = new ItemEntity(level, centroid.x, centroid.y + 0.12, centroid.z, resultStack);
            resultEntity.setDeltaMovement(0.0, isThawSnap ? 0.20 : 0.12, 0.0);
            resultEntity.setPickUpDelay(10);
            resultEntity.getPersistentData().putLong(
                IMMUNE_UNTIL_KEY, now + StasisTransmutationPolicy.OUTPUT_IMMUNITY_TICKS);
            level.addFreshEntity(resultEntity);
            spawned -= chunk;
        }

        // Audio-visual climax
        level.playSound(null, centroid.x, centroid.y, centroid.z,
            ModSounds.ALTAR_STRIPPING_COMPLETE.get(), SoundSource.BLOCKS,
            isThawSnap ? 1.0F : 0.78F, isThawSnap ? 1.18F : 1.05F);
        level.sendParticles(ModParticles.ZERO_SIGIL.get(),
            centroid.x, centroid.y + 0.15, centroid.z, isThawSnap ? 12 : 7, 0.38, 0.30, 0.38, 0.01);
        level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            centroid.x, centroid.y + 0.15, centroid.z, isThawSnap ? 5 : 3, 0.25, 0.18, 0.25, 0.01);

        if (isThawSnap) {
            ItemStack display = new ItemStack(outItem, totalOut);
            notifyNearbyPlayers(level, centroid,
                Component.translatable("message.templenihility.stasis_transmute_complete",
                    totalOut, display.getHoverName()));
        }
        return true;
    }

    private static List<ItemEntity> collectParticipants(List<ItemEntity> eligible, RecipeSpec spec) {
        Set<String> neededIds = new HashSet<>();
        for (IngredientSpec ing : spec.ingredients()) {
            neededIds.add(ing.itemId());
        }
        List<ItemEntity> result = new ArrayList<>();
        for (ItemEntity item : eligible) {
            String id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
            if (neededIds.contains(id)) {
                result.add(item);
            }
        }
        return result;
    }

    private static Vec3 computeCentroid(List<ItemEntity> items, Vec3 fallback) {
        if (items.isEmpty()) {
            return fallback;
        }
        double sx = 0.0;
        double sy = 0.0;
        double sz = 0.0;
        for (ItemEntity item : items) {
            sx += item.getX();
            sy += item.getY() + 0.25;
            sz += item.getZ();
        }
        double inv = 1.0 / items.size();
        return new Vec3(sx * inv, sy * inv, sz * inv);
    }

    private static void emitChargingVisuals(ServerLevel level, List<ItemEntity> participants,
                                            Vec3 centroid, float progress, boolean primed, long now) {
        if (primed) {
            if (now % 8L == 0L) {
                double ang = (now * 0.28) % (Math.PI * 2.0);
                double r = 0.55;
                level.sendParticles(ModParticles.ZERO_SIGIL.get(),
                    centroid.x + Math.cos(ang) * r, centroid.y, centroid.z + Math.sin(ang) * r,
                    1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                    centroid.x, centroid.y, centroid.z, 1, 0.08, 0.08, 0.08, 0.0);
            }
            return;
        }
        if (now % 4L == 0L) {
            double ang = (now * 0.35) % (Math.PI * 2.0);
            double orbitR = 0.45 * (1.0 - 0.5 * progress);
            for (ItemEntity item : participants) {
                double ix = item.getX();
                double iy = item.getY() + 0.25;
                double iz = item.getZ();
                level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                    ix + Math.cos(ang) * orbitR, iy, iz + Math.sin(ang) * orbitR,
                    1, 0.0, 0.0, 0.0, 0.0);
                // Multi-item silver refractive filament toward geometric centroid
                if (participants.size() > 1) {
                    double t = ((now / 4L) % 4L + 1.0) / 5.0;
                    double fx = ix + (centroid.x - ix) * t;
                    double fy = iy + (centroid.y - iy) * t;
                    double fz = iz + (centroid.z - iz) * t;
                    level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                        fx, fy, fz, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
        if (now % 16L == 0L) {
            level.playSound(null, centroid.x, centroid.y, centroid.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                0.45F, 0.85F + progress * 0.65F);
        }
    }

    private static void notifyNearbyPlayers(ServerLevel level, Vec3 centroid, Component msg) {
        double r = StasisTransmutationPolicy.ACTIONBAR_NOTIFY_RADIUS;
        AABB box = new AABB(centroid.x - r, centroid.y - r, centroid.z - r,
            centroid.x + r, centroid.y + r, centroid.z + r);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            player.sendOverlayMessage(msg);
        }
    }
}
