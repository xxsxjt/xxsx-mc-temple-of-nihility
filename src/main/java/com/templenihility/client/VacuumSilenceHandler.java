package com.templenihility.client;

import com.templenihility.client.SpatialDistortionPolicy.ZoneView;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Implements the vacuum acoustic hush when a player steps inside a Void Stasis dome
 * or T5 Nihility Saint Phase 2 Spatial Collapse ("世界不是更吵，而是骤然变静").
 */
public final class VacuumSilenceHandler {
    private VacuumSilenceHandler() {
    }

    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance original = event.getSound();
        if (original == null || original instanceof DampenedSoundInstance) {
            return;
        }
        SoundSource source = original.getSource();
        if (source == null || !SpatialDistortionPolicy.shouldDampenSoundSource(source.name())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        List<ZoneView> zones = ClientStasisZoneState.activeZones();
        if (zones.isEmpty()) {
            return;
        }
        var eye = mc.player.getEyePosition();
        float intensity = SpatialDistortionPolicy.computeProximityIntensity(eye.x, eye.y, eye.z, zones);
        if (intensity <= 0.10F) {
            return;
        }
        boolean collapse = SpatialDistortionPolicy.isNearCollapseZone(eye.x, eye.y, eye.z, zones);
        float volScale = SpatialDistortionPolicy.computeAcousticDampening(intensity, collapse);
        float pitchScale = SpatialDistortionPolicy.computeAcousticPitchScale(intensity, collapse);
        if (volScale < 0.99F) {
            event.setSound(new DampenedSoundInstance(original, volScale, pitchScale));
        }
    }

    private static final class DampenedSoundInstance implements SoundInstance {
        private final SoundInstance delegate;
        private final float volumeScale;
        private final float pitchScale;

        DampenedSoundInstance(SoundInstance delegate, float volumeScale, float pitchScale) {
            this.delegate = delegate;
            this.volumeScale = volumeScale;
            this.pitchScale = pitchScale;
        }

        @Override
        public Identifier getIdentifier() {
            return delegate.getIdentifier();
        }

        @Override
        @Nullable
        public WeighedSoundEvents resolve(SoundManager soundManager) {
            return delegate.resolve(soundManager);
        }

        @Override
        public Sound getSound() {
            return delegate.getSound();
        }

        @Override
        public SoundSource getSource() {
            return delegate.getSource();
        }

        @Override
        public boolean isLooping() {
            return delegate.isLooping();
        }

        @Override
        public boolean isRelative() {
            return delegate.isRelative();
        }

        @Override
        public int getDelay() {
            return delegate.getDelay();
        }

        @Override
        public float getVolume() {
            return delegate.getVolume() * volumeScale;
        }

        @Override
        public float getPitch() {
            return delegate.getPitch() * pitchScale;
        }

        @Override
        public double getX() {
            return delegate.getX();
        }

        @Override
        public double getY() {
            return delegate.getY();
        }

        @Override
        public double getZ() {
            return delegate.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return delegate.getAttenuation();
        }

        @Override
        public boolean canStartSilent() {
            return delegate.canStartSilent();
        }

        @Override
        public boolean canPlaySound() {
            return delegate.canPlaySound();
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean looping) {
            return delegate.getStream(library, sound, looping);
        }
    }
}
