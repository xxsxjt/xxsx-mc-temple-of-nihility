package com.templenihility.rewind;

import com.templenihility.energy.VoidPower;
import com.templenihility.init.ModParticles;
import com.templenihility.network.NihilityNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-authoritative manager for Event Rewind ("事件退回") armed windows and
 * passive Negative Existence reclamation ("存在回补").
 */
public final class EventRewindManager {

    private record ArmedWindow(long expiresAtTick, double anchorX, double anchorY, double anchorZ) {
    }

    private static final Map<UUID, ArmedWindow> ARMED = new HashMap<>();

    private EventRewindManager() {
    }

    public static void armWindow(ServerPlayer player) {
        long now = player.level().getGameTime();
        ARMED.put(player.getUUID(), new ArmedWindow(
            now + EventRewindPolicy.WINDOW_TICKS,
            player.getX(), player.getY(), player.getZ()));
        NihilityNetwork.syncHud(player);
    }

    public static boolean isArmed(ServerPlayer player) {
        ArmedWindow win = ARMED.get(player.getUUID());
        if (win == null) {
            return false;
        }
        if (player.level().getGameTime() > win.expiresAtTick) {
            ARMED.remove(player.getUUID());
            return false;
        }
        return true;
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        boolean armed = isArmed(player);
        boolean bypass = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!EventRewindPolicy.shouldRewindHit(armed, event.getAmount(), player.getHealth(), bypass)) {
            return;
        }
        ARMED.remove(player.getUUID());
        event.setCanceled(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.invulnerableTime = 16;

        int current = VoidPower.get(player);
        int next = EventRewindPolicy.computeRewoundExistence(current, VoidPower.getMin(player));
        VoidPower.set(player, next);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.45F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, 0.55F);

        for (int i = 0; i < 10; i++) {
            double angle = (Math.PI * 2.0 * i) / 10.0;
            level.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
                player.getX() + Math.cos(angle) * 1.15,
                player.getY() + 1.0,
                player.getZ() + Math.sin(angle) * 1.15,
                1, 0.0, 0.0, 0.0, 0.0);
        }
        level.sendParticles(ModParticles.ZERO_SIGIL.get(),
            player.getX(), player.getY() + 1.25, player.getZ(), 5, 0.45, 0.4, 0.45, 0.0);
        player.sendOverlayMessage(Component.translatable("message.templenihility.event_rewound", next));
        NihilityNetwork.syncHud(player);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        ArmedWindow win = ARMED.get(player.getUUID());
        if (win != null) {
            if (now > win.expiresAtTick) {
                ARMED.remove(player.getUUID());
            } else if (now % 8L == 0L) {
                level.sendParticles(ModParticles.NIHILITY_MOTE.get(),
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    2, 0.45, 0.45, 0.45, 0.0);
            }
        }
        // Passive Existential Reclamation nudges negative debt gently toward 0 when out of active rewind
        int power = VoidPower.get(player);
        if (power < 0 && win == null) {
            int reclaimed = EventRewindPolicy.computeReclaimedExistence(power, now);
            if (reclaimed != power) {
                VoidPower.set(player, reclaimed);
            }
        }
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ARMED.remove(event.getEntity().getUUID());
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        ARMED.clear();
    }
}
