package com.templenihility.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.templenihility.TempleNihilityMod;
import com.templenihility.action.CreatureActionPolicy.ActionType;
import com.templenihility.compat.CuriosCompat;
import com.templenihility.blockentity.NihilityVaultBlockEntity;
import com.templenihility.energy.VoidPower;
import com.templenihility.entity.*;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModEntities;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModTags;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public class TempleCommand {
    private enum SceneMode {
        NONE, STRUCTURE, ARMOR, CREATURES, BOSS, WEAPONS, CURIOS
    }

    private static final Set<String> BANNED_T3_LOOT = Set.of(
        "nihility_helmet", "nihility_chestplate", "nihility_leggings", "nihility_boots",
        "nihility_sword", "nihility_greatsword", "nihility_dagger", "nihility_pickaxe",
        "nihility_axe", "nihility_shovel", "nihility_hoe", "nihility_crown",
        "nihility_abyss_mantle", "nihility_eclipse_amulet", "nihility_core",
        "nihility_resonance_core", "saint_heart", "nihility_singularity", "abyssal_catalyst",
        "nihility_soul_anchor", "nihility_hourglass", "nihility_void_beacon",
        "nihility_barrier_core", "nihility_abyssal_drum");

    private static boolean isBannedT3Loot(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return TempleNihilityMod.MOD_ID.equals(id.getNamespace()) && BANNED_T3_LOOT.contains(id.getPath());
    }

    private static SceneMode activeScene = SceneMode.NONE;
    private static long sceneStartTick = -1L;
    private static int sceneStage = 0;
    private static UUID scenePlayerId = null;
    private static BlockPos sceneOrigin = BlockPos.ZERO;
    private static UUID duelMobA = null;
    private static UUID duelMobB = null;
    private static String duelNameA = "";
    private static String duelNameB = "";
    private static long duelStartTick = -1L;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("templedebug")
            .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || src.getServer().isSingleplayer())
            .then(Commands.literal("auditstructures").executes(ctx -> auditStructures(ctx.getSource())))
            .then(Commands.literal("auditprogression").executes(ctx -> auditProgression(ctx.getSource()))));
        dispatcher.register(Commands.literal("temple")
            .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) || src.getServer().isSingleplayer())
            .then(Commands.literal("shrine").executes(ctx -> spawn(ctx.getSource(), TempleType.SHRINE)))
            .then(Commands.literal("waystation").executes(ctx -> spawn(ctx.getSource(), TempleType.WAYSTATION)))
            .then(Commands.literal("crypt").executes(ctx -> spawn(ctx.getSource(), TempleType.CRYPT)))
            .then(Commands.literal("observatory").executes(ctx -> spawn(ctx.getSource(), TempleType.OBSERVATORY)))
            .then(Commands.literal("temple").executes(ctx -> spawn(ctx.getSource(), TempleType.TEMPLE)))
            .then(Commands.literal("complex").executes(ctx -> spawn(ctx.getSource(), TempleType.TEMPLE_COMPLEX)))
            .then(Commands.literal("remnant").executes(ctx -> spawnRemnant(ctx.getSource())))
            .then(Commands.literal("ritual_demo").executes(ctx -> startRitualDemo(ctx.getSource())))
            .then(Commands.literal("audit_structures").executes(ctx -> auditStructures(ctx.getSource())))
            .then(Commands.literal("audit_progression").executes(ctx -> auditProgression(ctx.getSource())))
            .then(Commands.literal("demo").executes(ctx -> setupScene(ctx.getSource(), SceneMode.CREATURES)))
            .then(Commands.literal("scene")
                .then(Commands.literal("structure").executes(ctx -> setupScene(ctx.getSource(), SceneMode.STRUCTURE)))
                .then(Commands.literal("armor").executes(ctx -> setupScene(ctx.getSource(), SceneMode.ARMOR)))
                .then(Commands.literal("creatures").executes(ctx -> setupScene(ctx.getSource(), SceneMode.CREATURES)))
                .then(Commands.literal("boss").executes(ctx -> setupScene(ctx.getSource(), SceneMode.BOSS)))
                .then(Commands.literal("weapons").executes(ctx -> setupScene(ctx.getSource(), SceneMode.WEAPONS)))
                .then(Commands.literal("curios").executes(ctx -> setupScene(ctx.getSource(), SceneMode.CURIOS)))
            )
            .then(Commands.literal("duel")
                .then(Commands.argument("mobA", StringArgumentType.string())
                    .then(Commands.argument("mobB", StringArgumentType.string())
                        .executes(ctx -> startDuel(
                            ctx.getSource(),
                            StringArgumentType.getString(ctx, "mobA"),
                            StringArgumentType.getString(ctx, "mobB"))))))
            .executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal("§e/temple shrine|temple|complex|scene <structure|armor|creatures|boss|weapons>"), false);
                return 1;
            })
        );
    }

    private static int spawn(CommandSourceStack src, TempleType type) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        BlockPos pos = BlockPos.containing(src.getPosition());
        try {
            TempleGenerator.generateTemple(level, pos, type);
            src.sendSuccess(() -> Component.literal("§a已生成: " + type.name()), false);
        } catch (Exception e) {
            src.sendFailure(Component.literal("§c生成失败: " + e.getMessage()));
        }
        return 1;
    }

    private static int spawnRemnant(CommandSourceStack src) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        BlockPos pos = BlockPos.containing(src.getPosition());
        BlockPos anchor = StasisRemnantBuilder.build(level, pos);
        src.sendSuccess(() -> Component.literal("Stasis Remnant built (anchor at " + anchor.toShortString() + ")"), false);
        return 1;
    }

    private static int startRitualDemo(CommandSourceStack src) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        BlockPos pos = BlockPos.containing(src.getPosition());
        level.setBlock(pos, com.templenihility.init.ModBlocks.NIHILITY_ALTAR.get().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof com.templenihility.blockentity.NihilityAltarBlockEntity altar) {
            altar.startStrippingRitual(level, null, net.minecraft.world.item.ItemStack.EMPTY);
        }
        return 1;
    }

    private static int auditStructures(CommandSourceStack src) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        TempleType[] types = TempleType.values();
        int totalContainers = 0;
        int totalNonEmpty = 0;
        int totalStacks = 0;
        int totalItems = 0;
        int totalWildVaults = 0;
        int totalBossLocked = 0;
        int totalWildVaultStacks = 0;
        int totalEmptyWildVaults = 0;
        int bannedT3Leaks = 0;

        for (int i = 0; i < types.length; i++) {
            TempleType type = types[i];
            BlockPos origin = new BlockPos(2000 + i * 128, 120, 2000);
            // Include every wing/crypt and all container block entities, not just a small central cube.
            int cx0 = (origin.getX() - 40) >> 4;
            int cx1 = (origin.getX() + 40) >> 4;
            int cz0 = (origin.getZ() - 40) >> 4;
            int cz1 = (origin.getZ() + 40) >> 4;
            for (int cx = cx0; cx <= cx1; cx++) {
                for (int cz = cz0; cz <= cz1; cz++) {
                    level.getChunk(cx, cz);
                }
            }

            TempleVariationPolicy.Blueprint bp = TempleVariationPolicy.blueprintFor(
                origin.asLong() ^ ((long) type.ordinal() << 48), type);
            TempleGenerator.generateTemple(level, origin, type);

            int containers = 0;
            int nonEmpty = 0;
            int stacks = 0;
            int items = 0;
            int wildVaults = 0;
            int bossLockedCount = 0;
            int wildVaultStacks = 0;
            int emptyWildVaults = 0;
            int structureLeaks = 0;
            java.util.List<String> samples = new java.util.ArrayList<>();

            for (int cx = cx0; cx <= cx1; cx++) {
                for (int cz = cz0; cz <= cz1; cz++) {
                    for (var blockEntity : List.copyOf(level.getChunk(cx, cz).getBlockEntities().values())) {
                        BlockPos p = blockEntity.getBlockPos();
                        if (Math.abs(p.getX() - origin.getX()) > 40
                            || Math.abs(p.getZ() - origin.getZ()) > 40
                            || p.getY() < origin.getY() - 16 || p.getY() > origin.getY() + 40) continue;
                        if (blockEntity instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box) {
                            containers++;
                            box.unpackLootTable(null);
                            int boxStacks = 0;
                            for (int slot = 0; slot < box.getContainerSize(); slot++) {
                                ItemStack stack = box.getItem(slot);
                                if (stack.isEmpty()) continue;
                                boxStacks++;
                                items += stack.getCount();
                                if (isBannedT3Loot(stack)) structureLeaks++;
                                if (samples.size() < 8) {
                                    samples.add(BuiltInRegistries.ITEM.getKey(stack.getItem()) + "x" + stack.getCount());
                                }
                            }
                            if (boxStacks > 0) nonEmpty++;
                            stacks += boxStacks;
                        } else if (blockEntity instanceof NihilityVaultBlockEntity vault
                            && (vault.isBossLocked() || vault.hasPendingWildLoot())) {
                            wildVaults++;
                            if (vault.isBossLocked()) bossLockedCount++;
                            // Debug-only materialization exercises real loot without removing the guardian lock.
                            vault.materializeWildLoot(level);
                            int vaultStacks = 0;
                            for (ItemStack stack : vault.getItems()) {
                                if (stack.isEmpty()) continue;
                                vaultStacks++;
                                if (isBannedT3Loot(stack)) structureLeaks++;
                            }
                            wildVaultStacks += vaultStacks;
                            if (vaultStacks == 0) emptyWildVaults++;
                        }
                    }
                }
            }

            totalContainers += containers;
            totalNonEmpty += nonEmpty;
            totalStacks += stacks;
            totalItems += items;
            totalWildVaults += wildVaults;
            totalBossLocked += bossLockedCount;
            totalWildVaultStacks += wildVaultStacks;
            totalEmptyWildVaults += emptyWildVaults;
            bannedT3Leaks += structureLeaks;
            String line = String.format(
                "[STRUCT AUDIT] type=%s rot=%d mirror=%s style=%d theme=%s crypt=%s wings=%s/%s containers=%d nonEmpty=%d stacks=%d items=%d wildVaults=%d bossLocked=%d wildVaultStacks=%d emptyWildVaults=%d bannedT3Leaks=%d samples=%s",
                type.name(), bp.quarterTurns() * 90, bp.mirrorX(), bp.styleVariant(), bp.theme().name(),
                bp.hasSecretCrypt(), bp.westModule().name(), bp.eastModule().name(),
                containers, nonEmpty, stacks, items, wildVaults, bossLockedCount, wildVaultStacks,
                emptyWildVaults, structureLeaks, String.join(",", samples));
            TempleNihilityMod.LOGGER.info(line);
            src.sendSuccess(() -> Component.literal(line), false);
        }

        boolean ok = bannedT3Leaks == 0 && totalWildVaults > 0 && totalBossLocked == totalWildVaults
            && totalWildVaultStacks > 0 && totalEmptyWildVaults == 0;
        String done = String.format(
            "[STRUCT AUDIT DONE] archetypes=%d totalContainers=%d totalNonEmpty=%d totalStacks=%d totalItems=%d wildVaults=%d bossLocked=%d wildVaultStacks=%d bannedT3Leaks=%d emptyWildVaults=%d ok=%s",
            types.length, totalContainers, totalNonEmpty, totalStacks, totalItems, totalWildVaults,
            totalBossLocked, totalWildVaultStacks, bannedT3Leaks, totalEmptyWildVaults, ok);
        TempleNihilityMod.LOGGER.info(done);
        if (ok) src.sendSuccess(() -> Component.literal(done), false);
        else src.sendFailure(Component.literal(done));
        return ok ? 1 : 0;
    }

    private static int auditProgression(CommandSourceStack src) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;

        int count = 0;
        for (var holder : level.getServer().getAdvancements().getAllAdvancements()) {
            var id = holder.id();
            if (id.getNamespace().equals(TempleNihilityMod.MOD_ID) && id.getPath().startsWith("templenihility/")) {
                count++;
            }
        }

        int tagSize = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
            .get(ModTags.Structures.NIHILITY_LANDMARKS)
            .map(holders -> holders.size())
            .orElse(0);
        BlockPos nearest = level.findNearestMapStructure(
            ModTags.Structures.NIHILITY_LANDMARKS, new BlockPos(0, 80, 0),
            com.templenihility.item.StarCompassPolicy.SEARCH_RADIUS_CHUNKS, false);
        var bearing = com.templenihility.item.StarCompassPolicy.resolveBearing(
            0, 0, nearest != null ? nearest.getX() : 120, nearest != null ? nearest.getZ() : -80);

        var recipes = level.getServer().getRecipeManager();
        boolean catalystRecipe = recipes.byKey(ResourceKey.create(Registries.RECIPE,
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "abyssal_catalyst"))).isPresent();
        boolean singularityRecipe = recipes.byKey(ResourceKey.create(Registries.RECIPE,
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "ritual/crystal_block_to_singularity"))).isPresent();

        String line = String.format(
            "[PROGRESSION AUDIT] advancements=%d landmarkTagSize=%d nearestFound=%s nearestPos=%s sampleDir=%s sampleDist=%d catalystRecipe=%s singularityRecipe=%s",
            count, tagSize, nearest != null, nearest != null ? nearest : "none", bearing.direction(),
            bearing.horizontalDistance(), catalystRecipe, singularityRecipe);
        TempleNihilityMod.LOGGER.info(line);
        src.sendSuccess(() -> Component.literal(line), false);

        boolean ok = count >= 15 && tagSize >= 1 && catalystRecipe && singularityRecipe;
        String done = String.format("[PROGRESSION AUDIT DONE] ok=%s", ok);
        TempleNihilityMod.LOGGER.info(done);
        if (ok) src.sendSuccess(() -> Component.literal(done), false);
        else src.sendFailure(Component.literal(done));
        return ok ? 1 : 0;
    }

    private static int setupScene(CommandSourceStack src, SceneMode mode) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        ServerPlayer player = src.getPlayer();
        if (player == null) return 0;

        // CRITICAL: use server-level CommandSourceStack (not non-op singleplayer src!) so difficulty & time ALWAYS apply!
        CommandSourceStack silent = level.getServer().createCommandSourceStack().withSuppressedOutput();
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        // Use a consistent clean plateau at fixed coordinates per scene so worlds never overlap or get messy!
        BlockPos origin = new BlockPos(-514, 70, 100);

        // Golden-twilight lighting tuned per scene for maximum readability AND dramatic VFX contrast!
        String timeStr = switch (mode) {
            case STRUCTURE -> "12250"; // Warm golden sunset — gothic cathedral & cyan spires pop crisply
            case ARMOR -> "6000";      // Clear noon daylight — zero shadow ambiguity on armor UV & gold trim
            case CREATURES -> "2200";  // Bright morning daylight — silhouettes, armor & combat sparks read cleanly
            case BOSS -> "1800";       // Crisp morning light — Saint Boss Bar, spacing & void beams stay legible
            case WEAPONS, CURIOS -> "2200"; // Bright daylight — weapon swings, Curios procs & enemy squads stay crystal clear
            default -> "12400";
        };
        level.getServer().getCommands().performPrefixedCommand(silent, "time set " + timeStr);
        level.getServer().getCommands().performPrefixedCommand(silent, "weather clear");
        level.getServer().getCommands().performPrefixedCommand(silent, "difficulty normal");
        level.getServer().getCommands().performPrefixedCommand(silent, "gamerule doDaylightCycle false");
        level.getServer().getCommands().performPrefixedCommand(silent, "gamerule doMobSpawning false");
        TempleNihilityMod.LOGGER.debug("Scene env check diff={} time={}", level.getDifficulty(), timeStr);

        // Clear surrounding entities
        AABB clearBox = new AABB(origin.getX() - 48, origin.getY() - 16, origin.getZ() - 48,
            origin.getX() + 48, origin.getY() + 36, origin.getZ() + 48);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, clearBox)) mob.discard();
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, clearBox)) stand.discard();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, clearBox)) item.discard();

        // Equip player with full Nihility Armor + signature weapons
        equipNihilityKit(player);
        VoidPower.set(player, 100);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());

        switch (mode) {
            case STRUCTURE -> buildStructureScene(level, player, origin);
            case ARMOR -> buildArmorScene(level, player, origin);
            case CREATURES -> buildCreaturesScene(level, player, origin);
            case BOSS -> buildBossScene(level, player, origin);
            case WEAPONS -> buildWeaponsScene(level, player, origin);
            case CURIOS -> buildCuriosScene(level, player, origin);
            default -> {}
        }

        activeScene = mode;
        sceneOrigin = origin;
        sceneStartTick = level.getGameTime();
        sceneStage = 0;
        scenePlayerId = player.getUUID();
        TempleNihilityMod.LOGGER.debug("Temple scene ready: {}", mode.name());
        return 1;
    }

    private static void equipNihilityKit(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NIHILITY_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.NIHILITY_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.NIHILITY_LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NIHILITY_BOOTS.get()));
        player.getInventory().setItem(0, new ItemStack(ModItems.NIHILITY_SWORD.get()));
        player.getInventory().setItem(1, new ItemStack(ModItems.NIHILITY_GREATSWORD.get()));
        player.getInventory().setItem(2, new ItemStack(ModItems.NIHILITY_DAGGER.get()));
        player.getInventory().setItem(3, new ItemStack(ModItems.NIHILITY_AXE.get()));
        player.getInventory().setItem(4, new ItemStack(ModItems.NIHILITY_BARRIER_CORE.get()));
        player.getInventory().setItem(5, new ItemStack(ModItems.NIHILITY_ABYSSAL_DRUM.get()));
    }

    private static void buildPlateau(ServerLevel level, BlockPos origin, int radius) {
        var air = Blocks.AIR.defaultBlockState();
        var deepslate = Blocks.DEEPSLATE.defaultBlockState();
        var polished = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        var gilded = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        var rune = ModBlocks.NIHILITY_RUNE_BRICKS.get().defaultBlockState();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean rim = Math.abs(dx) == radius || Math.abs(dz) == radius;
                boolean accent = (Math.abs(dx) == 8 && Math.abs(dz) <= 8) || (Math.abs(dz) == 8 && Math.abs(dx) <= 8);
                for (int dy = -2; dy <= -1; dy++) {
                    BlockPos bp = origin.offset(dx, dy, dz);
                    var st = (dy == -1) ? (rim ? gilded : accent ? rune : polished) : deepslate;
                    if (level.getBlockState(bp) != st) level.setBlock(bp, st, 2);
                }
                for (int dy = 0; dy <= 24; dy++) {
                    BlockPos bp = origin.offset(dx, dy, dz);
                    if (!level.getBlockState(bp).isAir()) level.setBlock(bp, air, 2);
                }
            }
        }
    }

    // ==================== SCENE 1: TEMPLE ARCHITECTURE ====================
    private static void buildStructureScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 19);
        // Generate full rebuilt TEMPLE_COMPLEX centered at origin
        TempleGenerator.generateTemple(level, origin, TempleType.TEMPLE_COMPLEX);
        // Also clear entities inside structure so architectural flyover is crystal clean
        AABB box = new AABB(origin.getX() - 32, origin.getY() - 4, origin.getZ() - 32,
            origin.getX() + 32, origin.getY() + 30, origin.getZ() + 32);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        // Start ALREADY positioned & aimed at the exact start of the orbital flyover (zero sky frame!)
        double a0 = -Math.PI * 0.72;
        double r0 = 23.5;
        double cx0 = origin.getX() + 0.5 + Math.cos(a0) * r0;
        double cz0 = origin.getZ() + 0.5 + Math.sin(a0) * r0;
        double cy0 = origin.getY() + 9.5;
        double dx0 = (origin.getX() + 0.5) - cx0;
        double dy0 = (origin.getY() + 6.5) - cy0;
        double dz0 = (origin.getZ() + 2.0) - cz0;
        float yaw0 = (float) (Math.toDegrees(Math.atan2(dz0, dx0)) - 90.0);
        float pitch0 = (float) (-Math.toDegrees(Math.atan2(dy0, Math.sqrt(dx0 * dx0 + dz0 * dz0))));
        player.teleportTo(level, cx0, cy0, cz0, Set.of(), yaw0, pitch0, false);
    }

    // ==================== SCENE 2: ARMOR 360 SHOWCASE ====================
    private static void buildArmorScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 16);
        // Place a Shrine backdrop behind the armor inspection pedestal
        TempleGenerator.generateTemple(level, origin.offset(0, 0, -11), TempleType.SHRINE);
        AABB box = new AABB(origin.getX() - 24, origin.getY() - 4, origin.getZ() - 24,
            origin.getX() + 24, origin.getY() + 20, origin.getZ() + 24);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        // Well-lit golden-obsidian inspection dais with recessed Nihility Lamps
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean lampPos = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                level.setBlock(origin.offset(dx, -1, dz),
                    lampPos ? ModBlocks.NIHILITY_LAMP.get().defaultBlockState()
                        : ((Math.abs(dx) == 3 || Math.abs(dz) == 3)
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : ModBlocks.NIHILITY_TILES.get().defaultBlockState()), 2);
            }
        }

        // Spawn 2 Armored Mannequins (Front-facing left, Back-facing right) so BOTH front & back are always crystal clear!
        ArmorStand frontStand = (ArmorStand) createVanilla(level, "armor_stand");
        if (frontStand != null) {
            frontStand.snapTo(origin.getX() - 1.8 + 0.5, origin.getY(), origin.getZ() - 2.2 + 0.5, 0.0f, 0.0f);
            frontStand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NIHILITY_HELMET.get()));
            frontStand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.NIHILITY_CHESTPLATE.get()));
            frontStand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.NIHILITY_LEGGINGS.get()));
            frontStand.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NIHILITY_BOOTS.get()));
            frontStand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.NIHILITY_SWORD.get()));
            level.addFreshEntity(frontStand);
        }
        ArmorStand backStand = (ArmorStand) createVanilla(level, "armor_stand");
        if (backStand != null) {
            backStand.snapTo(origin.getX() + 2.2 + 0.5, origin.getY(), origin.getZ() - 2.2 + 0.5, 180.0f, 0.0f);
            backStand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NIHILITY_HELMET.get()));
            backStand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.NIHILITY_CHESTPLATE.get()));
            backStand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.NIHILITY_LEGGINGS.get()));
            backStand.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NIHILITY_BOOTS.get()));
            backStand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.NIHILITY_GREATSWORD.get()));
            level.addFreshEntity(backStand);
        }

        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 0.05, origin.getZ() + 0.5,
            Set.of(), 180.0f, 6.0f, false);
    }

    // ==================== SCENE 3: T1-T4 CREATURE COMBAT ====================
    private static void buildCreaturesScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 17);
        // Rebuilt Temple Shrine backdrop
        TempleGenerator.generateTemple(level, origin.offset(0, 0, -14), TempleType.SHRINE);
        AABB box = new AABB(origin.getX() - 32, origin.getY() - 4, origin.getZ() - 32,
            origin.getX() + 32, origin.getY() + 24, origin.getZ() + 32);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        // Spawn T1 Believer, T2 Follower, T3 Envoy on the left side facing hostile raiders on the right!
        NihilityCreature t1 = spawnTempleMob(level, ModEntities.NIHILITY_BELIEVER.get(), origin.getX() - 4.0, origin.getY(), origin.getZ() - 3.5);
        NihilityCreature t2 = spawnTempleMob(level, ModEntities.NIHILITY_FOLLOWER.get(), origin.getX() - 3.0, origin.getY(), origin.getZ() - 1.5);
        NihilityCreature t3 = spawnTempleMob(level, ModEntities.NIHILITY_ENVOY.get(), origin.getX() - 5.2, origin.getY(), origin.getZ() - 2.0);
        // Authentic combat stats — no artificial resistance or regeneration crutches

        // Spawn real hostile enemies (Vindicators + Skeleton archers so T2 guards & T3 deflects arrows!)
        Mob e1 = spawnRaider(level, "vindicator", origin.getX() + 3.5, origin.getY(), origin.getZ() - 3.0, new ItemStack(Items.IRON_AXE));
        Mob e2 = spawnRaider(level, "vindicator", origin.getX() + 4.2, origin.getY(), origin.getZ() - 1.0, new ItemStack(Items.IRON_AXE));
        Mob e3 = spawnRaider(level, "skeleton", origin.getX() + 6.5, origin.getY(), origin.getZ() - 2.5, new ItemStack(Items.BOW));
        Mob e4 = spawnRaider(level, "pillager", origin.getX() + 6.2, origin.getY(), origin.getZ() - 0.5, new ItemStack(Items.CROSSBOW));

        // Lock mutual combat targets immediately!
        if (e1 != null) { t1.becomeHostileTo(e1); e1.setTarget(t1); }
        if (e2 != null) { t2.becomeHostileTo(e2); e2.setTarget(t2); }
        if (e3 != null) { t3.becomeHostileTo(e3); e3.setTarget(t3); }
        if (e4 != null) { e4.setTarget(t2); }

        // Elevate observer camera cleanly overlooking the entire arena (closer dramatic framing!)
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 2.9, origin.getZ() + 5.8,
            Set.of(), 180.0f, 18.0f, false);
    }

    // ==================== SCENE 4: T5 SAINT BOSS DUEL ====================
    private static void buildBossScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 19);
        // Generate full rebuilt TEMPLE_COMPLEX and fight inside the North Challenge Court (z = +7..+15)!
        TempleGenerator.generateTemple(level, origin, TempleType.TEMPLE_COMPLEX);
        AABB box = new AABB(origin.getX() - 32, origin.getY() - 4, origin.getZ() - 32,
            origin.getX() + 32, origin.getY() + 30, origin.getZ() + 32);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        // Spawn T5 Nihility Saint right before the Sovereign Throne Arch at (0, 1, 13.8)
        NihilitySaint saint = (NihilitySaint) spawnTempleMob(level, ModEntities.NIHILITY_SAINT.get(),
            origin.getX() + 0.5, origin.getY() + 1.0, origin.getZ() + 13.8);
        saint.setYRot(180.0f);
        saint.setYHeadRot(180.0f);

        // Authentic SURVIVAL MODE duel — no artificial Resistance or Regeneration crutches!
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 1.05, origin.getZ() + 7.2,
            Set.of(), 0.0f, -2.0f, false);
        saint.becomeHostileTo(player);
    }

    // ==================== SCENE 5: WEAPON COMBAT GAUNTLET ====================
    private static void buildWeaponsScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 17);
        TempleGenerator.generateTemple(level, origin.offset(0, 0, -16), TempleType.SHRINE);
        AABB box = new AABB(origin.getX() - 32, origin.getY() - 4, origin.getZ() - 32,
            origin.getX() + 32, origin.getY() + 24, origin.getZ() + 32);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        // Spawn Wave 1 enemy formation directly ahead of player (for Blade of Zero slash!)
        spawnWeaponTargetWave(level, origin, 1);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, LivingEntity::isAlive)) m.setTarget(player);

        CuriosCompat.equipShowcaseLoadout(player, "clear");
        // Authentic SURVIVAL MODE weapon test — no artificial Resistance or Regeneration crutches!
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 0.05, origin.getZ() + 4.2,
            Set.of(), 180.0f, 2.0f, false);
    }

    private static void spawnWeaponTargetWave(ServerLevel level, BlockPos origin, int wave) {
        if (wave == 1) {
            // Well-framed squad of armored Husks & Vindicator 9-12 blocks ahead for clean Blade of Zero draw & knockback
            double[][] pts = { {-1.8, -1.6}, {0.0, -1.2}, {1.8, -1.6}, {-1.4, -3.6}, {1.4, -3.6} };
            for (int i = 0; i < pts.length; i++) {
                Mob m = spawnRaider(level, i == 1 ? "vindicator" : "husk",
                    origin.getX() + 0.5 + pts[i][0], origin.getY(), origin.getZ() + pts[i][1],
                    new ItemStack(Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (i == 1) {
                        m.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 240, 0, false, true));
                        m.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 0, false, true));
                    }
                    m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false));
                }
            }
        } else if (wave == 2) {
            // Heavy Ravager + 2 Armored Husks framed cleanly for Boundary Greatsword 3-wave fissure pillars
            Mob rav = (Mob) createVanilla(level, "ravager");
            if (rav != null) {
                rav.snapTo(origin.getX() + 0.5, origin.getY(), origin.getZ() - 4.2, 0.0f, 0.0f);
                level.addFreshEntity(rav);
            }
            for (double x : new double[] {-2.6, 2.6}) {
                Mob h = spawnRaider(level, "husk", origin.getX() + 0.5 + x, origin.getY(), origin.getZ() - 6.0,
                    new ItemStack(Items.IRON_SWORD));
                if (h != null) h.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            }
        } else {
            // Balanced unbuffed-survival squad: vanguard Husks for Missing Step, mid-row for X-slash, iron-helmet Skeleton flankers for Drum & Barrier
            double[][] husks = { {-1.3, 0.0}, {0.0, -0.3}, {1.3, 0.0}, {-1.7, -3.5}, {1.7, -3.5} };
            for (double[] pt : husks) {
                Mob m = spawnRaider(level, "husk", origin.getX() + 0.5 + pt[0], origin.getY(), origin.getZ() + pt[1],
                    new ItemStack(Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 45, 1, false, false));
                }
            }
            for (double x : new double[] {-2.5, 2.5}) {
                spawnRaider(level, "skeleton", origin.getX() + 0.5 + x, origin.getY(), origin.getZ() - 5.8,
                    new ItemStack(Items.BOW));
            }
        }
    }

    private static <T extends NihilityCreature> T spawnTempleMob(ServerLevel level, EntityType<T> type,
                                                                 double x, double y, double z) {
        T entity = type.create(level, EntitySpawnReason.COMMAND);
        if (entity != null) {
            entity.snapTo(x, y, z, 0.0f, 0.0f);
            entity.setPersistenceRequired();
            level.addFreshEntity(entity);
        }
        return entity;
    }

    private static Entity createVanilla(ServerLevel level, String vanillaId) {
        var opt = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.withDefaultNamespace(vanillaId));
        if (opt.isEmpty()) {
            TempleNihilityMod.LOGGER.warn("Missing entity type for showcase: {}", vanillaId);
            return null;
        }
        return opt.get().create(level, EntitySpawnReason.COMMAND);
    }

    private static Mob spawnRaider(ServerLevel level, String vanillaId,
                                   double x, double y, double z, ItemStack weapon) {
        Entity created = createVanilla(level, vanillaId);
        if (created instanceof Mob mob) {
            mob.snapTo(x, y, z, 180.0f, 0.0f);
            mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            mob.setPersistenceRequired();
            if ("skeleton".equals(vanillaId)) {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            }
            level.addFreshEntity(mob);
            return mob;
        }
        return null;
    }

    /** Server-tick scene director driving camera flight, wave spawns, and live combat choreography! */
    public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (duelMobA != null && duelMobB != null && level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            tickDuel(level);
        }
        if (activeScene == SceneMode.NONE || sceneStartTick < 0L || scenePlayerId == null) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(scenePlayerId);
        if (player == null || player.level() != level) return;

        long elapsed = level.getGameTime() - sceneStartTick;
        // Authentic VoidPower flow during combat (no 1-second infinite refill crutch)

        switch (activeScene) {
            case STRUCTURE -> tickStructureFlyover(level, player, elapsed);
            case CREATURES -> tickCreaturesCombat(level, player, elapsed);
            case BOSS -> tickBossDuel(level, player, elapsed);
            case WEAPONS -> tickWeaponsGauntlet(level, player, elapsed);
            case CURIOS -> tickCuriosShowcase(level, player, elapsed);
            case ARMOR -> {
                if (elapsed > 360) activeScene = SceneMode.NONE;
            }
            default -> {}
        }
    }

    /** Smooth orbital helicopter flyover around the rebuilt Temple Complex (15s = 300 ticks). */
    private static void tickStructureFlyover(ServerLevel level, ServerPlayer player, long elapsed) {
        // Delay 65 ticks (~3.2s) for chat clear & recording start before sweeping orbit
        if (elapsed < 35) return;
        double t = (elapsed - 35) / 260.0;
        if (t > 1.05) {
            activeScene = SceneMode.NONE;
            return;
        }
        double clamped = Math.min(1.0, t);
        // Smooth 320-degree sweeping orbit from South Triumphal Gate -> East Energy Wing -> North Challenge Court -> West Vault Wing -> Central Astral Spire!
        double angle = -Math.PI * 0.72 + clamped * Math.PI * 1.85;
        double radius = 23.5 - Math.sin(clamped * Math.PI) * 3.5;
        double height = 9.5 + Math.sin(clamped * Math.PI) * 7.5;
        double camX = sceneOrigin.getX() + 0.5 + Math.cos(angle) * radius;
        double camZ = sceneOrigin.getZ() + 0.5 + Math.sin(angle) * radius;
        double camY = sceneOrigin.getY() + height;
        double lookX = sceneOrigin.getX() + 0.5;
        double lookY = sceneOrigin.getY() + 6.5;
        double lookZ = sceneOrigin.getZ() + 2.0;
        double dx = lookX - camX;
        double dy = lookY - camY;
        double dz = lookZ - camZ;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        player.teleportTo(level, camX, camY, camZ, Set.of(), yaw, pitch, false);
    }

    /** Live T1-T4 vs Raiders arena director (triggers Follower Intercept, Envoy Rift, Grand Envoy Domain+Shield+Recall!). */
    private static void tickCreaturesCombat(ServerLevel level, ServerPlayer player, long elapsed) {
        AABB arena = new AABB(sceneOrigin.getX() - 22, sceneOrigin.getY() - 4, sceneOrigin.getZ() - 22,
            sceneOrigin.getX() + 22, sceneOrigin.getY() + 16, sceneOrigin.getZ() + 22);

        // Keep enemies focused on Nihility creatures (not wandering away)
        if (elapsed % 15 == 0) {
            List<NihilityCreature> defenders = level.getEntitiesOfClass(NihilityCreature.class, arena, LivingEntity::isAlive);
            List<Mob> enemies = level.getEntitiesOfClass(Mob.class, arena, m -> !(m instanceof NihilityCreature) && m.isAlive());
            for (int i = 0; i < defenders.size() && !enemies.isEmpty(); i++) {
                NihilityCreature def = defenders.get(i);
                if (def.getTarget() == null || !def.getTarget().isAlive()) {
                    def.becomeHostileTo(enemies.get(i % enemies.size()));
                }
            }
            for (int i = 0; i < enemies.size() && !defenders.isEmpty(); i++) {
                Mob en = enemies.get(i);
                if (en.getTarget() == null || !en.getTarget().isAlive()) {
                    en.setTarget(defenders.get(i % defenders.size()));
                }
            }
        }

        // Stage 1 (elapsed 95 = ~2s into recording): Trigger T2 Follower Halberd Intercept + T3 Envoy Rift Direction!
        if (sceneStage == 0 && elapsed >= 95) {
            sceneStage = 1;
            List<Mob> enemies = level.getEntitiesOfClass(Mob.class, arena, m -> !(m instanceof NihilityCreature) && m.isAlive());
            if (!enemies.isEmpty()) {
                for (NihilityCreature c : level.getEntitiesOfClass(NihilityCreature.class, arena)) {
                    if (c instanceof NihilityFollower fl) {
                        fl.triggerShowcaseAction(ActionType.FOLLOWER_INTERCEPT, enemies.get(0));
                    } else if (c instanceof NihilityEnvoy en) {
                        en.triggerShowcaseAction(ActionType.ENVOY_RIFT_DIRECTION, enemies.get(Math.min(1, enemies.size() - 1)));
                    }
                }
            }
        }
        // Stage 2 (elapsed 195 = ~7s into recording): Spawn T4 Grand Envoy + fresh Ravager & Vindicators -> Domain + 4 Shields!
        else if (sceneStage == 1 && elapsed >= 195) {
            sceneStage = 2;
            NihilityGrandEnvoy ge = spawnTempleMob(level, ModEntities.NIHILITY_GRAND_ENVOY.get(),
                sceneOrigin.getX() - 1.5, sceneOrigin.getY(), sceneOrigin.getZ() - 2.5);
            ge.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 2, false, false));
            ge.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2, false, false));

            Mob rav = (Mob) createVanilla(level, "ravager");
            if (rav != null) {
                rav.snapTo(sceneOrigin.getX() + 4.5, sceneOrigin.getY(), sceneOrigin.getZ() - 2.5, 90.0f, 0.0f);
                rav.setTarget(ge);
                level.addFreshEntity(rav);
                ge.becomeHostileTo(rav);
                ge.triggerShowcaseAction(ActionType.GRAND_ENVOY_DOMAIN, rav);
            }
            Mob rv1 = spawnRaider(level, "vindicator", sceneOrigin.getX() + 5.2, sceneOrigin.getY(), sceneOrigin.getZ() - 0.5,
                new ItemStack(Items.IRON_AXE));
            if (rv1 != null) rv1.setTarget(ge);
            Mob rv2 = spawnRaider(level, "skeleton", sceneOrigin.getX() + 6.0, sceneOrigin.getY(), sceneOrigin.getZ() - 4.2,
                new ItemStack(Items.BOW));
            if (rv2 != null) rv2.setTarget(ge);
        }
        // Stage 3 (elapsed 275 = ~11s into recording): Grand Envoy raises 4-Shield Ritual Barrier & clashes!
        else if (sceneStage == 2 && elapsed >= 275) {
            sceneStage = 3;
            List<Mob> enemies = level.getEntitiesOfClass(Mob.class, arena, m -> !(m instanceof NihilityCreature) && m.isAlive());
            for (NihilityGrandEnvoy ge : level.getEntitiesOfClass(NihilityGrandEnvoy.class, arena)) {
                if (!enemies.isEmpty()) {
                    ge.triggerShowcaseAction(ActionType.GRAND_ENVOY_SHIELD, enemies.get(0));
                }
            }
        }
        // End cleanly
        else if (elapsed >= 440) {
            activeScene = SceneMode.NONE;
        }
    }

    /** Live T5 Saint Boss Duel inside Challenge Court (alternates Erasure Line -> Missing Zones -> Void Terminus!). */
    private static void tickBossDuel(ServerLevel level, ServerPlayer player, long elapsed) {
        AABB court = new AABB(sceneOrigin.getX() - 16, sceneOrigin.getY() - 2, sceneOrigin.getZ() - 4,
            sceneOrigin.getX() + 16, sceneOrigin.getY() + 16, sceneOrigin.getZ() + 24);
        List<NihilitySaint> saints = level.getEntitiesOfClass(NihilitySaint.class, court, LivingEntity::isAlive);
        if (saints.isEmpty()) return;
        NihilitySaint saint = saints.get(0);

        if (elapsed % 20 == 0) {
            saint.setTarget(player);
            saint.setAggressive(true);
        }
        // Keep player inside the Challenge Court facing the Saint if Rift Dagger dash carries past him
        if (player.getZ() > sceneOrigin.getZ() + 11.8 || (elapsed == 312)) {
            double px = sceneOrigin.getX() + 0.5;
            double py = sceneOrigin.getY() + 1.05;
            double pz = sceneOrigin.getZ() + 7.6;
            double dx = saint.getX() - px;
            double dy = (saint.getY() + 1.4) - (py + 1.62);
            double dz = saint.getZ() - pz;
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            player.teleportTo(level, px, py, pz, Set.of(), yaw, pitch, false);
        }

        // 1) Erasure Line Beam (elapsed 95 = ~1.8s into recording)
        if (sceneStage == 0 && elapsed >= 95) {
            sceneStage = 1;
            saint.triggerShowcaseAction(ActionType.SAINT_ERASURE_LINE, player);
        }
        // 2) Missing Zones Void Geysers (elapsed 185 = ~6.2s into recording)
        else if (sceneStage == 1 && elapsed >= 185) {
            sceneStage = 2;
            saint.triggerShowcaseAction(ActionType.SAINT_MISSING_ZONE, player);
        }
        // 3) Void Terminus 6-Pillar Ascension Ultimate (elapsed 270 = ~10.5s into recording)
        else if (sceneStage == 2 && elapsed >= 270) {
            sceneStage = 3;
            saint.triggerShowcaseAction(ActionType.SAINT_VOID_TERMINUS, player);
            NihilityVisualEffects.saintVoidTerminusActivate(saint, saint.position());
        }
        // 4) Second Erasure Line Finale (elapsed 355 = ~14.7s into recording)
        else if (sceneStage == 3 && elapsed >= 355) {
            sceneStage = 4;
            saint.triggerShowcaseAction(ActionType.SAINT_ERASURE_LINE, player);
        } else if (elapsed >= 450) {
            activeScene = SceneMode.NONE;
        }
    }

    /** Spawns Wave 2 & Wave 3 enemy squads seamlessly for Greatsword & Dagger/Drum live weapon tests! */
    private static void tickWeaponsGauntlet(ServerLevel level, ServerPlayer player, long elapsed) {
        AABB arena = new AABB(sceneOrigin.getX() - 24, sceneOrigin.getY() - 4, sceneOrigin.getZ() - 24,
            sceneOrigin.getX() + 24, sceneOrigin.getY() + 16, sceneOrigin.getZ() + 24);
        if (elapsed % 12 == 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena, LivingEntity::isAlive)) {
                if (m.getTarget() == null) m.setTarget(player);
            }
        }
        // Wave 2 spawns at elapsed 165 (~5.0s into recording) right before Greatsword Boundary Break!
        if (sceneStage == 0 && elapsed >= 165) {
            sceneStage = 1;
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena)) m.discard();
            player.teleportTo(level, sceneOrigin.getX() + 0.5, sceneOrigin.getY() + 0.05, sceneOrigin.getZ() + 4.4,
                Set.of(), 170.0f, 3.0f, false);
            spawnWeaponTargetWave(level, sceneOrigin, 2);
        }
        // Wave 3 spawns at elapsed 280 (~10.8s into recording) for Rift Dagger Backstab & Missing Mark Detonation
        else if (sceneStage == 1 && elapsed >= 280) {
            sceneStage = 2;
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena)) m.discard();
            player.teleportTo(level, sceneOrigin.getX() + 0.5, sceneOrigin.getY() + 0.05, sceneOrigin.getZ() + 4.0,
                Set.of(), 180.0f, 3.0f, false);
            spawnWeaponTargetWave(level, sceneOrigin, 3);
        }
        // Wave 4 spawns at elapsed 390 (~16.3s into recording) for Nihility Axe Shatter Cleave & 4pc Zero Counter!
        else if (sceneStage == 2 && elapsed >= 390) {
            sceneStage = 3;
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena)) m.discard();
            player.teleportTo(level, sceneOrigin.getX() + 0.5, sceneOrigin.getY() + 0.05, sceneOrigin.getZ() + 3.2,
                Set.of(), 180.0f, 3.0f, false);
            double[][] axeWave = { {-1.5, 0.2}, {0.0, -0.2}, {1.5, 0.2}, {0.0, -1.8} };
            for (int i = 0; i < axeWave.length; i++) {
                Mob m = spawnRaider(level, i == 0 ? "vindicator" : "husk",
                    sceneOrigin.getX() + 0.5 + axeWave[i][0], sceneOrigin.getY(), sceneOrigin.getZ() + axeWave[i][1],
                    new ItemStack(i == 0 ? Items.IRON_AXE : Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                }
            }
        } else if (elapsed >= 520) {
            activeScene = SceneMode.NONE;
        }
    }

    // ==================== SCENE 6: FOUR-ASPECT CURIOS BUILDS ====================
    private static void buildCuriosScene(ServerLevel level, ServerPlayer player, BlockPos origin) {
        buildPlateau(level, origin, 17);
        TempleGenerator.generateTemple(level, origin.offset(0, 0, -16), TempleType.SHRINE);
        AABB box = new AABB(origin.getX() - 32, origin.getY() - 4, origin.getZ() - 32,
            origin.getX() + 32, origin.getY() + 24, origin.getZ() + 32);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) mob.discard();

        player.setGameMode(GameType.SURVIVAL);
        CuriosCompat.equipShowcaseLoadout(player, "chaos");
        VoidPower.set(player, 120);
        // Start at 45% HP so Chaos Blood Ring (+40% dmg & <40% Chaos Splash) activates right in real combat!
        player.setHealth(Math.min(player.getMaxHealth(), 9.0F));
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 0.05, origin.getZ() + 2.8,
            Set.of(), 180.0f, 3.0f, false);
        spawnCuriosStageWave(level, origin, 0);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, LivingEntity::isAlive)) m.setTarget(player);
        player.sendOverlayMessage(Component.literal("§d【混沌构筑】血戒燃血 + 手甲五连 + 命定暴击 + 王冠免死过载"));
    }

    private static void spawnCuriosStageWave(ServerLevel level, BlockPos origin, int stage) {
        if (stage == 0) {
            double[][] pts = { {-1.3, 0.2}, {0.0, 0.0}, {1.3, 0.2}, {-1.8, -1.6}, {1.8, -1.6} };
            for (int i = 0; i < pts.length; i++) {
                Mob m = spawnRaider(level, i == 1 ? "vindicator" : "husk",
                    origin.getX() + 0.5 + pts[i][0], origin.getY(), origin.getZ() + pts[i][1],
                    new ItemStack(Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                }
            }
        } else if (stage == 1) {
            double[][] pts = { {-1.4, 0.3}, {0.0, 0.0}, {1.4, 0.3}, {-1.6, -1.4}, {1.6, -1.4} };
            for (int i = 0; i < pts.length; i++) {
                Mob m = spawnRaider(level, i == 0 ? "vindicator" : "husk",
                    origin.getX() + 0.5 + pts[i][0], origin.getY(), origin.getZ() + pts[i][1],
                    new ItemStack(Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                }
            }
        } else {
            double[][] melee = { {-1.2, 0.2}, {0.0, -0.2}, {1.2, 0.2} };
            for (double[] pt : melee) {
                Mob m = spawnRaider(level, "husk",
                    origin.getX() + 0.5 + pt[0], origin.getY(), origin.getZ() + pt[1],
                    new ItemStack(Items.IRON_SWORD));
                if (m != null) {
                    m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                }
            }
            for (double x : new double[] { -3.6, 0.0, 3.6 }) {
                spawnRaider(level, "skeleton",
                    origin.getX() + 0.5 + x, origin.getY(), origin.getZ() - 5.8,
                    new ItemStack(Items.BOW));
            }
        }
    }

    private static void tickCuriosShowcase(ServerLevel level, ServerPlayer player, long elapsed) {
        AABB arena = new AABB(sceneOrigin.getX() - 24, sceneOrigin.getY() - 4, sceneOrigin.getZ() - 24,
            sceneOrigin.getX() + 24, sceneOrigin.getY() + 16, sceneOrigin.getZ() + 24);
        if (elapsed % 12 == 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena, LivingEntity::isAlive)) {
                if (m.getTarget() == null) m.setTarget(player);
            }
        }
        // Stage 1: Abyss Immortal Build (elapsed 185 = ~6.5s into recording)
        if (sceneStage == 0 && elapsed >= 185) {
            sceneStage = 1;
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena)) m.discard();
            CuriosCompat.equipShowcaseLoadout(player, "abyss");
            player.setHealth(player.getMaxHealth());
            VoidPower.set(player, 120);
            player.teleportTo(level, sceneOrigin.getX() + 0.5, sceneOrigin.getY() + 0.05, sceneOrigin.getZ() + 2.8,
                Set.of(), 180.0f, 3.0f, false);
            spawnCuriosStageWave(level, sceneOrigin, 1);
            player.sendOverlayMessage(Component.literal("§c【深渊构筑】虹吸过量转魂盾 + 冥焰反震 + 空中重压 + 魂锚"));
        }
        // Stage 2: Void + Nihility Tactical Build (elapsed 320 = ~13.2s into recording)
        else if (sceneStage == 1 && elapsed >= 320) {
            sceneStage = 2;
            for (Mob m : level.getEntitiesOfClass(Mob.class, arena)) m.discard();
            CuriosCompat.equipShowcaseLoadout(player, "void_nihility");
            player.setHealth(player.getMaxHealth());
            VoidPower.set(player, 120);
            player.teleportTo(level, sceneOrigin.getX() + 0.5, sceneOrigin.getY() + 0.05, sceneOrigin.getZ() + 3.2,
                Set.of(), 180.0f, 3.0f, false);
            spawnCuriosStageWave(level, sceneOrigin, 2);
            player.sendOverlayMessage(Component.literal("§b【虚空·虚无构筑】哨兵偏折破甲 + 裂隙拉拽 + 归零薄膜 + 蚀影伏击"));
        } else if (elapsed >= 480) {
            activeScene = SceneMode.NONE;
        }
    }


    private static int startDuel(CommandSourceStack src, String idA, String idB) {
        if (!(src.getLevel() instanceof ServerLevel level)) return 0;
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        BlockPos origin = new BlockPos(0, 120, 0);
        // Keep arena chunks loaded so headless server ticks entities with zero players online!
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                boolean wall = Math.abs(dx) == 16 || Math.abs(dz) == 16;
                level.setBlockAndUpdate(origin.offset(dx, -1, dz), Blocks.STONE_BRICKS.defaultBlockState());
                for (int dy = 0; dy <= 10; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (wall) {
                        level.setBlockAndUpdate(p, Blocks.BARRIER.defaultBlockState());
                    } else if (!level.getBlockState(p).isAir()) {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        AABB arena = new AABB(origin.getX() - 28, origin.getY() - 6, origin.getZ() - 28,
            origin.getX() + 28, origin.getY() + 24, origin.getZ() + 28);
        for (Entity e : level.getEntitiesOfClass(Entity.class, arena, ent -> !(ent instanceof ServerPlayer))) {
            e.discard();
        }
        Mob mobA = spawnById(level, idA, origin.getX() - 3.5, origin.getY(), origin.getZ());
        Mob mobB = spawnById(level, idB, origin.getX() + 3.5, origin.getY(), origin.getZ());
        if (mobA == null || mobB == null) {
            TempleNihilityMod.LOGGER.error("[DUEL] Failed to spawn {} ({}) or {} ({})", idA, mobA != null, idB, mobB != null);
            return 0;
        }
        mobA.setPersistenceRequired();
        mobB.setPersistenceRequired();
        if (mobA instanceof net.minecraft.world.entity.monster.warden.Warden wA) {
            wA.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 12000L);
            wA.increaseAngerAt(mobB, 150, true);
            wA.setAttackTarget(mobB);
        }
        if (mobB instanceof net.minecraft.world.entity.monster.warden.Warden wB) {
            wB.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 12000L);
            wB.increaseAngerAt(mobA, 150, true);
            wB.setAttackTarget(mobA);
        }
        if (mobA instanceof NihilityCreature ncA) ncA.becomeHostileTo(mobB); else mobA.setTarget(mobB);
        if (mobB instanceof NihilityCreature ncB) ncB.becomeHostileTo(mobA); else mobB.setTarget(mobA);
        duelMobA = mobA.getUUID();
        duelMobB = mobB.getUUID();
        duelNameA = idA;
        duelNameB = idB;
        duelStartTick = level.getGameTime();
        TempleNihilityMod.LOGGER.info("[DUEL START] {} (HP={}/{}) vs {} (HP={}/{})",
            idA, Math.round(mobA.getHealth()), Math.round(mobA.getMaxHealth()),
            idB, Math.round(mobB.getHealth()), Math.round(mobB.getMaxHealth()));
        return 1;
    }

    private static Mob spawnById(ServerLevel level, String rawId, double x, double y, double z) {
        Identifier loc = Identifier.tryParse(rawId.contains(":") ? rawId : "minecraft:" + rawId);
        if (loc == null) return null;
        var opt = BuiltInRegistries.ENTITY_TYPE.getOptional(loc);
        if (opt.isEmpty()) return null;
        Entity e = opt.get().create(level, EntitySpawnReason.COMMAND);
        if (!(e instanceof Mob m)) return null;
        m.setPos(x, y, z);
        level.addFreshEntity(m);
        return m;
    }

    private static void tickDuel(ServerLevel level) {
        Entity ea = level.getEntity(duelMobA);
        Entity eb = level.getEntity(duelMobB);
        long elapsed = level.getGameTime() - duelStartTick;
        Mob ma = ea instanceof Mob m && m.isAlive() ? m : null;
        Mob mb = eb instanceof Mob m && m.isAlive() ? m : null;
        if (ma == null || mb == null || elapsed >= 1400L) {
            String winner = ma != null && mb == null ? duelNameA
                : (mb != null && ma == null ? duelNameB : "DRAW/TIMEOUT");
            String hpA = ma != null ? String.format("%.1f/%.0f", ma.getHealth(), ma.getMaxHealth()) : "DEAD";
            String hpB = mb != null ? String.format("%.1f/%.0f", mb.getHealth(), mb.getMaxHealth()) : "DEAD";
            TempleNihilityMod.LOGGER.info("[DUEL RESULT] {} vs {} -> WINNER={} in {}s | A={} | B={}",
                duelNameA, duelNameB, winner, String.format("%.1f", elapsed / 20.0), hpA, hpB);
            duelMobA = null;
            duelMobB = null;
            return;
        }
        for (Mob m : new Mob[]{ma, mb}) {
            if (Math.abs(m.getX()) > 15.0 || Math.abs(m.getZ()) > 15.0 || m.getY() < 119.5 || m.getY() > 130.0) {
                double cx = Math.max(-14.0, Math.min(14.0, m.getX()));
                double cz = Math.max(-14.0, Math.min(14.0, m.getZ()));
                m.setPos(cx, 120.2, cz);
                m.setDeltaMovement(0.0, 0.0, 0.0);
            }
        }
        if (elapsed % 10 == 0) {
            if (ma.getTarget() != mb) {
                if (ma instanceof NihilityCreature nc) nc.becomeHostileTo(mb); else ma.setTarget(mb);
            }
            if (mb.getTarget() != ma) {
                if (mb instanceof NihilityCreature nc) nc.becomeHostileTo(ma); else mb.setTarget(ma);
            }
            if (mb instanceof net.minecraft.world.entity.monster.warden.Warden w) {
                w.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 12000L);
                w.increaseAngerAt(ma, 150, false);
                if (w.getTarget() != ma) w.setAttackTarget(ma);
            }
            if (ma instanceof net.minecraft.world.entity.monster.warden.Warden w) {
                w.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 12000L);
                w.increaseAngerAt(mb, 150, false);
                if (w.getTarget() != mb) w.setAttackTarget(mb);
            }
        }
        if (elapsed > 0 && elapsed % 80 == 0) {
            TempleNihilityMod.LOGGER.info("[DUEL TICK {}s] {} HP={}/{} | {} HP={}/{} | dist={}",
                String.format("%.1f", elapsed / 20.0),
                duelNameA, Math.round(ma.getHealth()), Math.round(ma.getMaxHealth()),
                duelNameB, Math.round(mb.getHealth()), Math.round(mb.getMaxHealth()),
                String.format("%.1f", Math.sqrt(ma.distanceToSqr(mb))));
        }
    }

    /** Preserved compatibility hook called by NihilitySaint.tick() */
    public static void tickShowcaseDirector(ServerLevel level, NihilitySaint saint) {
        // Driven centrally by TempleCommand.levelTick(LevelTickEvent.Post)
    }
}
