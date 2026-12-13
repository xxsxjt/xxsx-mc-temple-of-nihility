package com.templenihility.world;

import com.templenihility.energy.VoidPower;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModSounds;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.network.NihilityNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Interactive Nihility Temple architecture & Boss Arena environmental mechanics:
 * 1. Tapping Chiseled Nihility Stone or Nihility Pillars links temple nodes, projects
 *    an architectural guide ray toward nearby Altars / Anchors / Vaults / Chests, and
 *    awakens a 2-minute Sanctuary Resonance Surge (+1 Authority Tier & passive Void Power).
 * 2. During T4 Grand Envoy and T5 Saint encounters, Spatial Resonance Nodes periodically
 *    crystallize along the arena perimeter; shattering a node triggers a high-impact
 *    Spatial Feedback Beam that strips Grand Envoy shield charges, deals conceptual feedback
 *    damage, briefly staggers the boss, and restores +25 Void Power.
 */
public final class TempleSanctuaryEvents {
    private static final Map<UUID, ResonanceChain> PLAYER_CHAINS = new HashMap<>();
    private static final Map<UUID, SanctuarySurge> PLAYER_SURGES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<UUID, ArenaNode>> ARENA_NODES = new HashMap<>();
    private static final Map<UUID, Long> LAST_ARENA_NODE_TICK = new HashMap<>();
    private static final Map<UUID, Integer> ARENA_NODE_SEQ = new HashMap<>();

    private TempleSanctuaryEvents() {
    }

    public static boolean hasSanctuarySurge(Player player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        SanctuarySurge surge = PLAYER_SURGES.get(player.getUUID());
        if (surge == null) {
            return false;
        }
        if (!player.level().dimension().equals(surge.dimension)) {
            return false;
        }
        double distSq = player.position().distanceToSqr(surge.center);
        return TempleSanctuaryPolicy.isSanctuarySurgeActive(player.level().getGameTime(), surge.expiresAtTick, distSq);
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()
            || event.getHand() != InteractionHand.MAIN_HAND
            || !(event.getEntity() instanceof ServerPlayer player)
            || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!isResonanceStone(state)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        // Allow builders to place blocks normally when holding a BlockItem or sneaking.
        if (player.isShiftKeyDown() || (!held.isEmpty() && held.getItem() instanceof BlockItem)) {
            return;
        }

        long now = level.getGameTime();
        Vec3 blockCenter = Vec3.atCenterOf(pos);
        ResonanceChain chain = PLAYER_CHAINS.get(player.getUUID());
        if (chain == null
            || !chain.dimension.equals(level.dimension())
            || now - chain.firstTick > TempleSanctuaryPolicy.RESONANCE_WINDOW_TICKS) {
            chain = new ResonanceChain(level.dimension(), now);
            PLAYER_CHAINS.put(player.getUUID(), chain);
        }

        boolean newlyAdded = chain.nodes.add(pos.immutable());
        int count = chain.nodes.size();

        // Crisp 3D geometric seal + acoustic resonance chime
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
            blockCenter.x, blockCenter.y + 0.52, blockCenter.z,
            blockCenter.x, blockCenter.y + 0.52, blockCenter.z,
            1.15F, 20, (byte) 0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_LOCK_BOX,
            blockCenter.x, blockCenter.y + 0.85, blockCenter.z,
            blockCenter.x, blockCenter.y + 0.85, blockCenter.z,
            0.72F, 26, (byte) 1);
        level.playSound(null, pos, ModSounds.RITUAL_RESONANCE.get(), SoundSource.BLOCKS,
            0.78F, 0.92F + Math.min(3, count) * 0.14F);

        // Emit architectural guide ray toward nearest temple focal block (Altar, Anchor, Vault, Trophy, Chest)
        BlockPos focal = findNearestTempleFocal(level, pos);
        if (focal != null) {
            Vec3 targetVec = Vec3.atCenterOf(focal);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL,
                blockCenter.x, blockCenter.y + 0.35, blockCenter.z,
                targetVec.x, targetVec.y + 0.45, targetVec.z,
                0.35F, 28, (byte) 0);
        }

        if (TempleSanctuaryPolicy.shouldActivateSanctuarySurge(count, now - chain.firstTick)) {
            Vec3 centroid = computeCentroid(chain.nodes);
            PLAYER_SURGES.put(player.getUUID(), new SanctuarySurge(
                level.dimension(),
                centroid,
                now + TempleSanctuaryPolicy.SANCTUARY_SURGE_DURATION_TICKS));
            PLAYER_CHAINS.remove(player.getUUID());

            // Grand Sanctuary Awakening VFX & Chime
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE,
                centroid.x, centroid.y + 0.25, centroid.z,
                centroid.x, centroid.y + 4.5, centroid.z,
                3.4F, 34, (byte) 0);
            NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
                centroid.x, centroid.y + 0.15, centroid.z,
                centroid.x, centroid.y + 0.15, centroid.z,
                4.2F, 40, (byte) 1);
            level.playSound(null, centroid.x, centroid.y, centroid.z,
                ModSounds.SANCTUARY_CHIME.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            VoidPower.add(player, 15);
            player.sendOverlayMessage(Component.translatable("message.templenihility.sanctuary_surge_awakened"));
        } else if (newlyAdded) {
            player.sendOverlayMessage(Component.translatable(
                "message.templenihility.sanctuary_node_linked",
                count,
                TempleSanctuaryPolicy.RESONANCE_REQUIRED_NODES));
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();

        // 1. Sanctuary Surge passive Void Power & architectural pulse
        SanctuarySurge surge = PLAYER_SURGES.get(player.getUUID());
        if (surge != null) {
            if (now >= surge.expiresAtTick) {
                PLAYER_SURGES.remove(player.getUUID());
            } else if (level.dimension().equals(surge.dimension)) {
                double distSq = player.position().distanceToSqr(surge.center);
                if (TempleSanctuaryPolicy.isSanctuarySurgeActive(now, surge.expiresAtTick, distSq)) {
                    if (now % TempleSanctuaryPolicy.SANCTUARY_VP_REGEN_INTERVAL_TICKS == 0L) {
                        VoidPower.add(player, TempleSanctuaryPolicy.SANCTUARY_VP_REGEN_AMOUNT);
                    }
                    if (now % 80L == 0L) {
                        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ARTIFACT_PULSE,
                            surge.center.x, surge.center.y + 0.15, surge.center.z,
                            surge.center.x, surge.center.y + 0.15, surge.center.z,
                            2.4F, 18, (byte) 0);
                    }
                }
            }
        }

        // 1b. Keep linked Temple Resonance Pillars visibly lit with floating volumetric monoliths
        ResonanceChain activeChain = PLAYER_CHAINS.get(player.getUUID());
        if (activeChain != null && now % 20L == 0L) {
            if (!level.dimension().equals(activeChain.dimension)
                || now - activeChain.firstTick > TempleSanctuaryPolicy.RESONANCE_WINDOW_TICKS) {
                PLAYER_CHAINS.remove(player.getUUID());
            } else {
                for (BlockPos linked : activeChain.nodes) {
                    Vec3 c = Vec3.atCenterOf(linked);
                    NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_LOCK_BOX,
                        c.x, c.y + 0.85, c.z, c.x, c.y + 0.85, c.z, 0.62F, 22, (byte) 1);
                }
            }
        }

        // 2. Active weapon swing shattering of Boss Arena Resonance Nodes
        if (player.swinging && player.swingTime == 0 && !player.isSpectator()) {
            tryShatterArenaNode(level, player);
        }
    }

    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide()
            && event.getEntity() instanceof ServerPlayer player
            && event.getLevel() instanceof ServerLevel level
            && !player.isSpectator()) {
            tryShatterArenaNode(level, player);
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        ResourceKey<Level> dim = level.dimension();
        Map<UUID, ArenaNode> activeNodes = ARENA_NODES.computeIfAbsent(dim, k -> new HashMap<>());

        // Maintain / expire active arena nodes
        Iterator<Map.Entry<UUID, ArenaNode>> it = activeNodes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ArenaNode> entry = it.next();
            ArenaNode node = entry.getValue();
            Entity bossEntity = level.getEntity(entry.getKey());
            if (now >= node.expiresAtTick
                || !(bossEntity instanceof NihilityCreature boss)
                || !boss.isAlive()) {
                it.remove();
                continue;
            }
            if ((now - node.createdAtTick) % 10L == 0L) {
                broadcastArenaNodeVisual(level, node, boss);
            }
        }

        // Scan around online players every 10 ticks for active Grand Envoy / Saint encounters
        if (now % 10L != 0L) {
            return;
        }
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        Set<UUID> scannedBosses = new java.util.HashSet<>();
        for (ServerPlayer player : players) {
            if (player.isSpectator()) {
                continue;
            }
            AABB box = player.getBoundingBox().inflate(36.0);
            List<NihilityCreature> bosses = level.getEntitiesOfClass(
                NihilityCreature.class,
                box,
                c -> c.isAlive() && (c instanceof NihilityGrandEnvoy || c instanceof NihilitySaint));
            for (NihilityCreature boss : bosses) {
                if (!scannedBosses.add(boss.getUUID())) {
                    continue;
                }
                long lastSpawn = LAST_ARENA_NODE_TICK.getOrDefault(boss.getUUID(), now - TempleSanctuaryPolicy.ARENA_NODE_INTERVAL_TICKS + 40L);
                boolean inCombat = boss.getTarget() != null && boss.getTarget().isAlive();
                if (!TempleSanctuaryPolicy.shouldSpawnArenaNode(inCombat, activeNodes.containsKey(boss.getUUID()), now - lastSpawn)) {
                    continue;
                }
                int seq = ARENA_NODE_SEQ.getOrDefault(boss.getUUID(), 0) + 1;
                ARENA_NODE_SEQ.put(boss.getUUID(), seq);
                LAST_ARENA_NODE_TICK.put(boss.getUUID(), now);

                Vec3 nodePos = pickArenaNodePosition(level, boss, seq);
                ArenaNode node = new ArenaNode(boss.getUUID(), nodePos, now, now + TempleSanctuaryPolicy.ARENA_NODE_LIFETIME_TICKS);
                activeNodes.put(boss.getUUID(), node);
                broadcastArenaNodeVisual(level, node, boss);
                level.playSound(null, nodePos.x, nodePos.y, nodePos.z,
                    ModSounds.STASIS_LOCK_ON.get(), SoundSource.HOSTILE, 0.85F, 1.15F);

                for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(28.0))) {
                    nearby.sendOverlayMessage(Component.translatable("message.templenihility.arena_node_spawned"));
                }
            }
        }
    }

    /** Forces an immediate Arena Resonance Node spawn for dramatic boss setpieces (e.g. Saint Final Convergence). */
    public static void forceSpawnArenaNodeForBoss(ServerLevel level, NihilityCreature boss) {
        if (boss == null || !boss.isAlive()) {
            return;
        }
        long now = level.getGameTime();
        Map<UUID, ArenaNode> activeNodes = ARENA_NODES.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        int seq = ARENA_NODE_SEQ.getOrDefault(boss.getUUID(), 0) + 1;
        ARENA_NODE_SEQ.put(boss.getUUID(), seq);
        LAST_ARENA_NODE_TICK.put(boss.getUUID(), now);
        Vec3 nodePos = pickArenaNodePosition(level, boss, seq);
        ArenaNode node = new ArenaNode(boss.getUUID(), nodePos, now, now + TempleSanctuaryPolicy.ARENA_NODE_LIFETIME_TICKS);
        activeNodes.put(boss.getUUID(), node);
        broadcastArenaNodeVisual(level, node, boss);
        level.playSound(null, nodePos.x, nodePos.y, nodePos.z,
            ModSounds.STASIS_LOCK_ON.get(), SoundSource.HOSTILE, 0.95F, 1.18F);
    }

    public static boolean tryShatterArenaNode(ServerLevel level, ServerPlayer player) {
        Map<UUID, ArenaNode> activeNodes = ARENA_NODES.get(level.dimension());
        if (activeNodes == null || activeNodes.isEmpty()) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        UUID matchedBossId = null;
        ArenaNode matchedNode = null;
        for (Map.Entry<UUID, ArenaNode> entry : activeNodes.entrySet()) {
            ArenaNode node = entry.getValue();
            Vec3 toNode = node.position.subtract(eye);
            double distSq = toNode.lengthSqr();
            double lookDot = distSq > 1.0E-5 ? toNode.normalize().dot(look) : 1.0;
            if (TempleSanctuaryPolicy.canShatterArenaNode(distSq, lookDot)) {
                matchedBossId = entry.getKey();
                matchedNode = node;
                break;
            }
        }
        if (matchedBossId == null || matchedNode == null) {
            return false;
        }
        activeNodes.remove(matchedBossId);

        Entity bossEntity = level.getEntity(matchedBossId);
        if (!(bossEntity instanceof NihilityCreature boss) || !boss.isAlive()) {
            return false;
        }

        Vec3 nodePos = matchedNode.position;
        Vec3 bossCore = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);

        // Blazing Spatial Feedback Beam from shattered node straight into Boss!
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
            nodePos.x, nodePos.y, nodePos.z,
            nodePos.x, nodePos.y, nodePos.z,
            1.6F, 16, (byte) 0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_RESOLVE,
            nodePos.x, nodePos.y, nodePos.z,
            bossCore.x, bossCore.y, bossCore.z,
            0.55F, 18, (byte) 1);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE,
            bossCore.x, bossCore.y, bossCore.z,
            bossCore.x, bossCore.y + 2.2, bossCore.z,
            1.9F, 22, (byte) 0);

        level.playSound(null, nodePos.x, nodePos.y, nodePos.z,
            ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.95F, 1.18F);
        level.playSound(null, bossCore.x, bossCore.y, bossCore.z,
            ModSounds.EXISTENCE_ERASURE_PULSE.get(), SoundSource.HOSTILE, 0.90F, 0.92F);

        if (boss instanceof NihilityGrandEnvoy grandEnvoy) {
            grandEnvoy.shatterOneRitualShield();
        } else if (boss instanceof NihilitySaint saint) {
            saint.onArenaNodeShattered(level);
        }
        float damage = TempleSanctuaryPolicy.feedbackDamageForBossTier(boss.getTier());
        boss.hurtServer(level, player.damageSources().magic(), damage);
        boss.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TempleSanctuaryPolicy.ARENA_NODE_STAGGER_TICKS, 1, false, true));
        boss.setDeltaMovement(boss.getDeltaMovement().scale(0.15));
        boss.hurtMarked = true;

        VoidPower.add(player, TempleSanctuaryPolicy.ARENA_NODE_VP_REWARD);
        player.sendOverlayMessage(Component.translatable("message.templenihility.arena_node_shattered",
            TempleSanctuaryPolicy.ARENA_NODE_VP_REWARD));
        return true;
    }

    /** Allows 3D Spatial Cuts carved through a Boss Arena Resonance Node to shatter it directly! */
    public static boolean tryShatterArenaNodeNear(ServerLevel level, ServerPlayer player, Vec3 pos, double radius) {
        Map<UUID, ArenaNode> activeNodes = ARENA_NODES.get(level.dimension());
        if (activeNodes == null || activeNodes.isEmpty() || pos == null) {
            return false;
        }
        double rSq = radius * radius;
        UUID matchedBossId = null;
        ArenaNode matchedNode = null;
        for (Map.Entry<UUID, ArenaNode> entry : activeNodes.entrySet()) {
            if (entry.getValue().position.distanceToSqr(pos) <= rSq) {
                matchedBossId = entry.getKey();
                matchedNode = entry.getValue();
                break;
            }
        }
        if (matchedBossId == null || matchedNode == null) {
            return false;
        }
        activeNodes.remove(matchedBossId);
        Entity bossEntity = level.getEntity(matchedBossId);
        if (!(bossEntity instanceof NihilityCreature boss) || !boss.isAlive()) {
            return false;
        }
        Vec3 nodePos = matchedNode.position;
        Vec3 bossCore = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_RELEASE,
            nodePos.x, nodePos.y, nodePos.z, nodePos.x, nodePos.y, nodePos.z, 1.6F, 16, (byte) 0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_BOSS_BEAM_RESOLVE,
            nodePos.x, nodePos.y, nodePos.z, bossCore.x, bossCore.y, bossCore.z, 0.55F, 18, (byte) 1);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_ZERO_EXECUTE,
            bossCore.x, bossCore.y, bossCore.z, bossCore.x, bossCore.y + 2.2, bossCore.z, 1.9F, 22, (byte) 0);
        level.playSound(null, nodePos.x, nodePos.y, nodePos.z,
            ModSounds.STASIS_THAW_BURST.get(), SoundSource.PLAYERS, 0.95F, 1.18F);
        level.playSound(null, bossCore.x, bossCore.y, bossCore.z,
            ModSounds.EXISTENCE_ERASURE_PULSE.get(), SoundSource.HOSTILE, 0.90F, 0.92F);
        if (boss instanceof NihilityGrandEnvoy grandEnvoy) {
            grandEnvoy.shatterOneRitualShield();
        } else if (boss instanceof NihilitySaint saint) {
            saint.onArenaNodeShattered(level);
        }
        float damage = TempleSanctuaryPolicy.feedbackDamageForBossTier(boss.getTier());
        boss.hurtServer(level, player.damageSources().magic(), damage);
        boss.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TempleSanctuaryPolicy.ARENA_NODE_STAGGER_TICKS, 1, false, true));
        VoidPower.add(player, TempleSanctuaryPolicy.ARENA_NODE_VP_REWARD);
        player.sendOverlayMessage(Component.translatable("message.templenihility.arena_node_shattered",
            TempleSanctuaryPolicy.ARENA_NODE_VP_REWARD));
        return true;
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        PLAYER_CHAINS.remove(id);
        PLAYER_SURGES.remove(id);
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        PLAYER_CHAINS.clear();
        PLAYER_SURGES.clear();
        ARENA_NODES.clear();
        LAST_ARENA_NODE_TICK.clear();
        ARENA_NODE_SEQ.clear();
    }

    private static boolean isResonanceStone(BlockState state) {
        return state.is(ModBlocks.CHISELED_NIHILITY_STONE.get())
            || state.is(ModBlocks.NIHILITY_PILLAR.get());
    }

    private static BlockPos findNearestTempleFocal(ServerLevel level, BlockPos origin) {
        int r = TempleSanctuaryPolicy.GUIDE_RAY_SEARCH_RADIUS;
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int dy = -8; dy <= 8; dy++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState st = level.getBlockState(cursor);
                    boolean focal = st.is(ModBlocks.NIHILITY_ALTAR.get())
                        || st.is(ModBlocks.STASIS_ANCHOR.get())
                        || st.is(ModBlocks.NIHILITY_VAULT.get())
                        || st.is(ModBlocks.SAINT_HALO_TROPHY.get());
                    if (!focal && st.hasBlockEntity()) {
                        BlockEntity be = level.getBlockEntity(cursor);
                        focal = be instanceof ChestBlockEntity;
                    }
                    if (focal) {
                        double dSq = origin.distSqr(cursor);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    private static Vec3 computeCentroid(Set<BlockPos> nodes) {
        double sx = 0.0;
        double sy = 0.0;
        double sz = 0.0;
        for (BlockPos p : nodes) {
            sx += p.getX() + 0.5;
            sy += p.getY() + 0.5;
            sz += p.getZ() + 0.5;
        }
        int n = Math.max(1, nodes.size());
        return new Vec3(sx / n, sy / n, sz / n);
    }

    private static Vec3 pickArenaNodePosition(ServerLevel level, NihilityCreature boss, int seq) {
        double[] off = TempleSanctuaryPolicy.computeArenaNodeOffset(seq, TempleSanctuaryPolicy.ARENA_NODE_ORBIT_RADIUS);
        double x = boss.getX() + off[0];
        double z = boss.getZ() + off[1];
        double baseY = boss.getY() + 1.15;
        BlockPos probe = BlockPos.containing(x, baseY, z);
        for (int dy = -2; dy <= 4; dy++) {
            BlockPos candidate = probe.offset(0, dy, 0);
            if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {
                return new Vec3(candidate.getX() + 0.5, candidate.getY() + 0.85, candidate.getZ() + 0.5);
            }
        }
        return new Vec3(x, baseY + 0.6, z);
    }

    private static void broadcastArenaNodeVisual(ServerLevel level, ArenaNode node, NihilityCreature boss) {
        Vec3 p = node.position;
        Vec3 bossCore = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_STASIS_LOCK_BOX,
            p.x, p.y, p.z, p.x, p.y, p.z, 0.92F, 12, (byte) 1);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPATIAL_SEAL_RING,
            p.x, p.y - 0.65, p.z, p.x, p.y - 0.65, p.z, 1.35F, 12, (byte) 1);
        NihilityNetwork.broadcastLineVfx(level, LineVfxPayload.KIND_SPELL_TRAIL,
            p.x, p.y, p.z, bossCore.x, bossCore.y, bossCore.z, 0.25F, 12, (byte) 0);
    }

    private static final class ResonanceChain {
        final ResourceKey<Level> dimension;
        final long firstTick;
        final Set<BlockPos> nodes = new LinkedHashSet<>();

        ResonanceChain(ResourceKey<Level> dimension, long firstTick) {
            this.dimension = dimension;
            this.firstTick = firstTick;
        }
    }

    private record SanctuarySurge(ResourceKey<Level> dimension, Vec3 center, long expiresAtTick) {
    }

    private record ArenaNode(UUID bossId, Vec3 position, long createdAtTick, long expiresAtTick) {
    }
}
