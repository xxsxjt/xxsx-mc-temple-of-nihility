package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.*;

import com.templenihility.effect.CombatFeedbackPolicy;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Permanent regression guard enforcing Temple of Nihility's achromatic conceptual aesthetic:
 * - Zero vanilla magenta Rarity.EPIC or LIGHT_PURPLE/DARK_PURPLE formatting in item code.
 * - Strictly achromatic CombatFeedbackPolicy HUD accents & ModEffects swirl colors.
 * - Zero legacy fantasy particle leaks (SOUL_FIRE_FLAME, PORTAL, WITCH, DRAGON_BREATH).
 * - Zero vivid purple/magenta, crimson, or neon-cyan high-saturation regressions across
 *   item, GUI, block, worn armor (entity/equipment), and particle textures.
 */
class AchromaticHygieneTest {

    @Test
    void itemsContainNoVanillaMagentaRarityOrPurpleChatFormatting() throws IOException {
        Path itemDir = Path.of("src/main/java/com/templenihility/item");
        Path modItems = Path.of("src/main/java/com/templenihility/init/ModItems.java");
        String modItemsSrc = Files.readString(modItems);
        assertFalse(modItemsSrc.contains("Rarity.EPIC"), "ModItems must not use vanilla magenta Rarity.EPIC");

        try (Stream<Path> files = Files.walk(itemDir)) {
            List<Path> javaFiles = files.filter(p -> p.toString().endsWith(".java")).toList();
            assertFalse(javaFiles.isEmpty());
            for (Path f : javaFiles) {
                String src = Files.readString(f);
                assertFalse(src.contains("ChatFormatting.LIGHT_PURPLE"),
                    "LIGHT_PURPLE forbidden in " + f.getFileName());
                assertFalse(src.contains("ChatFormatting.DARK_PURPLE"),
                    "DARK_PURPLE forbidden in " + f.getFileName());
            }
        }
    }

    @Test
    void combatFeedbackAccentsEffectsAndParticlesAreStrictlyAchromatic() throws IOException {
        for (CombatFeedbackPolicy.Kind kind : CombatFeedbackPolicy.Kind.values()) {
            int argb = kind.accentArgb;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            int spread = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
            assertTrue(spread <= 36,
                "Non-achromatic combat feedback accent for " + kind + ": #" + Integer.toHexString(argb));
        }
        String modEffectsSrc = Files.readString(Path.of("src/main/java/com/templenihility/init/ModEffects.java"));
        assertFalse(modEffectsSrc.contains("0xF43F5E"), "Hot-pink ZeroedEffect swirl color forbidden");
        Path allJava = Path.of("src/main/java/com/templenihility");
        try (Stream<Path> allFiles = Files.walk(allJava)) {
            for (Path f : allFiles.filter(p -> p.toString().endsWith(".java")).toList()) {
                String s = Files.readString(f);
                assertFalse(s.contains("ChatFormatting.DARK_AQUA"), "DARK_AQUA forbidden in " + f.getFileName());
                assertFalse(s.contains("ChatFormatting.AQUA"), "AQUA forbidden in " + f.getFileName());
            }
        }

        Path mainJava = Path.of("src/main/java/com/templenihility");
        try (Stream<Path> files = Files.walk(mainJava)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                for (String banned : List.of(
                        "ParticleTypes.SOUL_FIRE_FLAME",
                        "ParticleTypes.PORTAL",
                        "ParticleTypes.WITCH",
                        "ParticleTypes.DRAGON_BREATH")) {
                    assertFalse(src.contains(banned), banned + " forbidden in " + f.getFileName());
                }
            }
        }
    }

    @Test
    void allModTexturesContainNoHighSaturationPurpleCrimsonOrNeonCyan() throws IOException {
        for (String sub : List.of("item", "gui", "block", "entity/equipment", "particle")) {
            Path dir = Path.of("src/main/resources/assets/templenihility/textures/" + sub);
            if (!Files.exists(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                List<Path> pngs = files.filter(p -> p.toString().endsWith(".png")).toList();
                assertFalse(pngs.isEmpty(), "Expected textures under " + dir);
                for (Path png : pngs) {
                    BufferedImage img = ImageIO.read(png.toFile());
                    if (img == null) continue;
                    int opaque = 0;
                    int vividOffPalette = 0;
                    for (int y = 0; y < img.getHeight(); y++) {
                        for (int x = 0; x < img.getWidth(); x++) {
                            int argb = img.getRGB(x, y);
                            int a = (argb >>> 24) & 0xFF;
                            if (a < 32) continue;
                            opaque++;
                            int r = (argb >>> 16) & 0xFF;
                            int g = (argb >>> 8) & 0xFF;
                            int b = argb & 0xFF;
                            int mx = Math.max(r, Math.max(g, b));
                            int mn = Math.min(r, Math.min(g, b));
                            if (mx - mn >= 55 && mx >= 90) {
                                boolean purple = (r > g + 35 && b > g + 25);
                                boolean neonCyan = (g > r + 40 && b > r + 40);
                                boolean crimson = (r > g + 45 && r > b + 45);
                                if (purple || neonCyan || crimson) {
                                    vividOffPalette++;
                                }
                            }
                        }
                    }
                    if (opaque > 0) {
                        double pct = (vividOffPalette * 100.0) / opaque;
                        assertTrue(pct < 2.0,
                            String.format("Off-palette vivid pixels (%.1f%%) detected in %s/%s",
                                pct, sub, dir.relativize(png)));
                    }
                }
            }
        }
    }
}
