package com.templenihility.client;

import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModSounds;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Dynamic client-side boss music & Nihility temple sanctuary ambience controller.
 * Smoothly crossfades between T5 Nihility Saint, T4 Grand Envoy, and serene Temple Sanctuary
 * acoustics while ducking vanilla background music during active boss encounters.
 */
public final class NihilityBossMusicHandler {
    private enum Track {
        NONE,
        SAINT,
        GRAND_ENVOY,
        TEMPLE
    }

    private static Track currentTrack = Track.NONE;
    private static FadingLoopSound activeSound = null;
    private static int scanCooldown = 0;
    private static boolean saintPhase2 = false;

    private NihilityBossMusicHandler() {
    }

    public static void clientTick(Minecraft mc) {
        if (mc.isPaused() || mc.player == null || mc.level == null) {
            return;
        }
        if (scanCooldown > 0) {
            scanCooldown--;
            if (activeSound != null && !activeSound.isStopped() && currentTrack == Track.SAINT) {
                activeSound.setTargetPitch(saintPhase2 ? 1.045F : 1.0F);
            }
            return;
        }
        scanCooldown = 15;

        Player player = mc.player;
        Level level = mc.level;
        AABB bossBox = player.getBoundingBox().inflate(42.0);

        Track desired = Track.NONE;
        saintPhase2 = false;

        List<NihilitySaint> saints = level.getEntitiesOfClass(NihilitySaint.class, bossBox,
            e -> e.isAlive() && (e.getDisposition().blocksTrading() || e.getHealth() < e.getMaxHealth() || e.isSwordLiberation()));
        if (!saints.isEmpty()) {
            desired = Track.SAINT;
            saintPhase2 = saints.get(0).isSwordLiberation();
        } else {
            List<NihilityGrandEnvoy> envoys = level.getEntitiesOfClass(NihilityGrandEnvoy.class, bossBox,
                e -> e.isAlive() && (e.getDisposition().blocksTrading() || e.getHealth() < e.getMaxHealth() || e.isDomainActiveClient()));
            if (!envoys.isEmpty()) {
                desired = Track.GRAND_ENVOY;
            } else if (isInsideNihilitySanctuary(level, player.blockPosition())) {
                desired = Track.TEMPLE;
            }
        }

        if (desired != currentTrack || (desired != Track.NONE && (activeSound == null || activeSound.isStopped()))) {
            if (activeSound != null && !activeSound.isStopped()) {
                activeSound.beginFadeOut();
            }
            currentTrack = desired;
            activeSound = null;
            if (desired != Track.NONE) {
                SoundEvent evt = switch (desired) {
                    case SAINT -> ModSounds.MUSIC_NIHILITY_SAINT.get();
                    case GRAND_ENVOY -> ModSounds.MUSIC_GRAND_ENVOY.get();
                    case TEMPLE -> ModSounds.TEMPLE_AMBIENCE.get();
                    default -> null;
                };
                if (evt != null) {
                    if (desired == Track.SAINT || desired == Track.GRAND_ENVOY) {
                        mc.getMusicManager().stopPlaying();
                    }
                    SoundSource src = (desired == Track.TEMPLE) ? SoundSource.AMBIENT : SoundSource.MUSIC;
                    float targetVol = (desired == Track.TEMPLE) ? 0.42F : 0.78F;
                    activeSound = new FadingLoopSound(evt, src, targetVol);
                    mc.getSoundManager().play(activeSound);
                }
            }
        }
        // Continuously suppress vanilla BGM while Boss theme is playing so tracks never overlap
        if (currentTrack == Track.SAINT || currentTrack == Track.GRAND_ENVOY) {
            mc.getMusicManager().stopPlaying();
        }
    }

    public static void reset() {
        if (activeSound != null) {
            activeSound.forceStop();
            activeSound = null;
        }
        currentTrack = Track.NONE;
        scanCooldown = 0;
        saintPhase2 = false;
    }

    private static boolean isInsideNihilitySanctuary(Level level, BlockPos center) {
        int hits = 0;
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dy = -2; dy <= 4; dy += 2) {
                for (int dz = -6; dz <= 6; dz += 3) {
                    BlockState state = level.getBlockState(center.offset(dx, dy, dz));
                    if (state.is(ModBlocks.NIHILITY_STONE.get())
                        || state.is(ModBlocks.CHISELED_NIHILITY_STONE.get())
                        || state.is(ModBlocks.NIHILITY_PILLAR.get())
                        || state.is(ModBlocks.NIHILITY_ALTAR.get())) {
                        hits++;
                        if (hits >= 5) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static final class FadingLoopSound extends AbstractTickableSoundInstance {
        private final float targetVolume;
        private float targetPitch = 1.0F;
        private boolean fadingOut = false;

        private FadingLoopSound(SoundEvent event, SoundSource source, float targetVolume) {
            super(event, source, SoundInstance.createUnseededRandom());
            this.targetVolume = targetVolume;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.02F;
            this.pitch = 1.0F;
        }

        void beginFadeOut() {
            this.fadingOut = true;
        }

        void forceStop() {
            this.stop();
        }

        void setTargetPitch(float p) {
            this.targetPitch = p;
        }

        @Override
        public void tick() {
            if (fadingOut) {
                this.volume = Math.max(0.0F, this.volume - 0.025F);
                if (this.volume <= 0.005F) {
                    this.stop();
                }
            } else {
                this.volume = Math.min(targetVolume, this.volume + 0.022F);
                this.pitch = Mth.lerp(0.06F, this.pitch, targetPitch);
            }
        }
    }
}
