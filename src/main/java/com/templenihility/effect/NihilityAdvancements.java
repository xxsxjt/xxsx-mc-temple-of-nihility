package com.templenihility.effect;

import com.templenihility.TempleNihilityMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Safely awards programmatic Temple of Nihility combat mastery advancements. */
public final class NihilityAdvancements {
    private NihilityAdvancements() {
    }

    public static void award(ServerPlayer player, String advancementName) {
        if (player == null || player.level().getServer() == null) {
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath(
            TempleNihilityMod.MOD_ID, "templenihility/" + advancementName);
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(id);
        if (holder == null) {
            return;
        }
        var progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(holder, criterion);
            }
        }
    }
}
