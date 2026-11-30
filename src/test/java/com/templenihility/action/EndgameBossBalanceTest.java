package com.templenihility.action;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Deterministic, intentionally coarse duels for endgame damage, defense, and boss responses. */
class EndgameBossBalanceTest {
    private static final int TICKS_PER_SECOND = 20;
    private static final int FIGHT_LIMIT_TICKS = 120 * TICKS_PER_SECOND;

    // Models 37.5 DPS from a geared Nihility greatsword/Curios build, 80% armor reduction,
    // T3's 25% phase dodge, and Siphon Ring's capped 22% lifesteal. Emergency Curio procs
    // are omitted so this checks the baseline fight rather than a death-save sequence.
    private static final PlayerBuild T3_SUPREME = new PlayerBuild(
        40.0F, 30.0F, 16, 0.80F, 0.25F, true);
    // Stillstone's sword/armor and tier-one dodge; no endgame Curios or lifesteal.
    private static final PlayerBuild T1_STILLSTONE = new PlayerBuild(
        20.0F, 10.5F, 24, 0.60F, 0.10F, false);

    private static final BossProfile GRAND_ENVOY = new BossProfile(4, 340.0F, 18.0F, true, false);
    private static final BossProfile SAINT = new BossProfile(5, 460.0F, 22.0F, false, true);

    @Test
    void fullT3CuriosBuildWinsBothEndgameDuelsWithHealthToSpare() {
        DuelResult envoy = simulateDuel(GRAND_ENVOY, T3_SUPREME);
        DuelResult saint = simulateDuel(SAINT, T3_SUPREME);

        assertTrue(envoy.bossHealth() <= 0.0F, "T3 Curios build should defeat the 340 HP Grand Envoy");
        assertTrue(saint.bossHealth() <= 0.0F, "T3 Curios build should defeat the 460 HP Saint");
        assertTrue(envoy.playerHealth() >= T3_SUPREME.maxHealth() * 0.25F,
            "Grand Envoy duel should be winnable without a last-hit sliver");
        assertTrue(saint.playerHealth() >= T3_SUPREME.maxHealth() * 0.25F,
            "Saint duel should be winnable without a last-hit sliver");
        assertTrue(envoy.playerHealth() < T3_SUPREME.maxHealth() * 0.90F,
            "Grand Envoy should still pressure the geared player");
        assertTrue(saint.playerHealth() < T3_SUPREME.maxHealth() * 0.90F,
            "Saint should still pressure the geared player");
        assertTrue(envoy.ticks() >= 5 * TICKS_PER_SECOND, "Grand Envoy should remain a real duel");
        assertTrue(saint.ticks() >= 5 * TICKS_PER_SECOND, "Saint should remain a real duel");
    }

    @Test
    void tierOneStillstoneBuildCannotOutlastEitherEndgameBoss() {
        DuelResult envoy = simulateDuel(GRAND_ENVOY, T1_STILLSTONE);
        DuelResult saint = simulateDuel(SAINT, T1_STILLSTONE);

        assertTrue(envoy.playerHealth() <= 0.0F && envoy.bossHealth() > 0.0F,
            "Stillstone should lose to the Grand Envoy before it is close to defeated");
        assertTrue(saint.playerHealth() <= 0.0F && saint.bossHealth() > 0.0F,
            "Stillstone should lose to the Saint before it is close to defeated");
        assertTrue(envoy.bossHealth() > GRAND_ENVOY.maxHealth() * 0.80F);
        assertTrue(saint.bossHealth() > SAINT.maxHealth() * 0.80F);
    }

    private static DuelResult simulateDuel(BossProfile boss, PlayerBuild player) {
        float bossHealth = boss.maxHealth();
        float playerHealth = player.maxHealth();
        int envoyShieldCharges = 0;
        long nextEnvoyReflectTick = 0L;
        float saintBurstDamage = 0.0F;
        long saintBurstWindowStart = 0L;
        long nextSaintCocoonTick = 0L;
        long saintCocoonUntilTick = -1L;
        float saintStoredEnergy = 0.0F;
        int ticks = 0;

        for (ticks = 1; ticks <= FIGHT_LIMIT_TICKS; ticks++) {
            if (bossHealth <= 0.0F || playerHealth <= 0.0F) {
                break;
            }

            if (boss.saint() && saintCocoonUntilTick >= 0L && ticks >= saintCocoonUntilTick) {
                int feathers = Math.min(8, Math.max(6, 6 + (int) (saintStoredEnergy / 40.0F)));
                float featherDamage = Math.min(16.0F, 8.0F + saintStoredEnergy * 0.08F);
                playerHealth -= feathers * featherDamage * (1.0F - player.armorReduction())
                    * (1.0F - player.dodgeChance());
                saintStoredEnergy = 0.0F;
                saintCocoonUntilTick = -1L;
            }

            if (ticks % player.attackIntervalTicks() == 0 && bossHealth > 0.0F) {
                if (boss.grandEnvoy() && envoyShieldCharges == 0
                    && bossHealth / boss.maxHealth() <= 0.70F) {
                    bossHealth = Math.min(boss.maxHealth(), bossHealth + boss.maxHealth() * 0.035F);
                    envoyShieldCharges = 3;
                }

                float attackDamage = player.damagePerHit();
                if (boss.grandEnvoy() && envoyShieldCharges > 0) {
                    attackDamage = GrandEnvoyActionPolicy.shieldedDamage(attackDamage);
                    envoyShieldCharges--;
                    if (ticks >= nextEnvoyReflectTick) {
                        nextEnvoyReflectTick = ticks + TICKS_PER_SECOND;
                        float reflected = Math.min(9.0F,
                            Math.max(6.0F, player.damagePerHit() * GrandEnvoyActionPolicy.SHIELD_REFLECT_MULTIPLIER));
                        playerHealth -= reflected * (1.0F - player.armorReduction())
                            * (1.0F - player.dodgeChance());
                    }
                }

                boolean cocoonActive = boss.saint() && saintCocoonUntilTick > ticks;
                if (cocoonActive) {
                    saintStoredEnergy = Math.min(130.0F, saintStoredEnergy + attackDamage * 0.55F);
                    attackDamage *= 0.45F;
                }

                float healthFraction = bossHealth / boss.maxHealth();
                float dealt = CreatureCombatPolicy.mitigatedDamage(
                    boss.tier(), attackDamage, boss.maxHealth(), healthFraction);
                bossHealth -= dealt;

                if (player.siphonRing() && playerHealth > 0.0F) {
                    playerHealth = Math.min(player.maxHealth(),
                        playerHealth + Math.min(4.0F, dealt * 0.22F));
                }

                if (boss.saint() && !cocoonActive && bossHealth > 0.0F) {
                    if (ticks - saintBurstWindowStart > 80L) {
                        saintBurstWindowStart = ticks;
                        saintBurstDamage = dealt;
                    } else {
                        saintBurstDamage += dealt;
                    }
                    if (saintBurstDamage >= 125.0F && ticks >= nextSaintCocoonTick) {
                        saintCocoonUntilTick = ticks + 38L;
                        nextSaintCocoonTick = ticks + 240L;
                        saintBurstDamage = 0.0F;
                    }
                }
            }

            if (bossHealth > 0.0F && ticks % TICKS_PER_SECOND == 0) {
                playerHealth -= boss.strikeDamage() * (1.0F - player.armorReduction())
                    * (1.0F - player.dodgeChance());
                playerHealth -= CreatureCombatPolicy.voidErosionBonus(
                    boss.tier(), player.maxHealth(), true, 1.15F);
            }
            if (player.siphonRing() && ticks % (3 * TICKS_PER_SECOND) == 0 && playerHealth > 0.0F) {
                playerHealth = Math.min(player.maxHealth(), playerHealth + 1.5F);
            }
        }

        return new DuelResult(bossHealth, playerHealth, Math.min(ticks, FIGHT_LIMIT_TICKS));
    }

    private record PlayerBuild(float maxHealth, float damagePerHit, int attackIntervalTicks,
                               float armorReduction, float dodgeChance, boolean siphonRing) {
    }

    private record BossProfile(int tier, float maxHealth, float strikeDamage,
                               boolean grandEnvoy, boolean saint) {
    }

    private record DuelResult(float bossHealth, float playerHealth, int ticks) {
    }
}
