package com.templenihility;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class VisualAssetsIntegrityTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/templenihility");
    private static final Pattern TEXTURES_ARRAY_PATTERN = Pattern.compile("\"textures\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern QUOTED_STRING_PATTERN = Pattern.compile("\"([^\"]+)\"");
    private static final List<String> EFFECTS = List.of(
            "into_nihility", "melt_into_nihility", "hidden_in_nihility", "stillness", "zeroed");
    private static final List<String> PARTICLES = List.of(
            "nihility_mote", "nihility_ripple", "nihility_shard", "abyss_ember",
            "chaos_glint", "void_slash", "zero_sigil");

    @Test
    void everyEffectHasAn18PixelGuiAtlasSpriteAndMatchingLegacyTexture() throws IOException {
        for (String effect : EFFECTS) {
            Path sprite = ASSETS.resolve("textures/gui/sprites/mob_effect/" + effect + ".png");
            assertTransparentImage(sprite, 18);
            Path legacy = ASSETS.resolve("textures/mob_effect/" + effect + ".png");
            assertTrue(Files.isRegularFile(legacy), "Missing legacy effect texture: " + legacy);
            assertArrayEquals(Files.readAllBytes(sprite), Files.readAllBytes(legacy),
                    "GUI and legacy effect textures must match: " + effect);
        }
    }

    @Test
    void everyParticleReferencesItsOwnUnique32PixelTexture() throws IOException {
        Set<String> textureIds = new HashSet<>();
        Set<List<Integer>> imagePixels = new HashSet<>();
        for (String particle : PARTICLES) {
            Path definition = ASSETS.resolve("particles/" + particle + ".json");
            assertTrue(Files.isRegularFile(definition), "Missing particle JSON: " + definition);
            String raw = Files.readString(definition);
            Matcher arrayMatcher = TEXTURES_ARRAY_PATTERN.matcher(raw);
            assertTrue(arrayMatcher.find(), "Particle must declare a textures array: " + definition);
            List<String> textures = new ArrayList<>();
            Matcher strMatcher = QUOTED_STRING_PATTERN.matcher(arrayMatcher.group(1));
            while (strMatcher.find()) {
                textures.add(strMatcher.group(1));
            }
            assertEquals(1, textures.size(), "Expected one dedicated texture: " + definition);
            String textureId = textures.get(0);
            assertEquals("templenihility:" + particle, textureId,
                    "Particle must reference its matching texture: " + definition);
            assertTrue(textureIds.add(textureId), "Reused particle texture ID: " + textureId);
            String textureName = textureId.substring("templenihility:".length());
            BufferedImage image = assertTransparentImage(
                    ASSETS.resolve("textures/particle/" + textureName + ".png"), 32);
            List<Integer> pixels = java.util.Arrays.stream(
                    image.getRGB(0, 0, 32, 32, null, 0, 32)).boxed().toList();
            assertTrue(imagePixels.add(pixels), "Particle artwork must be distinct: " + textureId);
        }
        assertEquals(7, textureIds.size(), "Seven particles need seven unique textures");
    }

    private static BufferedImage assertTransparentImage(Path path, int size) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing PNG: " + path);
        BufferedImage image = ImageIO.read(path.toFile());
        assertNotNull(image, "PNG must decode cleanly: " + path);
        assertEquals(size, image.getWidth(), "Wrong PNG width: " + path);
        assertEquals(size, image.getHeight(), "Wrong PNG height: " + path);
        assertTrue(image.getColorModel().hasAlpha(), "PNG requires an alpha channel: " + path);
        int transparent = 0;
        int opaque = 0;
        Set<Integer> visibleColors = new HashSet<>();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int pixel = image.getRGB(x, y);
                int alpha = pixel >>> 24;
                if (alpha == 0) {
                    transparent++;
                }
                if (alpha == 255) {
                    opaque++;
                }
                if (alpha >= 128) {
                    visibleColors.add(pixel & 0xFFFFFF);
                }
            }
        }
        assertTrue(transparent >= size * size / 8, "Needs a transparent background: " + path);
        assertTrue(opaque >= 8, "Needs non-trivial opaque artwork: " + path);
        assertTrue(visibleColors.size() >= 8, "Needs shaded, multicolor artwork: " + path);
        for (int x : new int[] {0, size - 1}) {
            for (int y : new int[] {0, size - 1}) {
                assertEquals(0, image.getRGB(x, y) >>> 24, "Corner must be transparent: " + path);
            }
        }
        return image;
    }

    @Test
    void wornArmorTexturesAreHighRes128x64AndShaded() throws IOException {
        for (String tier : List.of("stillstone", "shade", "nihility")) {
            for (String layer : List.of("humanoid", "humanoid_leggings")) {
                Path path = ASSETS.resolve("textures/entity/equipment/" + layer + "/" + tier + ".png");
                assertTrue(Files.isRegularFile(path), "Missing armor texture: " + path);
                BufferedImage img = ImageIO.read(path.toFile());
                assertNotNull(img, "Armor PNG must decode cleanly: " + path);
                assertEquals(128, img.getWidth(), "Armor sheet width must be 128: " + path);
                assertEquals(64, img.getHeight(), "Armor sheet height must be 64: " + path);
                Set<Integer> colors = new HashSet<>();
                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        int px = img.getRGB(x, y);
                        if ((px >>> 24) >= 128) {
                            colors.add(px & 0xFFFFFF);
                        }
                    }
                }
                assertTrue(colors.size() >= 10, "Armor sheet must have rich metallic shading: " + path);
            }
        }
    }

    @Test
    void allEightCombatWeaponsUse3dHandheldModelsAndValidDisplayContextSelectors() throws IOException {
        List<String> weapons = List.of(
                "ashen_sword", "ashen_axe", "rift_blade", "rift_axe",
                "nihility_sword", "nihility_greatsword", "nihility_axe", "nihility_dagger",
                "ashen_pickaxe", "rift_pickaxe", "nihility_pickaxe", "nihility_shovel", "nihility_hoe",
                "stasis_lens", "zero_pendulum", "nihility_lantern",
                "nihility_purifying_bell", "nihility_war_horn", "nihility_zeroing_seal");
        for (String w : weapons) {
            Path itemDef = ASSETS.resolve("items/" + w + ".json");
            assertTrue(Files.isRegularFile(itemDef), "Missing item definition: " + itemDef);
            String defRaw = Files.readString(itemDef);
            assertTrue(defRaw.contains("\"minecraft:select\""), "Expected minecraft:select in " + itemDef);
            assertTrue(defRaw.contains("\"minecraft:display_context\""), "Expected display_context in " + itemDef);
            assertTrue(defRaw.contains("templenihility:item/" + w + "_3d"), "Expected 3D fallback model in " + itemDef);

            Path model3d = ASSETS.resolve("models/item/" + w + "_3d.json");
            assertTrue(Files.isRegularFile(model3d), "Missing 3D model: " + model3d);
            String mRaw = Files.readString(model3d);
            assertTrue(mRaw.contains("\"elements\""), "3D weapon must declare sculpted elements: " + model3d);
            assertTrue(mRaw.contains("\"thirdperson_righthand\""), "Missing thirdperson_righthand: " + model3d);
            assertTrue(mRaw.contains("\"firstperson_righthand\""), "Missing firstperson_righthand: " + model3d);
        }
        for (String tier : List.of("ashen", "rift", "nihility")) {
            Path atlas = ASSETS.resolve("textures/item/weapon_3d_" + tier + ".png");
            assertTrue(Files.isRegularFile(atlas), "Missing 3D weapon atlas: " + atlas);
            BufferedImage img = ImageIO.read(atlas.toFile());
            assertNotNull(img);
            assertEquals(32, img.getWidth());
            assertEquals(32, img.getHeight());
        }
    }

    @Test
    void allFiveTempleEntitiesHave256x128HighCraftTextures() throws IOException {
        for (String mob : List.of(
                "nihility_follower", "nihility_believer", "nihility_envoy",
                "nihility_grand_envoy", "nihility_saint")) {
            Path path = ASSETS.resolve("textures/entity/" + mob + ".png");
            assertTrue(Files.isRegularFile(path), "Missing entity texture: " + path);
            BufferedImage img = ImageIO.read(path.toFile());
            assertNotNull(img, "Entity PNG must decode cleanly: " + path);
            assertEquals(256, img.getWidth(), "Entity sheet width must be 256: " + path);
            assertEquals(128, img.getHeight(), "Entity sheet height must be 128: " + path);
        }
    }

    @Test
    void zeroLegacy16x16ItemOrBlockTexturesRemain() throws IOException {
        for (String sub : List.of("textures/item", "textures/block")) {
            Path dir = ASSETS.resolve(sub);
            try (var stream = Files.walk(dir)) {
                for (Path png : stream.filter(p -> p.toString().endsWith(".png")).toList()) {
                    BufferedImage img = ImageIO.read(png.toFile());
                    assertNotNull(img, "PNG must decode cleanly: " + png);
                    assertTrue(img.getWidth() >= 32 && img.getHeight() >= 32,
                            "Legacy <32px texture not allowed: " + png + " (" + img.getWidth() + "x" + img.getHeight() + ")");
                }
            }
        }
    }
}
