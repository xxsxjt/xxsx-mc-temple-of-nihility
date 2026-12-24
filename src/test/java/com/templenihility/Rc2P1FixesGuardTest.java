package com.templenihility;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Pure-JDK regression guards for the 3 P1 fixes on Temple of Nihility v0.5.0-rc.1.
 */
class Rc2P1FixesGuardTest {
    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    void vaultItemHandlerTracksGlobalContentVersion() throws Exception {
        String src = read("src/main/java/com/templenihility/storage/NihilityVaultItemHandler.java");
        assertTrue(src.contains("NihilityVaultNetwork.contentVersion()"));
        assertTrue(src.contains("cachedContentVersion == content"));
        assertTrue(src.contains("cachedContentVersion = content;"));
        assertFalse(src.contains("mutationCounter"));
    }

    @Test
    void saintPersistsAndRestoresPhase2FlagsOutsideChallengeClearPath() throws Exception {
        String src = read("src/main/java/com/templenihility/entity/NihilitySaint.java");
        int saveStart = src.indexOf("protected void addAdditionalSaveData");
        int saveIf = src.indexOf("if (isRitualChallengeActive())", saveStart);
        int swordSave = src.indexOf("\"TempleSaintSwordLiberation\"", saveStart);
        int convSave = src.indexOf("\"TempleSaintFinalConvergenceTriggered\"", saveStart);
        assertTrue(swordSave > saveStart && swordSave < saveIf,
            "DATA_SWORD_LIBERATION must be saved outside isRitualChallengeActive()");
        assertTrue(convSave > saveStart && convSave < saveIf,
            "finalConvergenceTriggered must be saved outside isRitualChallengeActive()");
        int readStart = src.indexOf("protected void readAdditionalSaveData");
        int firstClear = src.indexOf("clearChallengeState();", readStart);
        int secondClear = src.indexOf("clearChallengeState();", firstClear + 1);
        int firstRestore = src.indexOf("entityData.set(DATA_SWORD_LIBERATION, savedSwordLiberation);", firstClear);
        int secondRestore = src.indexOf("entityData.set(DATA_SWORD_LIBERATION, savedSwordLiberation);", secondClear);
        assertTrue(firstRestore > firstClear && firstRestore < secondClear,
            "Must restore Phase 2 flags after early null-player clearChallengeState()");
        assertTrue(secondRestore > secondClear,
            "Must restore Phase 2 flags after expired/NONE clearChallengeState()");
    }

    @Test
    void bossSummonConsumesVoidPowerBeforeSpawningWithRollback() throws Exception {
        String src = read("src/main/java/com/templenihility/item/BossSummonItem.java");
        int consumeIdx = src.indexOf("VoidPower.tryConsume(player, cost.voidPower())");
        int spawnIdx = src.indexOf("serverLevel.addFreshEntity(boss)");
        int rollbackIdx = src.indexOf("VoidPower.set(player, prevEnergy)", spawnIdx);
        assertTrue(consumeIdx > 0 && spawnIdx > consumeIdx,
            "VoidPower.tryConsume must execute before serverLevel.addFreshEntity");
        assertTrue(rollbackIdx > spawnIdx,
            "Failed addFreshEntity must restore previous VoidPower");
    }
}
