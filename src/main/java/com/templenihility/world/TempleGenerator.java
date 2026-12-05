package com.templenihility.world;

import com.templenihility.TempleNihilityMod;
import com.templenihility.block.StasisAnchorBlock;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import com.templenihility.blockentity.NihilityVaultBlockEntity;
import com.templenihility.config.ModConfig;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModEntities;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Procedural multi-archetype structure generator for Temple of Nihility.
 * Generates 6 distinct landmarks (Shrine, Waystation, Crypt, Observatory, Temple, Complex)
 * with deterministic 4-way orientation, mirroring, architectural style variants,
 * weathering/overgrowth themes, dynamic wing modules, secret sub-crypts, and 6 loot tiers.
 */
public class TempleGenerator {
    public static final Identifier WILD_VAULT_LOOT = Identifier.fromNamespaceAndPath(
        TempleNihilityMod.MOD_ID, "chests/nihility_wild_vault");
    public static final ResourceKey<LootTable> SHRINE_CACHE_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_shrine"));
    public static final ResourceKey<LootTable> TEMPLE_SUPPLIES_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_temple_supplies"));
    public static final ResourceKey<LootTable> ARMORY_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_armory"));
    public static final ResourceKey<LootTable> ARCANE_STUDY_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_arcane_study"));
    public static final ResourceKey<LootTable> VAULT_STASH_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_vault_stash"));
    public static final ResourceKey<LootTable> COMPLEX_RELICS_LOOT = ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "chests/nihility_complex_relics"));

    public static void generateTemple(ServerLevelAccessor level, BlockPos pos, TempleType type) {
        generateTemple(level, pos, type, RandomSource.create(pos.asLong() ^ ((long) type.ordinal() << 48)));
    }

    public static void generateTemple(ServerLevelAccessor level, BlockPos pos, TempleType type, RandomSource random) {
        generateTemple(level, pos, type, random, null);
    }

    public static void generateTemple(ServerLevelAccessor level, BlockPos pos, TempleType type,
                                      RandomSource random, BoundingBox placementBounds) {
        long seed = pos.asLong() ^ ((long) type.ordinal() << 48);
        TempleVariationPolicy.Blueprint bp = TempleVariationPolicy.blueprintFor(seed, type);
        StructureFrame frame = new StructureFrame(level, pos, placementBounds, random, bp);

        switch (type) {
            case SHRINE -> generateShrine(frame);
            case WAYSTATION -> generateWaystation(frame);
            case CRYPT -> generateCrypt(frame);
            case OBSERVATORY -> generateObservatory(frame);
            case TEMPLE -> generateTempleStructure(frame);
            case TEMPLE_COMPLEX -> generateTempleComplex(frame);
        }
    }

    // ==================== 1. SHRINE (虚无祭坛祠 — 3 变体 + 50% 隐藏地窖) ====================
    private static void generateShrine(StructureFrame f) {
        int size = 4;
        int style = f.bp.styleVariant();
        f.clear(-6, 6, 1, 14, -8, 6);

        // Stepped plinth foundation
        for (int x = -size - 1; x <= size + 1; x++) {
            for (int z = -size - 1; z <= size + 1; z++) {
                boolean skipCorner = style == 1 && Math.abs(x) == size + 1 && Math.abs(z) == size + 1;
                if (skipCorner) continue;
                f.foundation(x, -1, z, 4);
                if (Math.abs(x) == size + 1 || Math.abs(z) == size + 1) {
                    f.put(x, 0, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
                }
            }
        }

        // Ceremonial floor
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                boolean outer = Math.abs(x) == size || Math.abs(z) == size;
                BlockState floor = outer
                    ? (((x + z) & 1) == 0 ? f.themedBrick(x, 0, z) : chiseled())
                    : (Math.abs(x) <= 1 && Math.abs(z) <= 1)
                        ? runeBricks()
                        : (((x + z) & 1) == 0 ? tiles() : stone());
                f.put(x, 0, z, floor);
            }
        }

        // South approach avenue
        for (int z = -7; z < -size; z++) {
            for (int x = -2; x <= 2; x++) {
                f.foundation(x, -1, z, 3);
                if (Math.abs(x) <= 1) {
                    f.put(x, 0, z, x == 0 ? runeBricks() : f.themedBrick(x, 0, z));
                } else if (z == -6) {
                    f.put(x, 0, z, chiseled());
                    f.put(x, 1, z, brickWall());
                    f.put(x, 2, z, ModBlocks.STILLNESS_LANTERN.get().defaultBlockState());
                }
            }
        }

        if (style == 0) {
            // Style 0: Four-Pillar Gothic Pavilion
            int[][] corners = {{-size, -size}, {size, -size}, {-size, size}, {size, size}};
            for (int[] c : corners) {
                for (int y = 1; y <= 6; y++) {
                    if (f.bp.isWeatheredGapAt(c[0], y, c[1]) && y >= 5) continue;
                    f.put(c[0], y, c[1], y == 1 || y == 6 ? chiseled() : pillar());
                }
                f.put(c[0], 7, c[1], f.accentTrim());
                f.put(c[0], 8, c[1], brickWall());
                f.put(c[0], 9, c[1], lamp());
            }
            for (int i = -size; i <= size; i++) {
                if (Math.abs(i) < size) {
                    f.put(i, 6, -size, f.themedBrick(i, 6, -size));
                    f.put(i, 6, size, f.themedBrick(i, 6, size));
                    f.put(-size, 6, i, f.themedBrick(-size, 6, i));
                    f.put(size, 6, i, f.themedBrick(size, 6, i));
                }
            }
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (Math.abs(x) == 3 || Math.abs(z) == 3) {
                        if (!f.bp.isWeatheredGapAt(x, 7, z)) {
                            f.put(x, 7, z, f.themedBrick(x, 7, z));
                        }
                    } else if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                        f.put(x, 8, z, glass());
                    }
                }
            }
            f.put(0, 9, 0, crystal());
            f.put(0, 10, 0, lamp());
            f.put(0, 11, 0, brickWall());
        } else if (style == 1) {
            // Style 1: Open Monolith Circle
            int[][] monoliths = {{-4, -2}, {-4, 2}, {4, -2}, {4, 2}, {-2, 4}, {2, 4}};
            for (int[] m : monoliths) {
                int h = 5 + ((Math.abs(m[0] + m[1]) % 2) * 2);
                for (int y = 1; y <= h; y++) {
                    if (f.bp.isWeatheredGapAt(m[0], y, m[1]) && y >= h - 1) continue;
                    f.put(m[0], y, m[1], y == 1 ? chiseled() : (y == h ? f.accentTrim() : pillar()));
                }
                f.put(m[0], h + 1, m[1], f.bp.theme() == TempleVariationPolicy.Theme.CRYSTAL_OVERGROWN ? crystal() : lamp());
            }
            for (int y = 1; y <= 7; y++) {
                f.put(0, y, 4, y <= 2 ? chiseled() : (y == 7 ? crystal() : pillar()));
            }
            f.put(0, 8, 4, lamp());
        } else {
            // Style 2: Terraced Spire Dais with Rear Wall Screen
            for (int x = -size; x <= size; x++) {
                for (int y = 1; y <= 5; y++) {
                    if (f.bp.isWeatheredGapAt(x, y, size) && y >= 4) continue;
                    boolean pillarCol = Math.abs(x) == size || Math.abs(x) == 2;
                    f.put(x, y, size, pillarCol ? pillar() : (y == 3 ? glass() : f.themedBrick(x, y, size)));
                }
                f.put(x, 6, size, f.accentTrim());
            }
            for (int s : new int[]{-size, size}) {
                for (int y = 1; y <= 4; y++) {
                    f.put(s, y, -size, y == 4 ? lamp() : pillar());
                }
                f.put(s, 1, 0, chiseled());
                f.put(s, 2, 0, ModBlocks.STILLNESS_LANTERN.get().defaultBlockState());
            }
            f.put(0, 6, 4, crystal());
            f.put(0, 7, 4, lamp());
        }

        // Pale alabaster cleavage accent framing the shrine dais corners
        BlockState shrineTrim = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        f.put(-2, 1, -2, shrineTrim);
        f.put(2, 1, -2, shrineTrim);
        // Central dais + altar
        f.put(0, 1, 0, altar());
        f.put(-1, 1, 0, f.stairs(Direction.EAST, Half.BOTTOM));
        f.put(1, 1, 0, f.stairs(Direction.WEST, Half.BOTTOM));
        f.put(0, 1, -1, f.stairs(Direction.SOUTH, Half.BOTTOM));
        f.put(0, 1, 1, f.stairs(Direction.NORTH, Half.BOTTOM));

        // Guaranteed multi-container loot (2 surface + optional 2 sub-crypt = 2-4 containers)
        f.chest(-2, 1, 2, Direction.SOUTH, SHRINE_CACHE_LOOT);
        f.barrel(2, 1, 2, Direction.UP, style == 2 ? ARMORY_LOOT : SHRINE_CACHE_LOOT);
        if (f.bp.hasSecretCrypt()) {
            carveSecretSubCrypt(f, 0, 3, SHRINE_CACHE_LOOT, ARCANE_STUDY_LOOT);
        }

        f.decorateThemeAccents(-size, size, 1, 5, -size, size);

        // Shrine guardians
        f.spawn(0, 1, -2, 10, ModEntities.NIHILITY_BELIEVER.get(), Math.max(70, ModConfig.BELIEVER_SPAWN_CHANCE.get()));
        f.spawn(-2, 1, 0, 10, ModEntities.NIHILITY_BELIEVER.get(), ModConfig.BELIEVER_SPAWN_CHANCE.get());
        f.spawn(2, 1, 0, 10, ModEntities.NIHILITY_FOLLOWER.get(), Math.max(40, ModConfig.FOLLOWER_SPAWN_CHANCE.get()));
    }

    // ==================== 2. WAYSTATION (守望哨塔 — 2~3 层塔楼 + 侧翼营地 + 55% 地下密室) ====================
    private static void generateWaystation(StructureFrame f) {
        int stories = f.bp.storyCount(); // 2 or 3
        int floorH = 4;
        int topY = stories * floorH;
        f.clear(-8, 8, 1, topY + 9, -8, 8);

        // Main tower plinth (-4..4) + side supply camp (5..7, -2..2)
        for (int x = -5; x <= 7; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean inTower = Math.abs(x) <= 4 && Math.abs(z) <= 4;
                boolean inCamp = x >= 5 && x <= 7 && Math.abs(z) <= 3;
                boolean skirt = Math.abs(x) == 5 && Math.abs(z) <= 5 || Math.abs(z) == 5 && Math.abs(x) <= 5;
                if (inTower || inCamp || skirt) {
                    f.foundation(x, -1, z, 4);
                }
                if (inTower) {
                    f.put(x, 0, z, (Math.abs(x) == 4 || Math.abs(z) == 4) ? f.themedBrick(x, 0, z) : tiles());
                } else if (inCamp) {
                    f.put(x, 0, z, ((x + z) & 1) == 0 ? stone() : f.themedBrick(x, 0, z));
                } else if (skirt) {
                    f.put(x, 0, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
                }
            }
        }

        // Build each tower story
        for (int s = 0; s < stories; s++) {
            int y0 = s * floorH;
            for (int y = y0 + 1; y <= y0 + floorH; y++) {
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        boolean perimeter = Math.abs(x) == 4 || Math.abs(z) == 4;
                        if (!perimeter) continue;
                        if (s == 0 && z == -4 && Math.abs(x) <= 1 && y <= 3) continue; // South entrance
                        if (s == 0 && x == 4 && z == 0 && y <= 2) continue; // Camp side doorway

                        boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
                        boolean slit = (y == y0 + 2 || y == y0 + 3) && (x == 0 || z == 0);
                        if (f.bp.isWeatheredGapAt(x, y, z) && !corner && y > 3) continue;

                        BlockState wall = corner ? pillar()
                            : (slit ? glass() : (y == y0 + floorH ? f.accentTrim() : f.themedBrick(x, y, z)));
                        f.put(x, y, z, wall);
                    }
                }
            }

            // Story ceiling / next floor
            int ceilY = y0 + floorH;
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (x == -3 && z == 3) continue; // Ladder shaft
                    f.put(x, ceilY, z, ((x + z) & 1) == 0 ? tiles() : f.themedBrick(x, ceilY, z));
                }
            }

            // Hanging lantern in center of each floor
            f.put(0, ceilY - 1, 0, hangingLantern());
        }

        // Ladder shaft climbing all stories to the roof
        for (int y = 1; y <= topY; y++) {
            f.ladder(-3, y, 3, Direction.SOUTH);
        }

        // Roof battlements + Void Beacon spire
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) == 4 || Math.abs(z) == 4) {
                    if (((x + z) & 1) == 0) {
                        f.put(x, topY + 1, z, f.themedBrick(x, topY + 1, z));
                    } else {
                        f.put(x, topY + 1, z, brickWall());
                    }
                }
            }
        }
        int[][] roofCorners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : roofCorners) {
            f.put(c[0], topY + 1, c[1], pillar());
            f.put(c[0], topY + 2, c[1], lamp());
        }
        f.put(0, topY + 1, 0, chiseled());
        f.put(0, topY + 2, 0, crystal());
        f.put(0, topY + 3, 0, lamp());
        f.put(0, topY + 4, 0, brickWall());

        // Ground floor furnishing + loot
        f.put(0, 1, 2, altar());
        f.chest(-2, 1, 2, Direction.SOUTH, TEMPLE_SUPPLIES_LOOT);
        f.barrel(2, 1, 2, Direction.UP, ARMORY_LOOT);

        // Side armory camp awning + loot
        for (int z = -2; z <= 2; z++) {
            f.put(7, 1, z, z == 0 ? chiseled() : brickWall());
            f.put(7, 2, z, brickWall());
            f.put(7, 3, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
            f.put(6, 3, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
            f.put(5, 3, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
        }
        f.put(6, 1, -2, Blocks.SMITHING_TABLE.defaultBlockState());
        f.put(6, 1, 2, Blocks.ANVIL.defaultBlockState());
        f.chest(6, 1, 0, Direction.WEST, ARMORY_LOOT);

        // Second floor furnishing + loot
        f.put(2, floorH + 1, -2, Blocks.BOOKSHELF.defaultBlockState());
        f.put(2, floorH + 2, -2, Blocks.BOOKSHELF.defaultBlockState());
        f.put(2, floorH + 1, -1, Blocks.LECTERN.defaultBlockState());
        f.chest(2, floorH + 1, 2, Direction.WEST, ARCANE_STUDY_LOOT);

        // Third floor (when storyCount == 3) watchman vault
        if (stories >= 3) {
            int y3 = floorH * 2 + 1;
            f.chest(2, y3, 0, Direction.WEST, VAULT_STASH_LOOT);
            f.barrel(-2, y3, -2, Direction.UP, TEMPLE_SUPPLIES_LOOT);
        }

        // Roof lookout cache
        f.barrel(2, topY + 1, 2, Direction.UP, SHRINE_CACHE_LOOT);

        // Optional secret sub-crypt under ground floor
        if (f.bp.hasSecretCrypt()) {
            carveSecretSubCrypt(f, 0, 0, ARMORY_LOOT, VAULT_STASH_LOOT);
        }

        f.decorateThemeAccents(-4, 4, 1, topY, -4, 4);

        // Rear smuggler alcove: the tower's rear wall remains a solid sightline break.
        for (int x = -3; x <= 0; x++) {
            for (int z = 4; z <= 7; z++) f.foundation(x, -1, z, 4);
        }
        carveChamber(f, -3, 0, 0, 4, 4, 7);
        f.put(-2, 1, 7, crackedBricks());
        f.put(-2, 2, 7, crackedBricks());
        f.chest(-1, 1, 5, Direction.WEST, TEMPLE_SUPPLIES_LOOT);

        // Garrison
        f.spawn(0, 1, -2, 12, ModEntities.NIHILITY_BELIEVER.get(), 75);
        f.spawn(5, 1, 0, 12, ModEntities.NIHILITY_FOLLOWER.get(), 70);
        f.spawn(0, floorH + 1, 0, 10, ModEntities.NIHILITY_FOLLOWER.get(), 65);
        f.spawn(0, topY + 1, -1, 10, ModEntities.NIHILITY_ENVOY.get(), 50);
    }

    // ==================== 3. CRYPT (虚空地窖 — 地表残垣 + 阶梯甬道 + 石棺主墓室 + 内殿宝库 + 暗门密室) ====================
    private static void generateCrypt(StructureFrame f) {
        f.clear(-6, 6, 1, 10, -7, 5);

        // Surface ruined gatehouse (-4..4, -4..2)
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 3; z++) {
                f.foundation(x, -1, z, 3);
                if (Math.abs(x) <= 4 && z >= -4 && z <= 2) {
                    f.put(x, 0, z, ((x + z) & 1) == 0 ? f.themedBrick(x, 0, z) : tiles());
                } else {
                    f.put(x, 0, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
                }
            }
        }
        // Ruined gatehouse arches
        for (int s : new int[]{-3, 3}) {
            for (int y = 1; y <= 5; y++) {
                f.put(s, y, -4, y == 5 ? f.accentTrim() : pillar());
                f.put(s, y, 2, y == 5 ? f.accentTrim() : pillar());
            }
            f.put(s, 6, -4, lamp());
            f.put(s, 6, 2, brickWall());
        }
        for (int x = -3; x <= 3; x++) {
            f.put(x, 5, -4, f.themedBrick(x, 5, -4));
            f.put(x, 5, 2, f.themedBrick(x, 5, 2));
        }
        f.put(0, 6, -4, crystal());
        f.barrel(-3, 1, -1, Direction.UP, SHRINE_CACHE_LOOT);

        // Descending stairwell from z=-2..3 down to y=-6
        for (int step = 0; step <= 6; step++) {
            int z = -2 + step;
            int floorY = -step;
            for (int x = -2; x <= 2; x++) {
                for (int y = floorY; y <= floorY + 4; y++) {
                    boolean sideWall = Math.abs(x) == 2;
                    boolean ceiling = y == floorY + 4;
                    if (sideWall || ceiling) {
                        f.put(x, y, z, f.themedBrick(x, y, z));
                    } else if (y == floorY) {
                        f.put(x, y, z, step == 0 ? tiles() : f.stairs(Direction.NORTH, Half.BOTTOM));
                    } else {
                        f.put(x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
                f.put(x, floorY - 1, z, stone());
            }
            if (step == 3) {
                f.put(-1, floorY + 3, z, hangingLantern());
                f.put(1, floorY + 3, z, hangingLantern());
            }
        }

        // Main Underground Sarcophagus Hall (x=-6..6, y=-7..-1, z=3..11)
        carveChamber(f, -6, 6, -7, -1, 3, 11);
        // Re-open the stairwell doorway at z=3 so passage from stairwell to hall is 100% clear
        for (int x = -1; x <= 1; x++) {
            for (int y = -6; y <= -3; y++) {
                f.put(x, y, 3, Blocks.AIR.defaultBlockState());
            }
        }

        // Pillars & alcoves in Sarcophagus Hall
        for (int z : new int[]{5, 9}) {
            for (int x : new int[]{-4, 4}) {
                for (int y = -6; y <= -2; y++) {
                    f.put(x, y, z, y == -6 ? chiseled() : pillar());
                }
            }
        }
        // Central Ritual Sarcophagus
        for (int x = -1; x <= 1; x++) {
            for (int z = 6; z <= 8; z++) {
                f.put(x, -6, z, runeBricks());
            }
        }
        f.put(0, -6, 7, altar());
        f.put(0, -2, 7, hangingLantern());
        f.put(-3, -2, 7, hangingLantern());
        f.put(3, -2, 7, hangingLantern());

        // Sarcophagus Hall side caches
        f.chest(-5, -6, 7, Direction.EAST, ARMORY_LOOT);
        f.chest(5, -6, 7, Direction.WEST, ARCANE_STUDY_LOOT);

        // Inner Relic Vault behind Sarcophagus Hall (x=-4..4, y=-7..-2, z=11..16)
        carveChamber(f, -4, 4, -7, -2, 11, 16);
        // Archway connecting Hall -> Inner Vault at z=11
        for (int x = -1; x <= 1; x++) {
            for (int y = -6; y <= -4; y++) {
                f.put(x, y, 11, Blocks.AIR.defaultBlockState());
            }
        }
        f.put(0, -3, 14, hangingLantern());
        f.put(0, -6, 15, crystal());
        f.chest(-2, -6, 14, Direction.SOUTH, VAULT_STASH_LOOT);
        f.chest(2, -6, 14, Direction.SOUTH, COMPLEX_RELICS_LOOT);

        // Hidden Secret Room behind cracked bricks on the west wall (x=-10..-6, y=-7..-3, z=5..9)
        carveChamber(f, -10, -6, -7, -3, 5, 9);
        f.put(-6, -6, 7, crackedBricks());
        f.put(-6, -5, 7, crackedBricks());
        f.put(-8, -4, 7, hangingLantern());
        f.chest(-9, -6, 7, Direction.EAST, VAULT_STASH_LOOT);

        // Parallel eastern bypass, isolated from the sarcophagus and inner vault.
        carveChamber(f, 6, 9, -7, -3, -1, 15);
        for (int y = -6; y <= 1; y++) {
            f.put(8, y, 0, bricks());
            f.put(7, y, 0, Blocks.AIR.defaultBlockState());
            f.ladder(7, y, 0, Direction.WEST);
        }
        f.put(7, 2, 0, Blocks.AIR.defaultBlockState());
        f.put(7, 0, 0, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState()
            .setValue(TrapDoorBlock.HALF, Half.TOP));
        f.put(6, -6, 10, crackedBricks());
        f.put(6, -5, 10, crackedBricks());
        f.chest(7, -6, 7, Direction.EAST, ARCANE_STUDY_LOOT);
        f.barrel(8, -6, 13, Direction.UP, TEMPLE_SUPPLIES_LOOT);
        f.wildVault(0, -6, 14);

        // Crypt guardians
        f.spawn(0, 1, -2, 10, ModEntities.NIHILITY_BELIEVER.get(), 75);
        f.spawn(-2, -6, 6, 12, ModEntities.NIHILITY_FOLLOWER.get(), 80);
        Mob boss = f.spawnBoss(0, -6, 13, 10, ModEntities.NIHILITY_ENVOY.get());
        f.bindAllVaults(boss, ModEntities.NIHILITY_ENVOY.get().getDescriptionId(), f.map(0, -6, 13));
    }

    // ==================== 4. OBSERVATORY (星盘观星台 — 圆形台阶基座 + 浮空星环 + 典籍秘龛 + 65% 地窖) ====================
    private static void generateObservatory(StructureFrame f) {
        int r = 7;
        f.clear(-9, 9, 1, 18, -9, 9);

        // Circular stepped dais
        for (int x = -r - 1; x <= r + 1; x++) {
            for (int z = -r - 1; z <= r + 1; z++) {
                double d = Math.hypot(x, z);
                if (d > r + 1.2) continue;
                f.foundation(x, -1, z, 4);
                if (d > r) {
                    f.put(x, 0, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
                } else if (d <= 2.4) {
                    f.put(x, 0, z, runeBricks());
                } else if (d <= 5.2) {
                    f.put(x, 0, z, ((x + z) & 1) == 0 ? tiles() : stone());
                } else {
                    f.put(x, 0, z, f.themedBrick(x, 0, z));
                }
            }
        }

        // Raised inner astrolabe podium (y=1)
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                f.put(x, 1, z, Math.abs(x) <= 1 && Math.abs(z) <= 1 ? runeBricks() : chiseled());
            }
        }
        f.put(0, 2, 0, ModBlocks.STILLNESS_OBELISK.get().defaultBlockState());

        // Outer pylons (4 cardinal or 8 octagonal depending on style)
        int[][] pylons = f.bp.styleVariant() == 0
            ? new int[][]{{-6, 0}, {6, 0}, {0, -6}, {0, 6}}
            : new int[][]{{-6, 0}, {6, 0}, {0, -6}, {0, 6}, {-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] p : pylons) {
            boolean cardinal = p[0] == 0 || p[1] == 0;
            int h = cardinal ? 8 : 6;
            for (int y = 1; y <= h; y++) {
                if (f.bp.isWeatheredGapAt(p[0], y, p[1]) && y >= h - 1) continue;
                f.put(p[0], y, p[1], y == 1 ? chiseled() : (y == h ? f.accentTrim() : pillar()));
            }
            f.put(p[0], h + 1, p[1], cardinal ? crystal() : lamp());
            if (cardinal) {
                f.put(p[0], h + 2, p[1], lamp());
            }
        }

        // Floating equatorial astrolabe ring at y=10 (radius ~5)
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d >= 4.4 && d <= 5.5) {
                    BlockState ringBlock = (Math.abs(x) == 5 || Math.abs(z) == 5)
                        ? f.accentTrim()
                        : (((x + z) & 1) == 0 ? glass() : f.themedBrick(x, 10, z));
                    f.put(x, 10, z, ringBlock);
                }
            }
        }
        // Suspended active Void Stasis Anchor + pale alabaster cleavage brackets beneath the astrolabe ring
        BlockState obsAnchor = ModBlocks.STASIS_ANCHOR.get()
            .defaultBlockState()
            .setValue(StasisAnchorBlock.ACTIVE, true);
        BlockState quartzBracket = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        f.put(0, 7, 0, obsAnchor);
        f.put(-1, 7, 0, quartzBracket);
        f.put(1, 7, 0, quartzBracket);
        f.put(0, 7, -1, quartzBracket);
        f.put(0, 7, 1, quartzBracket);
        // Floating tilted crystal orrery core at y=10..14
        f.put(0, 10, 0, crystal());
        f.put(0, 11, 0, lamp());
        f.put(0, 12, 0, crystal());
        f.put(-2, 11, 0, glass());
        f.put(2, 11, 0, glass());
        f.put(0, 11, -2, glass());
        f.put(0, 11, 2, glass());

        // Scholar study alcoves (west & east)
        for (int side : new int[]{-1, 1}) {
            int ax = side * 4;
            f.put(ax, 1, -2, Blocks.BOOKSHELF.defaultBlockState());
            f.put(ax, 2, -2, Blocks.BOOKSHELF.defaultBlockState());
            f.put(ax, 1, 2, Blocks.BOOKSHELF.defaultBlockState());
            f.put(ax, 2, 2, Blocks.BOOKSHELF.defaultBlockState());
            f.put(ax, 1, 0, Blocks.LECTERN.defaultBlockState());
        }

        // Rich Observatory Loot (4 surface + optional 2 sub-crypt = 4-6 containers)
        f.chest(-4, 1, -1, Direction.EAST, ARCANE_STUDY_LOOT);
        f.chest(4, 1, -1, Direction.WEST, ARCANE_STUDY_LOOT);
        f.barrel(-4, 1, 1, Direction.UP, TEMPLE_SUPPLIES_LOOT);
        f.chest(0, 1, 5, Direction.NORTH, VAULT_STASH_LOOT);

        if (f.bp.hasSecretCrypt()) {
            carveSecretSubCrypt(f, 0, -4, ARCANE_STUDY_LOOT, VAULT_STASH_LOOT);
        }

        f.decorateThemeAccents(-6, 6, 1, 8, -6, 6);

        // Exterior mezzanine galleries: opaque screens separate ladders/caches from the boss.
        for (int side : new int[]{-1, 1}) {
            carveChamber(f, side < 0 ? -9 : 6, side < 0 ? -6 : 9, 4, 8, -5, 5);
            for (int z = -5; z <= 5; z++) {
                for (int y = 1; y <= 7; y++) f.put(side * 6, y, z, stillnessObsidian());
            }
            for (int x = 7; x <= 9; x++) {
                for (int z = -5; z <= -3; z++) {
                    f.foundation(side * x, -1, z, 4);
                    f.put(side * x, 0, z, bricks());
                }
            }
            for (int y = 1; y <= 5; y++) {
                f.put(side * 9, y, -4, bricks());
                f.put(side * 8, y, -4, Blocks.AIR.defaultBlockState());
                f.ladder(side * 8, y, -4, side < 0 ? Direction.EAST : Direction.WEST);
            }
            f.put(side * 6, 5, 2, crackedBricks());
            f.put(side * 6, 6, 2, crackedBricks());
            f.chest(side * 7, 5, 3, side < 0 ? Direction.WEST : Direction.EAST, ARCANE_STUDY_LOOT);
        }
        f.wildVault(0, 2, 1);

        // Observatory guardians
        f.spawn(-3, 1, 3, 12, ModEntities.NIHILITY_FOLLOWER.get(), 75);
        f.spawn(3, 1, 3, 12, ModEntities.NIHILITY_ENVOY.get(), 70);
        Mob boss = f.spawnBoss(0, 1, -3, 10, ModEntities.NIHILITY_GRAND_ENVOY.get());
        f.bindAllVaults(boss, ModEntities.NIHILITY_GRAND_ENVOY.get().getDescriptionId(), f.map(0, 1, -3));
    }

    // ==================== 5. TEMPLE / SANCTUM (虚无圣殿 — 旋转/镜像 + 4 主题 + 动态左右翼功能室 + 65% 地窖) ====================
    private static void generateTempleStructure(StructureFrame f) {
        int size = TempleLayoutPolicy.RADIUS; // 8
        f.clear(-size - 2, size + 2, 1, 18, -size - 4, size + 2);

        // Stepped plinth foundation & floor
        for (int x = -size - 1; x <= size + 1; x++) {
            for (int z = -size - 1; z <= size + 1; z++) {
                f.foundation(x, -1, z, 4);
                if (Math.abs(x) > size || Math.abs(z) > size) {
                    f.put(x, 0, z, slab(ModBlocks.NIHILITY_BRICK_SLAB.get()));
                } else {
                    TempleLayoutPolicy.FloorZone zone = TempleLayoutPolicy.floorZone(x, z);
                    BlockState floor = switch (zone) {
                        case AISLE -> (Math.abs(x) == 0 ? runeBricks() : tiles());
                        case RITUAL_HALL -> ((x + z) & 1) == 0 ? runeBricks() : tiles();
                        case TRADE_WING, ARCHIVE_WING -> ((x + z) & 1) == 0 ? chiseled() : tiles();
                        case PERIMETER -> f.themedBrick(x, 0, z);
                    };
                    f.put(x, 0, z, floor);
                }
            }
        }

        // Perimeter Gothic cathedral walls (y=1..7)
        for (int y = 1; y <= 7; y++) {
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    if (Math.abs(x) != size && Math.abs(z) != size) continue;
                    if (TempleLayoutPolicy.isEntranceOpening(x, z, y)) continue;
                    boolean corner = Math.abs(x) == size && Math.abs(z) == size;
                    boolean buttress = (Math.abs(x) == size && (z == -4 || z == 0 || z == 4))
                        || (Math.abs(z) == size && (x == -4 || x == 0 || x == 4));
                    boolean lancet = (y >= 2 && y <= 5) && (
                        (Math.abs(x) == size && (z == -6 || z == -2 || z == 2 || z == 6))
                            || (z == size && (x == -6 || x == -2 || x == 2 || x == 6))
                            || (z == -size && (x == -6 || x == 6)));
                    if (f.bp.isWeatheredGapAt(x, y, z) && !corner && y >= 5) continue;

                    BlockState wall;
                    if (corner) wall = y == 7 ? f.accentTrim() : pillar();
                    else if (buttress) wall = y == 1 || y == 7 ? chiseled() : pillar();
                    else if (lancet) wall = glass();
                    else wall = y == 7 ? f.accentTrim() : f.themedBrick(x, y, z);
                    f.put(x, y, z, wall);
                }
            }
        }

        // Entrance portal frame
        for (int y = 1; y <= 5; y++) {
            f.put(-2, y, -size, y == 5 ? f.accentTrim() : pillar());
            f.put(2, y, -size, y == 5 ? f.accentTrim() : pillar());
        }
        for (int x = -2; x <= 2; x++) {
            f.put(x, 4, -size, chiseled());
            f.put(x, 5, -size, f.accentTrim());
        }
        f.put(0, 6, -size, crystal());
        f.put(0, 7, -size, lamp());

        // Internal partition walls (respecting TempleLayoutPolicy)
        for (int y = 1; y <= 3; y++) {
            for (int x = -7; x <= 7; x++) {
                for (int z = -7; z <= 7; z++) {
                    if (TempleLayoutPolicy.isInternalWall(x, z, y)) {
                        f.put(x, y, z, y == 2 ? glass() : f.themedBrick(x, y, z));
                    }
                }
            }
        }

        // Sanctum cloisters: two-block-wide side corridors behind solid stillness screens.
        for (int side : new int[]{-1, 1}) {
            f.clear(side < 0 ? -7 : 6, side < 0 ? -6 : 7, 1, 3, -7, 7);
            for (int z = -7; z <= 7; z++) {
                for (int y = 1; y <= 4; y++) f.put(side * 5, y, z, stillnessObsidian());
                for (int x = 6; x <= 7; x++) f.put(side * x, 4, z, bricks());
            }
            for (int y = 1; y <= 2; y++) {
                f.put(side * 6, y, -size, Blocks.AIR.defaultBlockState());
                f.put(side * 6, y, size, crackedBricks());
            }
            f.chest(side * 7, 1, 6, side < 0 ? Direction.EAST : Direction.WEST, VAULT_STASH_LOOT);
        }

        // Vaulted stepped roof + central lantern spire
        for (int step = 0; step <= 4; step++) {
            int y = 8 + step;
            int r = size - step;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.abs(x) == r || Math.abs(z) == r) {
                        if (f.bp.isWeatheredGapAt(x, y, z) && step >= 2) continue;
                        f.put(x, y, z, step == 4 ? f.accentTrim() : f.themedBrick(x, y, z));
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                f.put(x, 12, z, (Math.abs(x) <= 1 && Math.abs(z) <= 1) ? glass() : tiles());
            }
        }
        f.put(0, 13, 0, crystal());
        f.put(0, 14, 0, lamp());
        f.put(0, 15, 0, brickWall());

        // Corner roof pinnacles
        for (int sx : new int[]{-size, size}) {
            for (int sz : new int[]{-size, size}) {
                f.put(sx, 8, sz, pillar());
                f.put(sx, 9, sz, lamp());
                f.put(sx, 10, sz, brickWall());
            }
        }

        // Hanging nave lanterns
        f.put(0, 7, -4, hangingLantern());
        f.put(0, 7, 0, hangingLantern());
        f.put(0, 7, 5, hangingLantern());

        // Dynamic Left & Right Side Wing Modules (strictly inside x = ±7, z = -3..1!)
        furnishTempleWing(f, -1, f.bp.westModule());
        furnishTempleWing(f, 1, f.bp.eastModule());

        // Sanctum obelisk, boss-bound vaults, and rear offering chests.
        f.put(0, 1, 5, ModBlocks.STILLNESS_OBELISK.get().defaultBlockState());
        f.wildVault(-1, 1, 5);
        f.wildVault(1, 1, 5);
        for (int x = -2; x <= 2; x++) {
            f.put(x, 1, 7, Math.abs(x) == 2 ? pillar() : chiseled());
        }
        f.put(0, 2, 7, crystal());
        f.chest(-3, 1, 7, Direction.NORTH, TEMPLE_SUPPLIES_LOOT);
        f.chest(3, 1, 7, Direction.NORTH, VAULT_STASH_LOOT);

        // Optional secret sub-crypt beneath Ritual Hall (trapdoor at (2, 0, 7) -> wait, (2,1,7) has pillar! Put trapdoor at (0,0,3)!)
        if (f.bp.hasSecretCrypt()) {
            carveSecretSubCrypt(f, 0, 3, VAULT_STASH_LOOT, COMPLEX_RELICS_LOOT);
        }

        f.decorateThemeAccents(-size, size, 1, 7, -size, size);
        applySpatialCleavageCorner(f, size, -size, 4);

        // Temple residents & defenders
        f.spawn(-4, 1, -1, 14, ModEntities.NIHILITY_BELIEVER.get(), Math.max(75, ModConfig.BELIEVER_SPAWN_CHANCE.get()));
        f.spawn(4, 1, -1, 14, ModEntities.NIHILITY_FOLLOWER.get(), Math.max(70, ModConfig.FOLLOWER_SPAWN_CHANCE.get()));
        f.spawn(0, 1, 0, 14, ModEntities.NIHILITY_FOLLOWER.get(), ModConfig.FOLLOWER_SPAWN_CHANCE.get());
        f.spawn(-2, 1, 5, 14, ModEntities.NIHILITY_ENVOY.get(), Math.max(60, ModConfig.ENVOY_SPAWN_CHANCE.get()));
        Mob boss = f.spawnBoss(0, 1, 4, 10, ModEntities.NIHILITY_GRAND_ENVOY.get());
        f.bindAllVaults(boss, ModEntities.NIHILITY_GRAND_ENVOY.get().getDescriptionId(), f.map(0, 1, 4));
    }

    private static void furnishTempleWing(StructureFrame f, int side, TempleVariationPolicy.SideModule module) {
        int wallX = side * 7;
        int innerX = side * 6;
        Direction towardCenter = side < 0 ? Direction.EAST : Direction.WEST;
        f.put(innerX, 4, -1, hangingLantern());

        switch (module) {
            case ARCHIVE_LIBRARY -> {
                f.put(wallX, 1, -3, Blocks.BOOKSHELF.defaultBlockState());
                f.put(wallX, 2, -3, Blocks.BOOKSHELF.defaultBlockState());
                f.put(wallX, 1, 1, Blocks.BOOKSHELF.defaultBlockState());
                f.put(wallX, 2, 1, Blocks.BOOKSHELF.defaultBlockState());
                f.put(wallX, 1, -1, Blocks.LECTERN.defaultBlockState());
                f.chest(wallX, 1, -2, towardCenter, ARCANE_STUDY_LOOT);
                f.barrel(wallX, 1, 0, Direction.UP, TEMPLE_SUPPLIES_LOOT);
            }
            case ARMORY_RACK -> {
                f.put(wallX, 1, -3, Blocks.SMITHING_TABLE.defaultBlockState());
                f.put(wallX, 1, 1, Blocks.ANVIL.defaultBlockState());
                f.put(wallX, 1, -1, chiseled());
                f.put(wallX, 2, -1, lamp());
                f.chest(wallX, 1, -2, towardCenter, ARMORY_LOOT);
                f.chest(wallX, 1, 0, towardCenter, ARMORY_LOOT);
            }
            case RELIQUARY_SHRINE -> {
                f.put(wallX, 1, -3, pillar());
                f.put(wallX, 2, -3, crystal());
                f.put(wallX, 1, 1, pillar());
                f.put(wallX, 2, 1, crystal());
                f.put(wallX, 1, -1, altar());
                f.chest(wallX, 1, -2, towardCenter, TEMPLE_SUPPLIES_LOOT);
                f.chest(wallX, 1, 0, towardCenter, VAULT_STASH_LOOT);
            }
            case VAULT_DEPOT -> {
                f.put(wallX, 1, -3, ModBlocks.CHAOS_PRISM_BLOCK.get().defaultBlockState());
                f.put(wallX, 1, 1, stillnessObsidian());
                f.put(wallX, 1, -1, chiseled());
                f.put(wallX, 2, -1, crystal());
                f.chest(wallX, 1, -2, towardCenter, VAULT_STASH_LOOT);
                f.barrel(wallX, 1, 0, Direction.UP, TEMPLE_SUPPLIES_LOOT);
            }
        }
    }

    // ==================== 6. TEMPLE COMPLEX (虚无圣殿群 — 4 大殿 + 中央地库 + 12 战利品容器) ====================
    private static void generateTempleComplex(StructureFrame f) {
        int radius = TempleComplexLayoutPolicy.RADIUS; // 15
        f.clear(-radius - 1, radius + 1, 1, 22, -radius - 1, radius + 1);

        // Floor & foundation across all zones
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                TempleComplexLayoutPolicy.Zone zone = TempleComplexLayoutPolicy.zone(x, z);
                if (zone == TempleComplexLayoutPolicy.Zone.NONE) continue;
                f.foundation(x, -1, z, 5);
                BlockState floor = switch (zone) {
                    case SANCTUM -> ((x + z) & 1) == 0 ? runeBricks() : tiles();
                    case VAULT_WING -> ((x + z) & 1) == 0 ? chiseled() : tiles();
                    case ENERGY_WING -> ((x + z) & 1) == 0 ? tiles() : stone();
                    case CHALLENGE_COURT -> Math.abs(x) <= 2 && z >= 9 && z <= 13 ? runeBricks() : f.themedBrick(x, 0, z);
                    case CONNECTOR -> (x == 0 || z == 0) ? runeBricks() : f.themedBrick(x, 0, z);
                    default -> stone();
                };
                f.put(x, 0, z, floor);
            }
        }

        // Room perimeter walls
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                TempleComplexLayoutPolicy.Zone zone = TempleComplexLayoutPolicy.zone(x, z);
                if (zone == TempleComplexLayoutPolicy.Zone.NONE || zone == TempleComplexLayoutPolicy.Zone.CONNECTOR) continue;
                if (!TempleComplexLayoutPolicy.isRoomEdge(zone, x, z)) continue;

                boolean door = TempleComplexLayoutPolicy.isDoor(zone, x, z);
                int wallH = zone == TempleComplexLayoutPolicy.Zone.SANCTUM ? 9
                    : (zone == TempleComplexLayoutPolicy.Zone.CHALLENGE_COURT ? 7 : 6);

                for (int y = 1; y <= wallH; y++) {
                    if (door && y <= 3) continue;
                    boolean corner = isComplexRoomCorner(zone, x, z);
                    boolean window = !door && !corner && (y >= 2 && y <= wallH - 2) && (((x + z) & 1) == 0);
                    if (f.bp.isWeatheredGapAt(x, y, z) && !corner && y >= wallH - 1) continue;

                    BlockState wall = corner ? pillar()
                        : (y == wallH ? f.accentTrim() : (window ? glass() : f.themedBrick(x, y, z)));
                    f.put(x, y, z, wall);
                }
            }
        }

        // Roofs for Sanctum, Vault Wing, Energy Wing, Challenge Court
        buildComplexRoof(f, -4, 4, -4, 4, 10, true);
        buildComplexRoof(f, -14, -6, -4, 4, 7, false);
        buildComplexRoof(f, 6, 14, -4, 4, 7, false);
        buildComplexRoof(f, -4, 4, 7, 15, 8, false);

        // Flanking stealth galleries and enclosed clerestory catwalks bypass the sanctum.
        for (int side : new int[]{-1, 1}) {
            int minX = side < 0 ? -15 : 11;
            int maxX = side < 0 ? -11 : 15;
            for (int x = minX; x <= maxX; x++) {
                for (int z = -6; z <= 6; z++) f.foundation(x, -1, z, 5);
            }
            carveChamber(f, minX, maxX, 0, 5, -6, 6);
            carveChamber(f, minX, maxX, 6, 10, -6, 6);
            for (int z = -5; z <= 5; z++) {
                for (int y = 1; y <= 4; y++) f.put(side * 11, y, z, stillnessObsidian());
            }
            for (int y = 1; y <= 2; y++) {
                f.put(side * 13, y, -6, Blocks.AIR.defaultBlockState());
                f.put(side * 13, y, 6, crackedBricks());
            }
            for (int y = 1; y <= 7; y++) {
                f.put(side * 14, y, -5, Blocks.AIR.defaultBlockState());
                f.ladder(side * 14, y, -5, side < 0 ? Direction.EAST : Direction.WEST);
            }
            f.chest(side * 13, 7, 4, Direction.SOUTH, COMPLEX_RELICS_LOOT);
        }

        // Grand Sanctum sheared monolith spire & mid-air frozen Void fragments
        f.put(0, 11, 0, chiseled());
        f.put(0, 12, 0, stillnessObsidian());
        // Clean 2-block spatial shear gap (y=13..14) isolating the upper monolith
        f.put(0, 13, 0, Blocks.AIR.defaultBlockState());
        f.put(0, 14, 0, Blocks.AIR.defaultBlockState());
        f.put(0, 15, 0, ModBlocks.VOID_RIFT_STONE.get().defaultBlockState());
        f.put(0, 16, 0, stillnessObsidian());
        f.put(0, 17, 0, crystal());
        f.put(0, 18, 0, brickWall());
        f.put(0, 19, 0, ModBlocks.STILLNESS_LANTERN.get().defaultBlockState());
        // Asymmetrically suspended stone fragments frozen around the shear plane
        f.put(-2, 13, 0, crackedBricks());
        f.put(2, 14, 0, stillnessObsidian());
        f.put(0, 15, -2, bricks());
        f.put(0, 13, 2, stone());
        f.put(-2, 16, -2, glass());
        f.put(2, 16, -2, glass());
        f.put(-2, 16, 2, glass());
        f.put(2, 16, 2, glass());

        // South approach braziers
        for (int z = -14; z <= -6; z += 4) {
            f.put(-2, 1, z, chiseled());
            f.put(-2, 2, z, ModBlocks.STILLNESS_LANTERN.get().defaultBlockState());
            f.put(2, 1, z, chiseled());
            f.put(2, 2, z, ModBlocks.STILLNESS_LANTERN.get().defaultBlockState());
        }

        // Central obelisk and two Saint-bound wild vaults.
        f.put(0, 1, 0, ModBlocks.STILLNESS_OBELISK.get().defaultBlockState());
        f.wildVault(-1, 1, 1);
        f.wildVault(1, 1, 1);
        f.put(0, 9, 0, hangingLantern());
        f.chest(-3, 1, 3, Direction.NORTH, ARCANE_STUDY_LOOT);
        f.chest(3, 1, 3, Direction.NORTH, TEMPLE_SUPPLIES_LOOT);

        // West treasury: ordinary perimeter loot is reachable through the screened gallery.
        f.put(-10, 1, 0, ModBlocks.CHAOS_PRISM_BLOCK.get().defaultBlockState());
        f.put(-10, 2, 0, crystal());
        f.put(-10, 6, 0, hangingLantern());
        f.chest(-13, 1, -2, Direction.EAST, VAULT_STASH_LOOT);
        f.chest(-13, 1, 2, Direction.EAST, VAULT_STASH_LOOT);
        f.barrel(-13, 1, 0, Direction.UP, ARMORY_LOOT);

        // East Energy Wing (Energy Prism + Transport Core + Energy Cell + 2 containers)
        f.put(9, 1, 0, ModBlocks.NIHILITY_ENERGY_PRISM.get().defaultBlockState());
        f.put(10, 1, 0, ModBlocks.NIHILITY_TRANSPORT_CORE.get().defaultBlockState());
        f.put(10, 1, 1, ModBlocks.NIHILITY_ENERGY_CELL.get().defaultBlockState());
        f.put(10, 6, 0, hangingLantern());
        f.chest(13, 1, -2, Direction.WEST, ARCANE_STUDY_LOOT);
        f.barrel(13, 1, 2, Direction.UP, TEMPLE_SUPPLIES_LOOT);

        // North Challenge Court (Throne Victory Hoard — 3 high-tier containers)
        f.put(0, 1, 14, chiseled());
        f.put(0, 2, 14, crystal());
        f.put(0, 7, 11, hangingLantern());
        f.chest(-2, 1, 14, Direction.SOUTH, COMPLEX_RELICS_LOOT);
        f.chest(2, 1, 14, Direction.SOUTH, COMPLEX_RELICS_LOOT);
        f.barrel(0, 1, 13, Direction.UP, ARMORY_LOOT);

        // Guaranteed Sub-Sanctum Treasury beneath Central Sanctum (2 elite chests -> 12 total!)
        carveSecretSubCrypt(f, 0, -2, VAULT_STASH_LOOT, COMPLEX_RELICS_LOOT);

        f.decorateThemeAccents(-14, 14, 1, 8, -14, 14);
        applySpatialCleavageCorner(f, 14, -4, 4);

        // Complex guardians (full tiered roster!)
        f.spawn(-2, 1, -8, 16, ModEntities.NIHILITY_BELIEVER.get(), 80);
        f.spawn(2, 1, -8, 16, ModEntities.NIHILITY_FOLLOWER.get(), 80);
        f.spawn(-9, 1, 2, 14, ModEntities.NIHILITY_ENVOY.get(), 75);
        f.spawn(9, 1, -2, 14, ModEntities.NIHILITY_ENVOY.get(), 75);
        Mob boss = f.spawnBoss(0, 1, 2, 12, ModEntities.NIHILITY_SAINT.get());
        f.bindAllVaults(boss, ModEntities.NIHILITY_SAINT.get().getDescriptionId(), f.map(0, 1, 2));
    }

    private static boolean isComplexRoomCorner(TempleComplexLayoutPolicy.Zone zone, int x, int z) {
        return switch (zone) {
            case SANCTUM -> Math.abs(x) == 4 && Math.abs(z) == 4;
            case VAULT_WING -> (x == -14 || x == -6) && Math.abs(z) == 4;
            case ENERGY_WING -> (x == 6 || x == 14) && Math.abs(z) == 4;
            case CHALLENGE_COURT -> Math.abs(x) == 4 && (z == 7 || z == 15);
            default -> false;
        };
    }

    /**
     * Carves a razor-clean oblique spatial-cleavage corner out of the upper outer roof/wall,
     * suspends cleaved stone/basalt debris permanently mid-air, and embeds an active Stasis Anchor
     * so approaching players awaken a 3D Refractive Spatial Distortion Dome around the cleaved corner.
     */
    private static void applySpatialCleavageCorner(StructureFrame f, int cornerX, int cornerZ, int cutBaseY) {
        BlockState shearAlabaster = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState shearDiorite = Blocks.POLISHED_DIORITE.defaultBlockState();
        for (int lx = cornerX - TempleCleavagePolicy.CUT_SPAN - 1; lx <= cornerX + 1; lx++) {
            for (int lz = cornerZ - 1; lz <= cornerZ + TempleCleavagePolicy.CUT_SPAN + 1; lz++) {
                for (int ly = cutBaseY; ly <= cutBaseY + TempleCleavagePolicy.CUT_MAX_HEIGHT_OFFSET; ly++) {
                    if (TempleCleavagePolicy.isWithinCleavageCut(lx, ly, lz, cornerX, cornerZ, cutBaseY)) {
                        f.put(lx, ly, lz, Blocks.AIR.defaultBlockState());
                    } else if (TempleCleavagePolicy.isOnCleavageRim(lx, ly, lz, cornerX, cornerZ, cutBaseY)) {
                        BlockPos worldPos = f.map(lx, ly, lz);
                        if (isInside(f.bounds, worldPos) && !f.level.getBlockState(worldPos).isAir()) {
                            // Surgical pale-alabaster cross-section exposing the oblique spatial cut against dark masonry
                            f.put(lx, ly, lz, ((lx + ly + lz) & 1) == 0 ? shearAlabaster : shearDiorite);
                        }
                    }
                }
            }
        }
        int[] anchor = TempleCleavagePolicy.anchorLocalPos(cornerX, cornerZ, cutBaseY);
        BlockState activeAnchor = ModBlocks.STASIS_ANCHOR.get()
            .defaultBlockState()
            .setValue(StasisAnchorBlock.ACTIVE, true);
        f.put(anchor[0], anchor[1], anchor[2], activeAnchor);
        if (f.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            BlockPos worldAnchor = f.map(anchor[0], anchor[1], anchor[2]);
            if (isInside(f.bounds, worldAnchor)) {
                VoidStasisManager.registerAnchor(serverLevel, worldAnchor, VoidStasisPolicy.ANCHOR_RADIUS);
            }
        }
        BlockState shearedBrick = ModBlocks.CRACKED_NIHILITY_BRICKS.get().defaultBlockState();
        BlockState darkSlabTop = Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState()
            .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP);
        BlockState alabasterSlab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState()
            .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM);
        BlockState trailingPillar = Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState();
        for (TempleCleavagePolicy.FragmentOffset off : TempleCleavagePolicy.suspendedFragments()) {
            BlockState fragState = switch (off.shape()) {
                case SHEARED_BRICK -> shearedBrick;
                case DARK_SLAB_TOP -> darkSlabTop;
                case ALABASTER_SLAB -> alabasterSlab;
                case TRAILING_PILLAR -> trailingPillar;
            };
            f.put(cornerX + off.dx(), cutBaseY + off.dy(), cornerZ + off.dz(), fragState);
        }
    }

    private static void buildComplexRoof(StructureFrame f, int minX, int maxX, int minZ, int maxZ, int roofY, boolean tall) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                if (edge) {
                    f.put(x, roofY, z, f.accentTrim());
                } else {
                    f.put(x, roofY, z, ((x + z) & 1) == 0 ? tiles() : f.themedBrick(x, roofY, z));
                }
            }
        }
        if (tall) {
            for (int x = minX + 1; x <= maxX - 1; x++) {
                for (int z = minZ + 1; z <= maxZ - 1; z++) {
                    boolean edge = x == minX + 1 || x == maxX - 1 || z == minZ + 1 || z == maxZ - 1;
                    f.put(x, roofY + 1, z, edge ? f.themedBrick(x, roofY + 1, z) : glass());
                }
            }
        }
    }

    // ==================== SHARED UNDERGROUND HELPERS ====================
    private static void carveSecretSubCrypt(StructureFrame f, int shaftX, int shaftZ,
                                            ResourceKey<LootTable> lootA, ResourceKey<LootTable> lootB) {
        // Hidden trapdoor at floor level (y=0) leading to a 5x4x5 vaulted chamber (y=-6..-2)
        f.put(shaftX, 0, shaftZ, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        carveChamber(f, shaftX - 3, shaftX + 3, -6, -2, shaftZ - 3, shaftZ + 3);
        for (int y = -5; y <= -1; y++) {
            f.put(shaftX, y, shaftZ, Blocks.AIR.defaultBlockState());
            f.ladder(shaftX, y, shaftZ, Direction.SOUTH);
        }
        f.put(shaftX, -3, shaftZ + 2, hangingLantern());
        f.chest(shaftX - 2, -5, shaftZ, Direction.EAST, lootA);
        f.chest(shaftX + 2, -5, shaftZ, Direction.WEST, lootB);
        f.put(shaftX, -5, shaftZ + 2, crystal());
    }

    private static void carveChamber(StructureFrame f, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    boolean shell = x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ;
                    if (shell) {
                        BlockState st = (y == minY)
                            ? (((x + z) & 1) == 0 ? tiles() : stone())
                            : f.themedBrick(x, y, z);
                        f.put(x, y, z, st);
                    } else {
                        f.put(x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    // ==================== STRUCTURE FRAME (ROTATION + MIRROR + THEME + LOOT) ====================
    private static final class StructureFrame {
        final ServerLevelAccessor level;
        final BlockPos origin;
        final BoundingBox bounds;
        final RandomSource random;
        final TempleVariationPolicy.Blueprint bp;
        final List<BlockPos> wildVaults = new ArrayList<>();

        StructureFrame(ServerLevelAccessor level, BlockPos origin, BoundingBox bounds,
                       RandomSource random, TempleVariationPolicy.Blueprint bp) {
            this.level = level;
            this.origin = origin;
            this.bounds = bounds;
            this.random = random;
            this.bp = bp;
        }

        BlockPos map(int lx, int ly, int lz) {
            return origin.offset(bp.transformX(lx, lz), ly, bp.transformZ(lx, lz));
        }

        Direction mapDir(Direction local) {
            if (local.getAxis() == Direction.Axis.Y) return local;
            Direction d = local;
            if (bp.mirrorX() && d.getAxis() == Direction.Axis.X) {
                d = d.getOpposite();
            }
            int turns = bp.quarterTurns() & 3;
            for (int i = 0; i < turns; i++) {
                d = d.getClockWise();
            }
            return d;
        }

        void put(int lx, int ly, int lz, BlockState state) {
            placeBlock(level, bounds, map(lx, ly, lz), state);
        }

        void clear(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        put(x, y, z, air);
                    }
                }
            }
        }

        void foundation(int lx, int startY, int lz, int depth) {
            BlockPos top = map(lx, startY, lz);
            for (int dy = 0; dy < depth; dy++) {
                BlockPos p = top.below(dy);
                if (!isInside(bounds, p)) continue;
                if (level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced()) {
                    BlockState course = dy == 0 ? bricks()
                        : (dy == 1 ? crackedBricks()
                        : (dy == 2 ? stone() : Blocks.STONE.defaultBlockState()));
                    level.setBlock(p, course, 2);
                }
            }
        }

        BlockState themedBrick(int lx, int ly, int lz) {
            if (bp.hasCrystalAccentAt(lx, ly, lz)) {
                return accentTrim();
            }
            if (bp.isCrackedAt(lx, ly, lz)) {
                return crackedBricks();
            }
            return bricks();
        }

        BlockState accentTrim() {
            return switch (bp.theme()) {
                case INTACT_GILDED -> chiseled();
                case WEATHERED_RUIN -> stillnessObsidian();
                case CRYSTAL_OVERGROWN -> ModBlocks.VOID_RIFT_STONE.get().defaultBlockState();
                case ABYSSAL_SEALED -> ModBlocks.ABYSSAL_BASALT.get().defaultBlockState();
            };
        }

        BlockState stairs(Direction localFacing, Half half) {
            return ModBlocks.NIHILITY_BRICK_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, mapDir(localFacing))
                .setValue(StairBlock.HALF, half);
        }

        void ladder(int lx, int ly, int lz, Direction localFacing) {
            put(lx, ly, lz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, mapDir(localFacing)));
        }

        void chest(int lx, int ly, int lz, Direction localFacing, ResourceKey<LootTable> lootTable) {
            BlockPos p = map(lx, ly, lz);
            BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, mapDir(localFacing));
            placeBlock(level, bounds, p, state);
            if (isInside(bounds, p) && level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(lootTable);
                container.setLootTableSeed(random.nextLong());
            }
        }

        void barrel(int lx, int ly, int lz, Direction localFacing, ResourceKey<LootTable> lootTable) {
            BlockPos p = map(lx, ly, lz);
            BlockState state = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, mapDir(localFacing));
            placeBlock(level, bounds, p, state);
            if (isInside(bounds, p) && level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(lootTable);
                container.setLootTableSeed(random.nextLong());
            }
        }

        void wildVault(int lx, int ly, int lz) {
            BlockPos p = map(lx, ly, lz);
            if (!isInside(bounds, p)) return;
            put(lx, ly, lz, ModBlocks.NIHILITY_VAULT.get().defaultBlockState());
            wildVaults.add(p);
        }

        UUID guardianUuid(String bossNameKey, BlockPos bossPos) {
            // Identical in every chunk's generation pass, regardless of generation order.
            return UUID.nameUUIDFromBytes((TempleNihilityMod.MOD_ID + ":wild_guardian:"
                + origin.asLong() + ":" + bossPos.asLong() + ":" + bossNameKey).getBytes(StandardCharsets.UTF_8));
        }

        void bindAllVaults(@Nullable Mob boss, String bossNameKey, BlockPos bossPos) {
            UUID uuid = boss == null ? guardianUuid(bossNameKey, bossPos) : boss.getUUID();
            for (BlockPos p : wildVaults) {
                if (level.getBlockEntity(p) instanceof NihilityVaultBlockEntity vault) {
                    // Rotation is bijective: every vault gets a distinct, chunk-order-independent seed.
                    long lootSeed = origin.asLong() ^ Long.rotateLeft(p.asLong(), 21) ^ 0x6E6968696C697479L;
                    vault.bindWildGuardian(uuid, bossNameKey, bossPos, WILD_VAULT_LOOT, lootSeed);
                    vault.setChanged();
                }
            }
        }

        <T extends Mob> @Nullable Mob spawnBoss(int lx, int ly, int lz, int homeRadius, EntityType<T> type) {
            BlockPos p = map(lx, ly, lz);
            return spawnEntity(level, bounds, p, p, homeRadius, type, random, 100,
                guardianUuid(type.getDescriptionId(), p));
        }

        void decorateThemeAccents(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
            if (bp.theme() == TempleVariationPolicy.Theme.CRYSTAL_OVERGROWN) {
                int[] xs = {minX + 1, maxX - 1};
                int[] zs = {minZ + 1, maxZ - 1};
                for (int x : xs) {
                    for (int z : zs) {
                        BlockPos p = map(x, minY, z);
                        if (isInside(bounds, p) && level.getBlockState(p).isAir()) {
                            level.setBlock(p, ModBlocks.VOID_RIFT_STONE.get().defaultBlockState(), 2);
                        }
                    }
                }
            } else if (bp.theme() == TempleVariationPolicy.Theme.WEATHERED_RUIN) {
                int[] xs = {minX + 1, maxX - 1};
                for (int x : xs) {
                    BlockPos p = map(x, Math.min(maxY, 3), maxZ - 1);
                    if (isInside(bounds, p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.COBWEB.defaultBlockState(), 2);
                    }
                }
            }
        }

        <T extends Entity> @Nullable Mob spawn(int lx, int ly, int lz, int homeRadius, EntityType<T> type, int spawnChance) {
            return spawnEntity(level, bounds, map(lx, ly, lz), origin, homeRadius, type, random, spawnChance, null);
        }
    }

    // ==================== BLOCK PALETTE HELPERS ====================
    private static BlockState stone() { return ModBlocks.NIHILITY_STONE.get().defaultBlockState(); }
    private static BlockState bricks() { return ModBlocks.NIHILITY_BRICKS.get().defaultBlockState(); }
    private static BlockState crackedBricks() { return ModBlocks.CRACKED_NIHILITY_BRICKS.get().defaultBlockState(); }
    private static BlockState runeBricks() { return ModBlocks.NIHILITY_RUNE_BRICKS.get().defaultBlockState(); }
    private static BlockState tiles() { return ModBlocks.NIHILITY_TILES.get().defaultBlockState(); }
    private static BlockState chiseled() { return ModBlocks.CHISELED_NIHILITY_STONE.get().defaultBlockState(); }
    private static BlockState pillar() { return ModBlocks.NIHILITY_PILLAR.get().defaultBlockState(); }
    private static BlockState glass() { return ModBlocks.NIHILITY_GLASS.get().defaultBlockState(); }
    private static BlockState crystal() { return ModBlocks.NIHILITY_CRYSTAL_BLOCK.get().defaultBlockState(); }
    private static BlockState lamp() { return ModBlocks.NIHILITY_LAMP.get().defaultBlockState(); }
    private static BlockState altar() { return ModBlocks.NIHILITY_ALTAR.get().defaultBlockState(); }
    private static BlockState stillnessObsidian() { return ModBlocks.STILLNESS_OBSIDIAN.get().defaultBlockState(); }
    private static BlockState brickWall() { return ModBlocks.NIHILITY_BRICK_WALL.get().defaultBlockState(); }
    private static BlockState slab(Block block) { return block.defaultBlockState(); }
    private static BlockState hangingLantern() {
        return ModBlocks.STILLNESS_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static void placeBlock(ServerLevelAccessor level, BoundingBox placementBounds, BlockPos pos, BlockState state) {
        if (isInside(placementBounds, pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    private static boolean isInside(BoundingBox placementBounds, BlockPos pos) {
        return placementBounds == null
            || (pos.getX() >= placementBounds.minX() && pos.getX() <= placementBounds.maxX()
                && pos.getY() >= placementBounds.minY() && pos.getY() <= placementBounds.maxY()
                && pos.getZ() >= placementBounds.minZ() && pos.getZ() <= placementBounds.maxZ());
    }

    private static <T extends Entity> @Nullable Mob spawnEntity(ServerLevelAccessor level, BoundingBox placementBounds,
                                                         BlockPos pos, BlockPos home, int homeRadius,
                                                         EntityType<T> type,
                                                         RandomSource random, int spawnChance, @Nullable UUID entityUuid) {
        int chanceRoll = random.nextInt(100);
        float yaw = random.nextFloat() * 360.0F;
        if (chanceRoll >= spawnChance || !isInside(placementBounds, pos) || level.isClientSide()) {
            return null;
        }
        T entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (!(entity instanceof Mob mob)) return null;
        if (entityUuid != null) mob.setUUID(entityUuid);
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        mob.setPersistenceRequired();
        if (mob instanceof PathfinderMob pathfinder) {
            pathfinder.setHomeTo(home, homeRadius);
        }
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }
}
