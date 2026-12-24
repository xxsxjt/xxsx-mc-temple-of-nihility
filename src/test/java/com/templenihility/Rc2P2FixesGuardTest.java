package com.templenihility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.templenihility.client.SpatialDistortionPolicy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Pure-JDK regression guards for the 4 P2 fixes on Temple of Nihility v0.5.0-rc.2.
 */
class Rc2P2FixesGuardTest {
    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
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
    void terminalMenuAndVaultStatsAccumulateInLongBeforeClampingToInt() throws Exception {
        String menuSrc = read("src/main/java/com/templenihility/menu/NihilityTerminalMenu.java");
        assertTrue(menuSrc.contains("(int) Math.min(Integer.MAX_VALUE, (long) totalCount + ref.get().getCount())"),
            "NihilityTerminalMenu.StackGroup.add must sum in long before clamping to Integer.MAX_VALUE");
        assertFalse(menuSrc.contains("Math.min(Integer.MAX_VALUE, totalCount + ref.get().getCount())"),
            "NihilityTerminalMenu must not perform 32-bit int addition before Math.min");

        String vaultSrc = read("src/main/java/com/templenihility/storage/NihilityVaultNetwork.java");
        assertTrue(vaultSrc.contains("(int) Math.min(Integer.MAX_VALUE, (long) itemCount + stack.getCount())"),
            "NihilityVaultNetwork.stats must sum in long before clamping to Integer.MAX_VALUE");
        assertFalse(vaultSrc.contains("Math.min(Integer.MAX_VALUE, itemCount + stack.getCount())"),
            "NihilityVaultNetwork.stats must not perform 32-bit int addition before Math.min");

        int nearMax = Integer.MAX_VALUE - 10;
        int clamped = (int) Math.min(Integer.MAX_VALUE, (long) nearMax + 64);
        assertEquals(Integer.MAX_VALUE, clamped, "Long clamping must saturate instead of wrapping negative");
    }

    @Test
    void vaultAutomationScanShortCircuitsBossLockedOriginBeforeBfs() throws Exception {
        String src = read("src/main/java/com/templenihility/storage/NihilityVaultNetwork.java");
        int methodStart = src.indexOf("public static List<NihilityVaultBlockEntity> scanForAutomation(");
        int methodEnd = src.indexOf("private static ScanResult scan(", methodStart);
        assertTrue(methodStart > 0 && methodEnd > methodStart, "scanForAutomation must exist before scan");

        String body = src.substring(methodStart, methodEnd);
        int lockCheck = body.indexOf("if (originVault.isBossLocked())");
        int bfsCall = body.indexOf("ScanResult scan = scan(");
        assertTrue(lockCheck > 0 && bfsCall > 0, "scanForAutomation must check boss lock and invoke scan");
        assertTrue(lockCheck < bfsCall,
            "originVault.isBossLocked() must short-circuit BEFORE running BFS scan()");
    }

    @Test
    void gravityFieldManagerClearsFieldsOnServerStoppingAndRegistersOnce() throws Exception {
        String managerSrc = read("src/main/java/com/templenihility/world/GravityFieldManager.java");
        assertTrue(managerSrc.contains("import net.neoforged.neoforge.event.server.ServerStoppingEvent;"));
        int stopIdx = managerSrc.indexOf("public static void serverStopping(ServerStoppingEvent event)");
        assertTrue(stopIdx > 0, "GravityFieldManager must define serverStopping(ServerStoppingEvent)");
        int clearIdx = managerSrc.indexOf("FIELDS.clear();", stopIdx);
        assertTrue(clearIdx > stopIdx, "GravityFieldManager.serverStopping must clear FIELDS");

        String modSrc = read("src/main/java/com/templenihility/TempleNihilityMod.java");
        assertEquals(1, countOccurrences(modSrc, "NeoForge.EVENT_BUS.addListener(GravityFieldManager::serverStopping);"),
            "TempleNihilityMod must register GravityFieldManager::serverStopping exactly once");
    }

    @Test
    void nihilityRelicEffectsClearsTransientMapsOnServerStoppingAndRegistersOnce() throws Exception {
        String effectsSrc = read("src/main/java/com/templenihility/effect/NihilityRelicEffects.java");
        assertTrue(effectsSrc.contains("import net.neoforged.neoforge.event.server.ServerStoppingEvent;"));
        int stopIdx = effectsSrc.indexOf("public static void serverStopping(ServerStoppingEvent event)");
        assertTrue(stopIdx > 0, "NihilityRelicEffects must define serverStopping(ServerStoppingEvent)");
        int riftClearIdx = effectsSrc.indexOf("RIFT_FIELDS.clear();", stopIdx);
        int drumClearIdx = effectsSrc.indexOf("DRUM_STATES.clear();", stopIdx);
        assertTrue(riftClearIdx > stopIdx && drumClearIdx > stopIdx,
            "NihilityRelicEffects.serverStopping must clear RIFT_FIELDS and DRUM_STATES");

        String modSrc = read("src/main/java/com/templenihility/TempleNihilityMod.java");
        assertEquals(1, countOccurrences(modSrc, "NeoForge.EVENT_BUS.addListener(NihilityRelicEffects::serverStopping);"),
            "TempleNihilityMod must register NihilityRelicEffects::serverStopping exactly once");
    }

    @Test
    void spatialDistortionPolicyTestCoversAllEightKinds() throws Exception {
        String testSrc = read("src/test/java/com/templenihility/client/SpatialDistortionPolicyTest.java");
        for (String kindName : new String[] {
                "KIND_ANCHOR",
                "KIND_LENS",
                "KIND_RITUAL",
                "KIND_COLLAPSE",
                "KIND_DOMAIN",
                "KIND_BARRIER",
                "KIND_MISSING_CUBE",
                "KIND_TERMINUS_RING" }) {
            assertTrue(testSrc.contains(kindName), "SpatialDistortionPolicyTest must reference " + kindName);
        }

        byte[] allKinds = new byte[] {
            SpatialDistortionPolicy.KIND_ANCHOR,
            SpatialDistortionPolicy.KIND_LENS,
            SpatialDistortionPolicy.KIND_RITUAL,
            SpatialDistortionPolicy.KIND_COLLAPSE,
            SpatialDistortionPolicy.KIND_DOMAIN,
            SpatialDistortionPolicy.KIND_BARRIER,
            SpatialDistortionPolicy.KIND_MISSING_CUBE,
            SpatialDistortionPolicy.KIND_TERMINUS_RING
        };
        assertEquals(8, allKinds.length);
        for (byte kind : allKinds) {
            int[] shell = SpatialDistortionPolicy.shellRgbForKind(kind);
            int[] ring = SpatialDistortionPolicy.ringRgbForKind(kind);
            assertEquals(3, shell.length);
            assertEquals(3, ring.length);
            int shellSpread = Math.max(shell[0], Math.max(shell[1], shell[2]))
                - Math.min(shell[0], Math.min(shell[1], shell[2]));
            int ringSpread = Math.max(ring[0], Math.max(ring[1], ring[2]))
                - Math.min(ring[0], Math.min(ring[1], ring[2]));
            assertTrue(shellSpread <= 28, "Shell palette out of achromatic bound for kind=" + kind);
            assertTrue(ringSpread <= 28, "Ring palette out of achromatic bound for kind=" + kind);
        }
    }
}
