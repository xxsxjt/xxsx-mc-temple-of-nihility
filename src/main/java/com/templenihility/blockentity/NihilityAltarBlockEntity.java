package com.templenihility.blockentity;

import com.templenihility.init.ModBlockEntities;
import com.templenihility.init.ModBlocks;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.energy.VoidPower;
import com.templenihility.ritual.NihilityRitualRecipe;
import com.templenihility.ritual.NihilityRitualService;
import com.templenihility.init.ModItems;
import com.templenihility.ritual.AltarStrippingRitualPolicy;
import com.templenihility.ritual.AltarStrippingRitualPolicy.StrippingStage;
import com.templenihility.ritual.AltarStrippingRitualPolicy.StrippingTarget;
import com.templenihility.ritual.RitualExecutionPolicy.Status;
import com.templenihility.stasis.VoidStasisManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class NihilityAltarBlockEntity extends BlockEntity implements Container {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final int[] structureData = new int[5];
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private StrippingStage strippingStage = StrippingStage.IDLE;
    private StrippingTarget strippingTarget = StrippingTarget.ZERO_PENDULUM;
    private int strippingTicks = 0;

    public NihilityAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NIHILITY_ALTAR.get(), pos, state);
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    public int[] getStructureData() {
        refreshStructure();
        return structureData;
    }

    public StructureInfo refreshStructure() {
        StructureInfo info = scanStructure();
        structureData[0] = info.tier();
        structureData[1] = info.runes();
        structureData[2] = info.crystals();
        structureData[3] = info.pillars();
        structureData[4] = info.chiseled();
        return info;
    }

    public boolean performRitual(Player player) {
        StructureInfo info = refreshStructure();
        ItemStack input = items.get(INPUT_SLOT);
        ItemStack output = items.get(OUTPUT_SLOT);
        if (level == null) {
            return false;
        }
        NihilityRitualService.RitualPlan plan = NihilityRitualService.inspect(
            level, input, output, info.tier(), VoidPower.get(player));
        if (plan.status() != Status.READY) {
            sendBlockedReason(player, plan);
            playFailureEffects(info);
            return false;
        }

        NihilityRitualRecipe recipe = plan.requiredRecipe();
        ItemStack result = recipe.result().copy();
        if (!VoidPower.tryConsume(player, recipe.energyCost())) {
            player.sendOverlayMessage(Component.translatable("message.templenihility.not_enough_void_power",
                recipe.energyCost(), VoidPower.get(player), VoidPower.getMax(player)));
            playFailureEffects(info);
            return false;
        }

        if (!output.isEmpty()) {
            output.grow(result.getCount());
        } else {
            items.set(OUTPUT_SLOT, result);
        }

        input.shrink(recipe.inputCount());
        if (input.isEmpty()) {
            items.set(INPUT_SLOT, ItemStack.EMPTY);
        }
        syncToClient();
        playSuccessEffects(info);
        player.sendOverlayMessage(Component.translatable("message.templenihility.altar_success",
            result.getCount(), result.getHoverName(), Component.translatable(tierNameKey(info.tier()))));
        if (recipe.energyCost() > 0) {
            player.sendOverlayMessage(Component.translatable(
                "message.templenihility.altar_energy_spent", recipe.energyCost(), VoidPower.get(player), VoidPower.getMax(player)));
        }
        return true;
    }

    private void sendBlockedReason(Player player, NihilityRitualService.RitualPlan plan) {
        NihilityRitualRecipe recipe = plan.recipe().map(holder -> holder.value()).orElse(null);
        switch (plan.status()) {
            case NO_INPUT -> player.sendOverlayMessage(Component.translatable("message.templenihility.altar_no_input"));
            case NO_RECIPE -> player.sendOverlayMessage(Component.translatable("message.templenihility.altar_no_recipe"));
            case NOT_ENOUGH_INPUT -> player.sendOverlayMessage(Component.translatable(
                "message.templenihility.altar_not_enough", recipe.inputCount(), items.get(INPUT_SLOT).getHoverName()));
            case TIER_TOO_LOW -> player.sendOverlayMessage(Component.translatable(
                "message.templenihility.altar_structure_too_weak",
                Component.translatable(tierNameKey(recipe.minTier()))));
            case OUTPUT_BLOCKED -> player.sendOverlayMessage(Component.translatable(
                "message.templenihility.altar_output_blocked"));
            case NOT_ENOUGH_ENERGY -> player.sendOverlayMessage(Component.translatable(
                "message.templenihility.not_enough_void_power",
                recipe.energyCost(), VoidPower.get(player), VoidPower.getMax(player)));
            case READY -> {
            }
        }
    }

    public static String tierNameKey(int tier) {
        return switch (tier) {
            case 1 -> "screen.templenihility.altar_tier_1";
            case 2 -> "screen.templenihility.altar_tier_2";
            case 3 -> "screen.templenihility.altar_tier_3";
            default -> "screen.templenihility.altar_tier_0";
        };
    }

    private StructureInfo scanStructure() {
        if (level == null) {
            return new StructureInfo(0, 0, 0, 0, 0);
        }

        int runes = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(worldPosition.relative(direction)).is(ModBlocks.NIHILITY_RUNE_BRICKS.get())) {
                runes++;
            }
        }

        int crystals = 0;
        for (int dx : new int[] {-1, 1}) {
            for (int dz : new int[] {-1, 1}) {
                if (level.getBlockState(worldPosition.offset(dx, 0, dz)).is(ModBlocks.NIHILITY_CRYSTAL_BLOCK.get())) {
                    crystals++;
                }
            }
        }

        int pillars = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(worldPosition.relative(direction, 2)).is(ModBlocks.NIHILITY_PILLAR.get())) {
                pillars++;
            }
        }

        int chiseled = 0;
        for (int dx : new int[] {-2, 2}) {
            for (int dz : new int[] {-2, 2}) {
                if (level.getBlockState(worldPosition.offset(dx, 0, dz)).is(ModBlocks.CHISELED_NIHILITY_STONE.get())) {
                    chiseled++;
                }
            }
        }

        int tier = 0;
        if (runes >= 4) {
            tier = 1;
        }
        if (tier >= 1 && crystals >= 4) {
            tier = 2;
        }
        if (tier >= 2 && pillars >= 4 && chiseled >= 4) {
            tier = 3;
        }
        return new StructureInfo(tier, runes, crystals, pillars, chiseled);
    }

    public void playStructurePreviewEffects() {
        StructureInfo info = refreshStructure();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.05;
        double cz = worldPosition.getZ() + 0.5;
        if (info.tier() <= 0) {
            serverLevel.sendParticles(ModParticles.NIHILITY_SHARD.get(), cx, cy, cz, 8, 0.25, 0.12, 0.25, 0.01);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.35F, 0.65F);
            return;
        }

        serverLevel.sendParticles(ModParticles.NIHILITY_MOTE.get(), cx, cy, cz, 12 + info.tier() * 4, 0.35, 0.18, 0.35, 0.015);
        spawnComponentPulses(serverLevel, info, false);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.45F, 0.85F + info.tier() * 0.12F);
    }

    private void playFailureEffects(StructureInfo info) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.05;
        double cz = worldPosition.getZ() + 0.5;
        serverLevel.sendParticles(ModParticles.NIHILITY_SHARD.get(), cx, cy, cz, 16, 0.35, 0.18, 0.35, 0.015);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(), cx, cy + 0.1, cz, 8, 0.22, 0.10, 0.22, 0.012);
        if (info.tier() > 0) {
            spawnRing(serverLevel, 1.15 + info.tier() * 0.45, ModParticles.NIHILITY_RIPPLE.get(), 18, 0.0);
        }
        level.playSound(null, worldPosition, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 0.65F, 0.78F);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.55F, 0.55F);
    }

    private void playSuccessEffects(StructureInfo info) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.0;
        double cz = worldPosition.getZ() + 0.5;
        int tier = Math.max(0, info.tier());
        serverLevel.sendParticles(ModParticles.NIHILITY_MOTE.get(), cx, cy + 0.45, cz, 18 + tier * 8, 0.22, 0.35, 0.22, 0.04);
        serverLevel.sendParticles(ModParticles.NIHILITY_SHARD.get(), cx, cy + 0.25, cz, 24 + tier * 12, 0.55 + tier * 0.15, 0.28, 0.55 + tier * 0.15, 0.018);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(), cx, cy + 0.65, cz, 18 + tier * 8, 0.65, 0.35, 0.65, 0.018);
        spawnVerticalSpiral(serverLevel, tier);
        spawnRing(serverLevel, 1.15, ModParticles.NIHILITY_MOTE.get(), 24, 0.022);
        if (tier >= 2) {
            spawnRing(serverLevel, 1.75, ModParticles.NIHILITY_RIPPLE.get(), 32, 0.018);
        }
        if (tier >= 3) {
            spawnRing(serverLevel, 2.55, ModParticles.NIHILITY_SHARD.get(), 56, 0.035);
        }
        spawnComponentPulses(serverLevel, info, true);

        level.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.85F, 0.85F + tier * 0.08F);
        level.playSound(null, worldPosition, ModSounds.ALTAR_RITUAL_CHIME.get(), SoundSource.BLOCKS, 0.92F, 0.92F + tier * 0.08F);
        if (tier >= 2) {
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.55F, 1.05F);
        }
        if (tier >= 3) {
            level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.55F, 1.15F);
        }
    }

    private void spawnVerticalSpiral(ServerLevel serverLevel, int tier) {
        double cx = worldPosition.getX() + 0.5;
        double cz = worldPosition.getZ() + 0.5;
        int steps = 28 + Math.max(0, tier) * 10;
        for (int i = 0; i < steps; i++) {
            double angle = i * 0.45;
            double radius = 0.22 + i * 0.018;
            double x = cx + Math.cos(angle) * radius;
            double y = worldPosition.getY() + 0.35 + i * 0.045;
            double z = cz + Math.sin(angle) * radius;
            serverLevel.sendParticles(i % 3 == 0 ? ModParticles.NIHILITY_MOTE.get() : ModParticles.NIHILITY_SHARD.get(),
                x, y, z, 1, 0.015, 0.015, 0.015, 0.01);
        }
    }

    private void spawnRing(ServerLevel serverLevel, double radius, ParticleOptions particle, int points, double speed) {
        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.02;
        double cz = worldPosition.getZ() + 0.5;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            double x = cx + Math.cos(angle) * radius;
            double z = cz + Math.sin(angle) * radius;
            double vx = Math.cos(angle) * 0.035;
            double vz = Math.sin(angle) * 0.035;
            serverLevel.sendParticles(particle, x, cy, z, 1, vx, 0.015, vz, speed);
        }
    }

    private void spawnComponentPulses(ServerLevel serverLevel, StructureInfo info, boolean strong) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos rune = worldPosition.relative(direction);
            if (level.getBlockState(rune).is(ModBlocks.NIHILITY_RUNE_BRICKS.get())) {
                pulseBlock(serverLevel, rune, strong ? ModParticles.NIHILITY_MOTE.get() : ModParticles.NIHILITY_SHARD.get(), strong ? 8 : 3);
            }

            BlockPos pillar = worldPosition.relative(direction, 2);
            if (info.tier() >= 3 && level.getBlockState(pillar).is(ModBlocks.NIHILITY_PILLAR.get())) {
                pulseBlock(serverLevel, pillar, ModParticles.NIHILITY_RIPPLE.get(), strong ? 10 : 4);
                if (strong) {
                    drawParticleLine(serverLevel, pillar, ModParticles.NIHILITY_RIPPLE.get());
                }
            }
        }

        for (int dx : new int[] {-1, 1}) {
            for (int dz : new int[] {-1, 1}) {
                BlockPos crystal = worldPosition.offset(dx, 0, dz);
                if (info.tier() >= 2 && level.getBlockState(crystal).is(ModBlocks.NIHILITY_CRYSTAL_BLOCK.get())) {
                    pulseBlock(serverLevel, crystal, ModParticles.NIHILITY_RIPPLE.get(), strong ? 10 : 4);
                    if (strong) {
                        drawParticleLine(serverLevel, crystal, ModParticles.NIHILITY_MOTE.get());
                    }
                }
            }
        }

        for (int dx : new int[] {-2, 2}) {
            for (int dz : new int[] {-2, 2}) {
                BlockPos chiseled = worldPosition.offset(dx, 0, dz);
                if (info.tier() >= 3 && level.getBlockState(chiseled).is(ModBlocks.CHISELED_NIHILITY_STONE.get())) {
                    pulseBlock(serverLevel, chiseled, ModParticles.NIHILITY_SHARD.get(), strong ? 12 : 5);
                }
            }
        }
    }

    private void pulseBlock(ServerLevel serverLevel, BlockPos pos, ParticleOptions particle, int count) {
        serverLevel.sendParticles(particle,
            pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
            count, 0.22, 0.18, 0.22, 0.025);
    }

    private void drawParticleLine(ServerLevel serverLevel, BlockPos from, ParticleOptions particle) {
        double ax = from.getX() + 0.5;
        double ay = from.getY() + 1.08;
        double az = from.getZ() + 0.5;
        double bx = worldPosition.getX() + 0.5;
        double by = worldPosition.getY() + 1.08;
        double bz = worldPosition.getZ() + 0.5;
        for (int i = 1; i <= 8; i++) {
            double t = i / 9.0;
            double x = ax + (bx - ax) * t;
            double y = ay + (by - ay) * t + Math.sin(t * Math.PI) * 0.25;
            double z = az + (bz - az) * t;
            serverLevel.sendParticles(particle, x, y, z, 1, 0.01, 0.01, 0.01, 0.01);
        }
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            syncToClient();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        syncToClient();
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        items.clear();
        syncToClient();
    }

    public boolean isStrippingRitualActive() {
        return strippingStage != StrippingStage.IDLE;
    }

    public StrippingStage getStrippingStage() {
        return strippingStage;
    }

    public boolean startStrippingRitual(ServerLevel serverLevel, Player player, ItemStack catalyst) {
        if (strippingStage != StrippingStage.IDLE) {
            return false;
        }
        StrippingTarget target = (catalyst != null && catalyst.is(ModItems.COMPRESSED_MATTER_MATRIX.get()))
            ? StrippingTarget.ZERO_STATE_IMPRINT
            : StrippingTarget.ZERO_PENDULUM;
        if (target == StrippingTarget.ZERO_STATE_IMPRINT) {
            StructureInfo info = refreshStructure();
            boolean instabuild = player != null && player.getAbilities().instabuild;
            int currentPower = player != null ? VoidPower.get(player) : 0;
            if (info.tier() < target.requiredAltarTier()) {
                if (player != null) {
                    player.sendOverlayMessage(Component.translatable(
                        "message.templenihility.stripping_need_tier", target.requiredAltarTier()));
                }
                return false;
            }
            if (!AltarStrippingRitualPolicy.canStartStripping(true, info.tier(), currentPower, instabuild, target)) {
                if (player != null) {
                    player.sendOverlayMessage(Component.translatable(
                        "message.templenihility.stripping_need_energy", target.energyCost()));
                }
                return false;
            }
            if (!instabuild && player != null && !VoidPower.tryConsume(player, target.energyCost())) {
                return false;
            }
        }
        if (catalyst != null && !catalyst.isEmpty() && (player == null || !player.getAbilities().instabuild)) {
            catalyst.shrink(1);
        }
        strippingTarget = target;
        strippingStage = StrippingStage.DISORDER;
        strippingTicks = 0;
        syncToClient();
        announceStage(serverLevel, strippingStage);
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NihilityAltarBlockEntity altar) {
        if (!(level instanceof ServerLevel serverLevel) || altar.strippingStage == StrippingStage.IDLE) {
            return;
        }
        altar.strippingTicks++;
        Vec3 center = Vec3.atCenterOf(pos).add(0.0, 0.85, 0.0);
        // Project escalating 3D spatial refraction dome on tick 1 & refresh of every stripping stage
        double stageRadius = AltarStrippingRitualPolicy.domeRadiusForStage(altar.strippingStage);
        byte stageKind = AltarStrippingRitualPolicy.domeKindForStage(altar.strippingStage);
        if (stageRadius > 0.0 && stageKind >= 0 && (altar.strippingTicks == 1 || altar.strippingTicks % 18 == 0)) {
            int remaining = Math.max(12, altar.strippingStage.durationTicks() - altar.strippingTicks + 2);
            VoidStasisManager.addTimedZone(serverLevel, center, stageRadius, Math.min(24, remaining), stageKind);
        }
        switch (altar.strippingStage) {
            case DISORDER -> {
                if (altar.strippingTicks % 4 == 0) {
                    double angle = altar.strippingTicks * 0.45;
                    serverLevel.sendParticles(ModParticles.VOID_SLASH.get(),
                        center.x + Math.cos(angle) * 1.4, center.y + 0.3, center.z + Math.sin(angle) * 1.4,
                        1, 0.0, 0.0, 0.0, 0.0);
                    serverLevel.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                        center.x, center.y + 0.4, center.z, 3, 0.8, 0.4, 0.8, 0.0);
                }
            }
            case QUIESCENCE -> {
                if (altar.strippingTicks == 1) {
                    serverLevel.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.9F, 0.55F);
                    int r = 4;
                    for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -1, -r), pos.offset(r, 3, r))) {
                        if (serverLevel.getBlockState(p).is(Blocks.FIRE)) {
                            serverLevel.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                if (altar.strippingTicks % 8 == 0) {
                    serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                        center.x, center.y + 0.1, center.z, 2, 0.6, 0.2, 0.6, 0.01);
                }
            }
            case VOID_STASIS -> {
                if (altar.strippingTicks % 6 == 0) {
                    double angle = altar.strippingTicks * 0.22;
                    serverLevel.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                        center.x + Math.cos(angle) * 2.2, center.y + 0.7, center.z + Math.sin(angle) * 2.2,
                        1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            case NIHILITY -> {
                if (altar.strippingTicks % 5 == 0) {
                    serverLevel.sendParticles(ModParticles.ZERO_SIGIL.get(),
                        center.x, center.y + 0.8, center.z, 2, 0.35, 0.35, 0.35, 0.0);
                    serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                        center.x, center.y + 0.6, center.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            case IDLE -> {}
        }
        if (AltarStrippingRitualPolicy.isCompleteTransition(altar.strippingStage, altar.strippingTicks)) {
            altar.completeStrippingRitual(serverLevel, pos);
        } else if (AltarStrippingRitualPolicy.shouldAdvanceStage(altar.strippingStage, altar.strippingTicks)) {
            altar.strippingStage = AltarStrippingRitualPolicy.nextStage(altar.strippingStage);
            altar.strippingTicks = 0;
            altar.syncToClient();
            altar.announceStage(serverLevel, altar.strippingStage);
        }
    }

    private void announceStage(ServerLevel serverLevel, StrippingStage stage) {
        AABB area = new AABB(worldPosition).inflate(18.0);
        Component msg = Component.translatable(stage.messageKey());
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, area)) {
            player.sendOverlayMessage(msg);
        }
        serverLevel.playSound(null, worldPosition, ModSounds.ALTAR_RITUAL_CHIME.get(),
            SoundSource.BLOCKS, 0.90F, 0.72F + stage.index() * 0.10F);
    }

    private void completeStrippingRitual(ServerLevel serverLevel, BlockPos pos) {
        StrippingTarget completedTarget = strippingTarget;
        strippingStage = StrippingStage.IDLE;
        strippingTarget = StrippingTarget.ZERO_PENDULUM;
        strippingTicks = 0;
        syncToClient();
        Vec3 spawn = Vec3.atCenterOf(pos).add(0.0, 1.15, 0.0);
        ItemStack forgedStack = completedTarget == StrippingTarget.ZERO_STATE_IMPRINT
            ? new ItemStack(ModItems.NIHILITY_SINGULARITY.get())
            : new ItemStack(ModItems.ZERO_PENDULUM.get());
        ItemEntity forged = new ItemEntity(serverLevel, spawn.x, spawn.y, spawn.z, forgedStack);
        forged.setDeltaMovement(0.0, 0.0, 0.0);
        forged.setNoGravity(true);
        serverLevel.addFreshEntity(forged);
        serverLevel.playSound(null, pos, ModSounds.ALTAR_STRIPPING_COMPLETE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        serverLevel.sendParticles(ModParticles.ZERO_SIGIL.get(), spawn.x, spawn.y, spawn.z, 8, 0.5, 0.4, 0.5, 0.0);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(), spawn.x, spawn.y, spawn.z, 4, 0.4, 0.3, 0.4, 0.01);
        Component doneMsg = Component.translatable(completedTarget == StrippingTarget.ZERO_STATE_IMPRINT ? "message.templenihility.stripping_imprint_complete" : "message.templenihility.stripping_complete");
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(18.0))) {
            player.sendOverlayMessage(doneMsg);
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.STRIPPING_COMPLETE, 0, "");
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        strippingStage = StrippingStage.byIndex(input.getIntOr("StrippingStage", 0));
        strippingTicks = Math.max(0, input.getIntOr("StrippingTicks", 0));
        strippingTarget = StrippingTarget.byIndex(input.getIntOr("StrippingTarget", 0));
    }

    public ItemStack getDisplayStack() {
        if (strippingStage == StrippingStage.NIHILITY) {
            return strippingTarget == StrippingTarget.ZERO_STATE_IMPRINT
                ? new ItemStack(ModItems.NIHILITY_SINGULARITY.get())
                : new ItemStack(ModItems.ZERO_PENDULUM.get());
        }
        if (strippingStage != StrippingStage.IDLE) {
            return strippingTarget == StrippingTarget.ZERO_STATE_IMPRINT
                ? new ItemStack(ModItems.COMPRESSED_MATTER_MATRIX.get())
                : new ItemStack(ModItems.NIHILITY_CORE.get());
        }
        ItemStack out = items.get(OUTPUT_SLOT);
        if (!out.isEmpty()) {
            return out;
        }
        return items.get(INPUT_SLOT);
    }

    private void syncToClient() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("StrippingStage", strippingStage.index());
        output.putInt("StrippingTicks", strippingTicks);
        output.putInt("StrippingTarget", strippingTarget.index());
    }

    public record StructureInfo(int tier, int runes, int crystals, int pillars, int chiseled) {
    }

}
