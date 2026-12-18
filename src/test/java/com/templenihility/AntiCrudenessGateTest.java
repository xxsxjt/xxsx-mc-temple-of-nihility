package com.templenihility;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Permanent cross-workspace anti-crudeness, anti-bypass, 0-deadlock starter chain,
 * and Code + JEI + Guidebook triple-sync regression gate (pure JDK + JUnit 5).
 */
class AntiCrudenessGateTest {
    private static final Path RECIPE_DIR = Path.of("src/main/resources/data/templenihility/recipe");
    private static final Path RITUAL_DIR = RECIPE_DIR.resolve("ritual");
    private static final Path ASSETS_DIR = Path.of("src/main/resources/assets/templenihility");
    private static final Path LANG_DIR = ASSETS_DIR.resolve("lang");
    private static final Path JAVA_DIR = Path.of("src/main/java/com/templenihility");

    private static final Set<String> ALLOWED_STORAGE_UNPACK = Set.of("nihility_crystals_from_block.json", "nihility_dust_from_shard.json");
    private static final List<String> FORBIDDEN_SHORTCUT_ITEMS = List.of(
        "minecraft:redstone",
        "minecraft:glowstone",
        "minecraft:glowstone_dust",
        "minecraft:blaze_powder",
        "minecraft:fermented_spider_eye"
    );

    private static final Pattern TYPE_PATTERN = Pattern.compile("\"type\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern RESULT_OBJ_ID = Pattern.compile("\"result\"\\s*:\\s*\\{[^}]*\"id\"\\s*:\\s*\"([^\"]+)\"", Pattern.DOTALL);
    private static final Pattern RESULT_STR = Pattern.compile("\"result\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern INPUT_STR = Pattern.compile("\"input\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern MIN_TIER_INT = Pattern.compile("\"min_tier\"\\s*:\\s*(\\d+)");
    private static final Pattern NAMESPACED_ITEM = Pattern.compile("\"((?:minecraft|templenihility):[a-z0-9_]+)\"");
    private static final Pattern LANG_KEY = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE);

    @Test
    void noCraftingTableBypassOfRitualOrStrippingOutputs() throws IOException {
        Set<String> dedicatedOutputs = new HashSet<>();
        dedicatedOutputs.add("templenihility:zero_pendulum");

        try (Stream<Path> rituals = Files.list(RITUAL_DIR)) {
            for (Path p : rituals.filter(f -> f.toString().endsWith(".json")).toList()) {
                String raw = Files.readString(p);
                String resultId = extractResultId(raw);
                assertNotNull(resultId, "Missing result id in ritual recipe: " + p.getFileName());
                dedicatedOutputs.add(resultId);
            }
        }

        List<String> violations = new ArrayList<>();
        try (Stream<Path> recipes = Files.list(RECIPE_DIR)) {
            for (Path p : recipes.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList()) {
                String fileName = p.getFileName().toString();
                if (ALLOWED_STORAGE_UNPACK.contains(fileName)) {
                    continue;
                }
                String raw = Files.readString(p);
                String type = firstGroup(TYPE_PATTERN, raw);
                if (!"minecraft:crafting_shaped".equals(type) && !"minecraft:crafting_shapeless".equals(type)) {
                    continue;
                }
                String resultId = extractResultId(raw);
                if (resultId != null && dedicatedOutputs.contains(resultId)) {
                    violations.add(fileName + " -> " + resultId);
                }
            }
        }
        assertTrue(violations.isEmpty(),
            "Vanilla crafting table recipes must not bypass NihilityAltar rituals or 4-stage stripping: " + violations);
    }

    @Test
    void noRawRedstoneGlowstoneOrFantasyShortcutsInRecipes() throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> recipes = Files.walk(RECIPE_DIR)) {
            for (Path p : recipes.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList()) {
                String raw = Files.readString(p);
                for (String bad : FORBIDDEN_SHORTCUT_ITEMS) {
                    if (raw.contains("\"" + bad + "\"")) {
                        violations.add(RECIPE_DIR.relativize(p) + " uses " + bad);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "Forbidden vanilla shortcut materials found in recipes: " + violations);
    }

    @Test
    void zeroDeadlockSurvivalProgressionFromStarterResources() throws IOException {
        Set<String> owned = new HashSet<>();
        owned.add("templenihility:nihility_stone");
        owned.add("templenihility:nihility_relic_fragment");

        record SimpleRule(Set<String> inputs, String output) {}
        List<SimpleRule> standardRules = new ArrayList<>();
        try (Stream<Path> recipes = Files.list(RECIPE_DIR)) {
            for (Path p : recipes.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList()) {
                String raw = Files.readString(p);
                String output = extractResultId(raw);
                if (output == null) {
                    continue;
                }
                // Strip the result block before scanning input item IDs
                String withoutResult = RESULT_OBJ_ID.matcher(raw).replaceAll("");
                withoutResult = RESULT_STR.matcher(withoutResult).replaceAll("");
                withoutResult = TYPE_PATTERN.matcher(withoutResult).replaceAll("");
                Set<String> inputs = new HashSet<>();
                Matcher m = NAMESPACED_ITEM.matcher(withoutResult);
                while (m.find()) {
                    inputs.add(m.group(1));
                }
                standardRules.add(new SimpleRule(inputs, output));
            }
        }

        record RitualRule(String input, int minTier, String output) {}
        List<RitualRule> ritualRules = new ArrayList<>();
        try (Stream<Path> rituals = Files.list(RITUAL_DIR)) {
            for (Path p : rituals.filter(f -> f.toString().endsWith(".json")).toList()) {
                String raw = Files.readString(p);
                String input = firstGroup(INPUT_STR, raw);
                String minTierStr = firstGroup(MIN_TIER_INT, raw);
                String output = extractResultId(raw);
                assertNotNull(input, "Missing input in " + p.getFileName());
                assertNotNull(minTierStr, "Missing min_tier in " + p.getFileName());
                assertNotNull(output, "Missing result in " + p.getFileName());
                ritualRules.add(new RitualRule(input, Integer.parseInt(minTierStr), output));
            }
        }

        boolean changed = true;
        int guard = 0;
        while (changed && guard++ < 64) {
            changed = false;
            int altarTier = -1;
            if (owned.contains("templenihility:nihility_altar")) {
                altarTier = 0;
                if (owned.contains("templenihility:nihility_rune_bricks")) {
                    altarTier = 1;
                    if (owned.contains("templenihility:nihility_crystal_block")) {
                        altarTier = 2;
                        if (owned.contains("templenihility:nihility_pillar")
                                && owned.contains("templenihility:chiseled_nihility_stone")) {
                            altarTier = 3;
                        }
                    }
                }
            }

            for (SimpleRule rule : standardRules) {
                if (!owned.contains(rule.output())
                        && rule.inputs().stream().allMatch(i -> i.startsWith("minecraft:") || owned.contains(i))) {
                    owned.add(rule.output());
                    changed = true;
                }
            }
            for (RitualRule rule : ritualRules) {
                if (!owned.contains(rule.output()) && altarTier >= rule.minTier() && owned.contains(rule.input())) {
                    owned.add(rule.output());
                    changed = true;
                }
            }
            if (altarTier >= 0 && owned.contains("templenihility:nihility_core") && owned.add("templenihility:zero_pendulum")) {
                changed = true;
            }
            if (owned.contains("templenihility:envoy_edict") && owned.add("templenihility:order_astrolabe_core")) {
                changed = true;
            }
            if (owned.contains("templenihility:saint_covenant")) {
                if (owned.add("templenihility:saint_heart")) changed = true;
                if (owned.add("templenihility:terminus_halo_shard")) changed = true;
            }
        }

        List<String> mustReach = List.of(
            "templenihility:nihility_altar",
            "templenihility:nihility_shard",
            "templenihility:nihility_rune_bricks",
            "templenihility:nihility_crystal",
            "templenihility:nihility_rune",
            "templenihility:nihility_crystal_block",
            "templenihility:temple_seal",
            "templenihility:nihility_core",
            "templenihility:nihility_resonance_core",
            "templenihility:void_forged_alloy",
            "templenihility:compressed_matter_matrix",
            "templenihility:nihility_singularity",
            "templenihility:zero_pendulum",
            "templenihility:nihility_energy_prism",
            "templenihility:nihility_energy_cell",
            "templenihility:envoy_edict",
            "templenihility:saint_covenant",
            "templenihility:collapse_sigil",
            "templenihility:saint_halo_trophy",
            "templenihility:abyssal_catalyst"
        );
        for (String target : mustReach) {
            assertTrue(owned.contains(target), "Survival progression deadlock: cannot reach " + target);
        }
    }

    @Test
    void functionalStationsMustOpenRealGuiAndAvoidChatSpam() throws IOException {
        Map<String, String> requiredOpenToken = Map.of(
            "block/NihilityEnergyCellBlock.java", "openMenu",
            "block/NihilityEnergyPrismBlock.java", "openMenu",
            "block/NihilityAltarBlock.java", "openMenu",
            "block/NihilityTransportCoreBlock.java", "openMenu",
            "block/NihilityVaultBlock.java", "NihilityVaultNetwork.open"
        );
        for (var entry : requiredOpenToken.entrySet()) {
            String src = Files.readString(JAVA_DIR.resolve(entry.getKey()));
            assertTrue(src.contains(entry.getValue()),
                entry.getKey() + " must open a real GUI (" + entry.getValue() + "), not text-only interaction");
            assertFalse(src.contains("sendSystemMessage"),
                entry.getKey() + " must not spam chat via sendSystemMessage");
        }
    }

    @Test
    void jeiAndBilingualGuidebookTripleSync() throws IOException {
        String jeiPluginSrc = Files.readString(JAVA_DIR.resolve("compat/jei/NihilityJeiPlugin.java"));
        assertTrue(jeiPluginSrc.contains("NihilityJeiClientCompat"),
            "NihilityJeiPlugin must delegate client UI registrations to NihilityJeiClientCompat");
        String jeiSrc = Files.readString(JAVA_DIR.resolve("client/compat/jei/NihilityJeiClientCompat.java"));
        for (String token : List.of(
            "AltarStrippingJeiCategory",
            "StasisTransmutationJeiCategory",
            "STASIS_ANCHOR",
            "STASIS_LENS",
            "ZERO_PENDULUM",
            "ENVOY_EDICT",
            "ORDER_ASTROLABE_CORE",
            "SAINT_COVENANT",
            "SAINT_HEART",
            "TERMINUS_HALO_SHARD",
            "COLLAPSE_SIGIL",
            "SAINT_HALO_TROPHY",
            "NIHILITY_ENERGY_CELL",
            "NIHILITY_ENERGY_PRISM",
            "VOID_FORGED_ALLOY",
            "COMPRESSED_MATTER_MATRIX"
        )) {
            assertTrue(jeiSrc.contains(token), "NihilityJeiPlugin missing JEI registration for " + token);
        }

        Set<String> enKeys = extractLangKeys(Files.readString(LANG_DIR.resolve("en_us.json")));
        Set<String> zhKeys = extractLangKeys(Files.readString(LANG_DIR.resolve("zh_cn.json")));
        assertEquals(enKeys, zhKeys, "en_us.json and zh_cn.json must maintain 100% key parity");

        for (int page = 0; page <= 29; page++) {
            assertTrue(enKeys.contains("guide.templenihility.page." + page + ".title"), "Missing en_us guide page " + page);
            assertTrue(zhKeys.contains("guide.templenihility.page." + page + ".title"), "Missing zh_cn guide page " + page);
        }
        String guideSrc = Files.readString(JAVA_DIR.resolve("client/NihilityGuideClient.java"));
        assertTrue(guideSrc.contains("page <= 29"), "NihilityGuideClient must render through page 29");
    }

    @Test
    void zeroStateImprintUsesFourfoldLawVesselNotAvaritiaMineralPiling() throws IOException {
        String vesselRaw = Files.readString(RECIPE_DIR.resolve("compressed_matter_matrix.json"));
        assertTrue(vesselRaw.contains("\"templenihility:nihility_core\""),
            "Fourfold Law Vessel must anchor on a Nihility Core");
        // Ensure all 4 thematic dimensions/laws are present and zero Avaritia mineral-block piling remains
        for (String motif : List.of("minecraft:obsidian", "minecraft:blaze_rod", "minecraft:ender_eye", "minecraft:clock")) {
            assertTrue(vesselRaw.contains("\"" + motif + "\""),
                "Fourfold Law Vessel must include fourfold motif: " + motif);
        }
        assertFalse(vesselRaw.contains("_block\""),
            "Fourfold Law Vessel must not pile Avaritia-style mineral blocks");

        String imprintRaw = Files.readString(RITUAL_DIR.resolve("crystal_block_to_singularity.json"));
        assertEquals("templenihility:compressed_matter_matrix", firstGroup(INPUT_STR, imprintRaw),
            "Zero-State Imprint ritual must consume compressed_matter_matrix (Fourfold Law Vessel)");
        assertEquals("3", firstGroup(MIN_TIER_INT, imprintRaw),
            "Zero-State Imprint ritual must remain Tier III");

        // Zero visible "奇点" / "Singularity" branding left in bilingual lang values (registry keys stay stable for save safety)
        Pattern valuePattern = Pattern.compile("\"[^\"]+\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
        String zh = Files.readString(LANG_DIR.resolve("zh_cn.json"));
        String en = Files.readString(LANG_DIR.resolve("en_us.json"));
        Matcher zm = valuePattern.matcher(zh);
        while (zm.find()) {
            assertFalse(zm.group(1).contains("奇点"), "zh_cn.json value must retire 奇点 branding: " + zm.group(1));
        }
        Matcher em = valuePattern.matcher(en);
        while (em.find()) {
            assertFalse(em.group(1).toLowerCase().contains("singularity"),
                "en_us.json value must retire Singularity branding: " + em.group(1));
        }
    }

    @Test
    void highImpactPercentageCuriosRequireThematicSurvivalArtifacts() throws IOException {
        List<String> highImpactCurios = List.of(
            "nihility_ring.json",
            "nihility_siphon_ring.json",
            "nihility_gauntlet.json",
            "nihility_rift_ring.json",
            "nihility_aegis_charm.json",
            "nihility_crown.json",
            "nihility_abyss_mantle.json",
            "nihility_soul_anchor.json",
            "nihility_eclipse_amulet.json",
            "nihility_negative_mass_charm.json"
        );
        List<String> thematicAnchors = List.of(
            "minecraft:ender_eye",
            "minecraft:popped_chorus_fruit",
            "minecraft:golden_apple",
            "minecraft:netherite_ingot",
            "minecraft:turtle_scute",
            "minecraft:phantom_membrane",
            "minecraft:nether_star",
            "minecraft:totem_of_undying",
            "minecraft:echo_shard"
        );
        for (String name : highImpactCurios) {
            String raw = Files.readString(RECIPE_DIR.resolve(name));
            boolean hasFrameOrImprint = raw.contains("\"templenihility:void_forged_alloy\"")
                || raw.contains("\"templenihility:nihility_singularity\"");
            boolean hasThematicAnchor = thematicAnchors.stream().anyMatch(v -> raw.contains("\"" + v + "\""));
            assertFalse(raw.contains("\"minecraft:diamond_block\""),
                name + " must not use generic diamond_block filler");
            assertTrue(hasFrameOrImprint,
                name + " must require void_forged_alloy (Void-Etched Frame) or nihility_singularity (Zero-State Imprint)");
            assertTrue(hasThematicAnchor,
                name + " must require a thematic vanilla survival artifact");
        }
    }

    @Test
    void templeChestsMustNotSkipMidOrEndgameProgression() throws IOException {
        Path chestDir = Path.of("src/main/resources/data/templenihility/loot_table/chests");
        List<String> forbiddenChestSkips = List.of(
            "templenihility:rift_blade",
            "templenihility:temple_seal",
            "templenihility:nihility_terminal",
            "minecraft:netherite_scrap",
            "minecraft:enchanted_golden_apple"
        );
        List<String> leaks = new ArrayList<>();
        try (Stream<Path> tables = Files.list(chestDir)) {
            for (Path p : tables.filter(f -> f.toString().endsWith(".json")).toList()) {
                String raw = Files.readString(p);
                for (String bad : forbiddenChestSkips) {
                    if (raw.contains("\"" + bad + "\"")) {
                        leaks.add(p.getFileName() + " leaks " + bad);
                    }
                }
            }
        }
        assertTrue(leaks.isEmpty(), "Temple chests must not hand out mid/endgame progression skips: " + leaks);
    }

    @Test
    void zeroingAltarHasInWorld3dBlockEntityRenderer() throws IOException {
        assertTrue(Files.isRegularFile(JAVA_DIR.resolve("client/renderer/NihilityAltarBlockEntityRenderer.java")),
            "NihilityAltarBlockEntityRenderer must exist for 3D floating catalyst rendering");
        String clientSrc = Files.readString(JAVA_DIR.resolve("client/ModClientEvents.java"));
        assertTrue(clientSrc.contains("registerBlockEntityRenderer(ModBlockEntities.NIHILITY_ALTAR.get()"),
            "ModClientEvents must register NihilityAltarBlockEntityRenderer");
        String beSrc = Files.readString(JAVA_DIR.resolve("blockentity/NihilityAltarBlockEntity.java"));
        assertTrue(beSrc.contains("getUpdateTag") && beSrc.contains("getUpdatePacket"),
            "NihilityAltarBlockEntity must sync display item state to client via getUpdateTag/getUpdatePacket");
    }

    @Test
    void energyPrismHasInWorld3dBlockEntityRenderer() throws IOException {
        assertTrue(Files.isRegularFile(JAVA_DIR.resolve("client/renderer/NihilityEnergyPrismBlockEntityRenderer.java")),
            "NihilityEnergyPrismBlockEntityRenderer must exist for 3D prism core rendering");
        String clientSrc = Files.readString(JAVA_DIR.resolve("client/ModClientEvents.java"));
        assertTrue(clientSrc.contains("registerBlockEntityRenderer(ModBlockEntities.NIHILITY_ENERGY_PRISM.get()"),
            "ModClientEvents must register NihilityEnergyPrismBlockEntityRenderer");
        String beSrc = Files.readString(JAVA_DIR.resolve("blockentity/NihilityEnergyPrismBlockEntity.java"));
        assertTrue(beSrc.contains("getUpdateTag") && beSrc.contains("getUpdatePacket"),
            "NihilityEnergyPrismBlockEntity must sync live energy state to client via getUpdateTag/getUpdatePacket");
        String blocksSrc = Files.readString(JAVA_DIR.resolve("init/ModBlocks.java"));
        int crystalIdx = blocksSrc.indexOf("NIHILITY_CRYSTAL_BLOCK");
        int bricksIdx = blocksSrc.indexOf("NIHILITY_BRICKS");
        assertFalse(blocksSrc.substring(crystalIdx, bricksIdx).contains("CHARGE_LEVEL"),
            "NIHILITY_CRYSTAL_BLOCK is a plain Block and must never read CHARGE_LEVEL");
        int prismIdx = blocksSrc.indexOf("NIHILITY_ENERGY_PRISM");
        int cellIdx = blocksSrc.indexOf("NIHILITY_ENERGY_CELL");
        assertTrue(blocksSrc.substring(prismIdx, cellIdx).contains("NihilityEnergyPrismBlock.CHARGE_LEVEL"),
            "NIHILITY_ENERGY_PRISM must use NihilityEnergyPrismBlock.CHARGE_LEVEL for dynamic light");
    }

    @Test
    void bossTier4AndTier5HaveDistinctSculptedRelicGeometry() throws IOException {
        String modelSrc = Files.readString(JAVA_DIR.resolve("client/model/NihilityCreatureModel.java"));
        assertTrue(modelSrc.contains("envoy_order_ring"),
            "T4 Grand Envoy must have dedicated envoy_order_ring astrolabe silhouette");
        assertTrue(modelSrc.contains("crown_spire") && modelSrc.contains("outer_collapse_ring"),
            "T5 Living Saint must retain sculpted crown_spire and outer_collapse_ring");
    }

    @Test
    void customAchromaticSoundscapeIsRegisteredAndComplete() throws IOException {
        assertTrue(Files.isRegularFile(JAVA_DIR.resolve("init/ModSounds.java")),
            "ModSounds must exist for dedicated custom sound events");
        String modSrc = Files.readString(JAVA_DIR.resolve("TempleNihilityMod.java"));
        assertTrue(modSrc.contains("ModSounds.register(modEventBus)"),
            "TempleNihilityMod must register ModSounds on modEventBus");
        Path soundsJsonPath = ASSETS_DIR.resolve("sounds.json");
        assertTrue(Files.isRegularFile(soundsJsonPath), "assets/templenihility/sounds.json must exist");
        String soundsRaw = Files.readString(soundsJsonPath);
        String enRaw = Files.readString(ASSETS_DIR.resolve("lang/en_us.json"));
        String zhRaw = Files.readString(ASSETS_DIR.resolve("lang/zh_cn.json"));
        for (String id : List.of(
                "altar_ritual_chime",
                "altar_stripping_complete",
                "prism_pulse",
                "boss_domain_shift",
                "void_slash",
                "void_collapse")) {
            assertTrue(soundsRaw.contains("\"" + id + "\""), "sounds.json missing event " + id);
            Path ogg = ASSETS_DIR.resolve("sounds/" + id + ".ogg");
            assertTrue(Files.isRegularFile(ogg) && Files.size(ogg) > 2048,
                "Missing or empty OGG sound asset: " + ogg);
            String subKey = "subtitles.templenihility." + id;
            assertTrue(enRaw.contains("\"" + subKey + "\""), "en_us.json missing subtitle " + subKey);
            assertTrue(zhRaw.contains("\"" + subKey + "\""), "zh_cn.json missing subtitle " + subKey);
        }
    }

    @Test
    void jeiCategoriesHaveAdequateWidthForBilingualLabels() throws IOException {
        String stripSrc = Files.readString(JAVA_DIR.resolve("client/compat/jei/AltarStrippingJeiCategory.java"));
        assertTrue(stripSrc.contains("WIDTH = 168"),
            "AltarStrippingJeiCategory must keep WIDTH >= 168 to avoid bilingual overflow");
        String ritualSrc = Files.readString(JAVA_DIR.resolve("client/compat/jei/NihilityRitualCategory.java"));
        assertTrue(ritualSrc.contains("WIDTH = 148"),
            "NihilityRitualCategory must keep WIDTH >= 148 with right-aligned energy label");
        String stasisSrc = Files.readString(JAVA_DIR.resolve("client/compat/jei/StasisTransmutationJeiCategory.java"));
        assertTrue(stasisSrc.contains("WIDTH = 176"),
            "StasisTransmutationJeiCategory must keep WIDTH >= 176 to avoid bilingual overflow");
    }


    @Test
    void renewableAltarTransmutationsAndSafetyMixinsArePresent() throws IOException {
        for (String ritual : List.of(
                "deepslate_to_nihility_stone.json",
                "crying_obsidian_to_dust.json",
                "amethyst_to_shard.json",
                "echo_shard_to_crystal.json")) {
            Path f = RITUAL_DIR.resolve(ritual);
            assertTrue(Files.isRegularFile(f), "Missing renewable Altar transmutation ritual: " + ritual);
            String raw = Files.readString(f);
            assertTrue(raw.contains("\"templenihility:nihility_ritual\""), "Invalid ritual type in " + ritual);
        }
        String mixins = Files.readString(Path.of("src/main/resources/templenihility.mixins.json"));
        for (String mixinName : List.of(
                "AbstractArrowStasisMixin",
                "LivingEntityDeadAccessor",
                "ThrownTridentStasisMixin")) {
            assertTrue(mixins.contains("\"" + mixinName + "\""), "templenihility.mixins.json missing " + mixinName);
        }
    }

    @Test
    void everyPickaxeBlockWithCorrectToolRequirementHasMineableAndTierTags() throws IOException {
        Path tagsDir = Path.of("src/main/resources/data/minecraft/tags/block");
        String pickaxeRaw = Files.readString(tagsDir.resolve("mineable/pickaxe.json"));
        String stoneRaw = Files.readString(tagsDir.resolve("needs_stone_tool.json"));
        String ironRaw = Files.readString(tagsDir.resolve("needs_iron_tool.json"));
        String diamondRaw = Files.readString(tagsDir.resolve("needs_diamond_tool.json"));

        String blocksSrc = Files.readString(JAVA_DIR.resolve("init/ModBlocks.java"));
        String[] segments = blocksSrc.split("public static final DeferredBlock<");
        List<String> checked = new ArrayList<>();
        Pattern idPat = Pattern.compile("registerBlock\\(\"([a-z0-9_]+)\"");
        for (int i = 1; i < segments.length; i++) {
            String seg = segments[i];
            if (!seg.contains("requiresCorrectToolForDrops()")) {
                continue;
            }
            Matcher m = idPat.matcher(seg);
            assertTrue(m.find(), "Expected block ID in ModBlocks segment: " + seg);
            String fullId = "templenihility:" + m.group(1);
            checked.add(fullId);
            assertTrue(pickaxeRaw.contains("\"" + fullId + "\""),
                "Missing mineable/pickaxe tag for " + fullId);
            int tierCount = (stoneRaw.contains("\"" + fullId + "\"") ? 1 : 0)
                + (ironRaw.contains("\"" + fullId + "\"") ? 1 : 0)
                + (diamondRaw.contains("\"" + fullId + "\"") ? 1 : 0);
            assertEquals(1, tierCount,
                "Expected exactly one needs_*_tool tier tag for " + fullId + " (found " + tierCount + ")");
        }
        assertTrue(checked.size() >= 20, "Expected >=20 requiresCorrectToolForDrops blocks, found " + checked.size());
    }

    @Test
    void everyModToolAndArmorItemIsRegisteredInVanillaItemTags() throws IOException {
        Path itemTags = Path.of("src/main/resources/data/minecraft/tags/item");
        Map<String, List<String>> expected = Map.of(
            "swords.json", List.of("ashen_sword", "rift_blade", "nihility_sword", "nihility_dagger", "nihility_greatsword"),
            "axes.json", List.of("ashen_axe", "rift_axe", "nihility_axe"),
            "pickaxes.json", List.of("ashen_pickaxe", "rift_pickaxe", "nihility_pickaxe"),
            "shovels.json", List.of("nihility_shovel"),
            "hoes.json", List.of("nihility_hoe"),
            "head_armor.json", List.of("stillstone_helmet", "shade_helmet", "nihility_helmet"),
            "chest_armor.json", List.of("stillstone_chestplate", "shade_chestplate", "nihility_chestplate"),
            "leg_armor.json", List.of("stillstone_leggings", "shade_leggings", "nihility_leggings"),
            "foot_armor.json", List.of("stillstone_boots", "shade_boots", "nihility_boots")
        );
        for (var entry : expected.entrySet()) {
            Path tagFile = itemTags.resolve(entry.getKey());
            assertTrue(Files.isRegularFile(tagFile), "Missing vanilla item tag file: " + tagFile);
            String raw = Files.readString(tagFile);
            for (String itemId : entry.getValue()) {
                assertTrue(raw.contains("\"templenihility:" + itemId + "\""),
                    entry.getKey() + " missing templenihility:" + itemId);
            }
        }
    }

    @Test
    void langTextHasNoKnownTyposOrStaleSummonEnergyNumbers() throws IOException {
        String enRaw = Files.readString(LANG_DIR.resolve("en_us.json"));
        String zhRaw = Files.readString(LANG_DIR.resolve("zh_cn.json"));
        assertFalse(zhRaw.contains("均可可持续"), "Repeated typo must stay fixed in zh_cn.json");
        assertFalse(zhRaw.contains("30 虚无能量"), "Stale Envoy 30 VP cost in zh_cn.json");
        assertFalse(zhRaw.contains("50 虚无能量"), "Stale Saint 50 VP cost in zh_cn.json");
        assertFalse(enRaw.contains("30 Energy"), "Stale Envoy 30 Energy cost in en_us.json");
        assertFalse(enRaw.contains("50 Energy"), "Stale Saint 50 Energy cost in en_us.json");
        assertTrue(enRaw.contains("Tier 5 Saint Barter"), "JEI Zero Pendulum must mention Tier 5 barter in en_us.json");
        assertTrue(zhRaw.contains("V 阶圣者交易"), "JEI Zero Pendulum must mention Tier 5 barter in zh_cn.json");
    }

    private static String extractResultId(String raw) {
        String objId = firstGroup(RESULT_OBJ_ID, raw);
        return objId != null ? objId : firstGroup(RESULT_STR, raw);
    }

    private static String firstGroup(Pattern pattern, String input) {
        Matcher m = pattern.matcher(input);
        return m.find() ? m.group(1) : null;
    }

    private static Set<String> extractLangKeys(String jsonText) {
        Set<String> keys = new HashSet<>();
        Matcher m = LANG_KEY.matcher(jsonText);
        while (m.find()) {
            keys.add(m.group(1));
        }
        return keys;
    }

    @Test
    void allNihilityArmorWeaponsAndToolsRequireEndgameBossAndSingularityGates() throws IOException {
        List<String> endgameGear = List.of(
            "nihility_helmet", "nihility_chestplate", "nihility_leggings", "nihility_boots",
            "nihility_sword", "nihility_greatsword", "nihility_dagger",
            "nihility_pickaxe", "nihility_axe", "nihility_shovel", "nihility_hoe"
        );
        for (String id : endgameGear) {
            Path recipePath = RECIPE_DIR.resolve(id + ".json");
            assertTrue(Files.isRegularFile(recipePath), "Missing T3 endgame recipe: " + recipePath);
            String raw = Files.readString(recipePath);
            assertTrue(raw.contains("\"templenihility:abyssal_catalyst\""),
                id + " must require templenihility:abyssal_catalyst");
            assertTrue(raw.contains("\"templenihility:nihility_singularity\""),
                id + " must require templenihility:nihility_singularity");
        }
    }
}
