package com.templenihility.init;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class NihilityAudioRegistryTest {

    private static final Pattern SOUND_PATH_PATTERN = Pattern.compile("\"templenihility:([a-z0-9_/]+)\"");
    private static final Pattern SUBTITLE_PATTERN = Pattern.compile("\"subtitle\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern STREAM_TRACK_PATTERN = Pattern.compile("\"name\"\\s*:\\s*\"templenihility:(music_[a-z0-9_]+|temple_ambience)\"\\s*,\\s*\"stream\"\\s*:\\s*true");

    @Test
    void everyRegisteredSoundHasValidOggAssetAndBilingualSubtitle() throws Exception {
        Path assets = Path.of("src/main/resources/assets/templenihility");
        String soundsJson = Files.readString(assets.resolve("sounds.json"), StandardCharsets.UTF_8);
        String zhJson = Files.readString(assets.resolve("lang/zh_cn.json"), StandardCharsets.UTF_8);
        String enJson = Files.readString(assets.resolve("lang/en_us.json"), StandardCharsets.UTF_8);

        Set<String> referencedSounds = new HashSet<>();
        Matcher soundMatcher = SOUND_PATH_PATTERN.matcher(soundsJson);
        while (soundMatcher.find()) {
            referencedSounds.add(soundMatcher.group(1));
        }
        assertTrue(referencedSounds.size() >= 21,
            "Expected full pure-Nihility audio suite (>=21 OGG assets), found " + referencedSounds.size());

        for (String rel : referencedSounds) {
            Path ogg = assets.resolve("sounds").resolve(rel + ".ogg");
            assertTrue(Files.exists(ogg), "Missing .ogg file: " + ogg);
            byte[] bytes = Files.readAllBytes(ogg);
            assertTrue(bytes.length > 1024, "OGG asset unexpectedly tiny: " + ogg);
            assertEquals('O', (char) bytes[0], "Invalid OGG header in " + ogg);
            assertEquals('g', (char) bytes[1], "Invalid OGG header in " + ogg);
            assertEquals('g', (char) bytes[2], "Invalid OGG header in " + ogg);
            assertEquals('S', (char) bytes[3], "Invalid OGG header in " + ogg);
        }

        int subtitleCount = 0;
        Matcher subMatcher = SUBTITLE_PATTERN.matcher(soundsJson);
        while (subMatcher.find()) {
            String key = subMatcher.group(1);
            subtitleCount++;
            assertTrue(zhJson.contains("\"" + key + "\""), "Missing zh_cn subtitle: " + key);
            assertTrue(enJson.contains("\"" + key + "\""), "Missing en_us subtitle: " + key);
        }
        assertTrue(subtitleCount >= 18, "Expected >=18 subtitled sound effects, found " + subtitleCount);

        int streamedTracks = 0;
        Matcher streamMatcher = STREAM_TRACK_PATTERN.matcher(soundsJson);
        while (streamMatcher.find()) {
            streamedTracks++;
        }
        assertEquals(3, streamedTracks, "All 3 music/ambience tracks must declare stream: true");
    }
}
