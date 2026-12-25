package com.templenihility.stasis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pure-JDK regression guards preventing ConcurrentModificationException when
 * SpatialSeveringManager hurtServer/event callbacks mutate CUTS lists during iteration.
 */
class SpatialSeveringCmeGuardTest {
    private static final Path MANAGER = Path.of("src/main/java/com/templenihility/stasis/SpatialSeveringManager.java");

    private static String readManager() throws Exception {
        return Files.readString(MANAGER, StandardCharsets.UTF_8);
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    @Test
    void levelTickIteratesSnapshotsAndSkipsAlreadyRemovedCuts() throws Exception {
        String src = readManager();
        int start = src.indexOf("public static void levelTick(LevelTickEvent.Post event)");
        int end = src.indexOf("private static void resolveSpatialClosure(", start);
        assertTrue(start > 0 && end > start, "levelTick method bounds must be present");

        String body = src.substring(start, end);
        assertFalse(body.contains("for (ActiveCut cut : list)"),
            "levelTick must never iterate the live CUTS list directly");
        assertTrue(countOccurrences(body, "for (ActiveCut cut : new ArrayList<>(list))") >= 2,
            "Both levelTick main loop and entity tracking loop must iterate snapshot copies");
        assertTrue(body.contains("if (!list.contains(cut))"),
            "levelTick main loop must skip cuts removed by earlier callbacks in the same tick");

        int removeExpiring = body.indexOf("list.removeAll(expiring);");
        int resolveClosing = body.indexOf("resolveSpatialClosure(level, closureContext, closing,");
        assertTrue(removeExpiring > 0 && resolveClosing > removeExpiring,
            "Expiring cuts must be removed from live list before resolveSpatialClosure fires hurtServer");
    }

    @Test
    void parryAndDetonationLoopsRemoveFromLiveListBeforeHurtCallbacks() throws Exception {
        String src = readManager();

        int spawnStart = src.indexOf("public static void spawnSpatialCut(");
        int spawnEnd = src.indexOf("public static void spawnHostileSpatialCut(", spawnStart);
        String spawnBody = src.substring(spawnStart, spawnEnd);
        assertFalse(spawnBody.contains("list.iterator()"),
            "spawnSpatialCut must not hold a live Iterator over list across boss.hurtServer");
        int removeParried = spawnBody.indexOf("list.removeAll(parriedCuts);");
        int hurtBoss = spawnBody.indexOf("boss.hurtServer(", spawnStart >= 0 ? 0 : 0);
        assertTrue(removeParried > 0 && hurtBoss > removeParried,
            "Parried hostile cuts must be removed from live list before boss.hurtServer");

        int detonateStart = src.indexOf("public static int forceDetonateOwnerCuts(");
        int detonateEnd = src.indexOf("public static int tryTriggerZeroFracture(", detonateStart);
        String detonateBody = src.substring(detonateStart, detonateEnd);
        assertTrue(detonateBody.indexOf("list.removeAll(detonating);") < detonateBody.indexOf("resolveSpatialClosure(level, closureContext,"),
            "forceDetonateOwnerCuts must remove detonating cuts before resolveSpatialClosure");

        int fractureStart = detonateEnd;
        int fractureEnd = src.indexOf("public static int countActiveOwnerCuts(", fractureStart);
        String fractureBody = src.substring(fractureStart, fractureEnd);
        assertTrue(fractureBody.indexOf("list.removeAll(snapList);") < fractureBody.indexOf("resolveSpatialClosure(level, closureContext,"),
            "tryTriggerZeroFracture must remove snapped cuts before resolveSpatialClosure");
    }

    @Test
    void snapshotPatternHandlesReentrantAddAndRemoveWithoutCmeOrDoubleProcessing() {
        List<String> live = new ArrayList<>(List.of("cut-1", "cut-2", "cut-3"));
        List<String> processed = new ArrayList<>();

        for (String cut : new ArrayList<>(live)) {
            if (!live.contains(cut)) {
                continue;
            }
            processed.add(cut);
            if ("cut-1".equals(cut)) {
                live.remove("cut-2");
                live.add("cut-4");
            }
        }

        assertEquals(List.of("cut-1", "cut-3"), processed);
        assertEquals(List.of("cut-1", "cut-3", "cut-4"), live);
    }
}
