package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom achromatic pure-Nihility acoustic soundscape & procedural boss music for Temple of Nihility.
 * Every weapon class, stasis law, ritual resonance, boss encounter, and sanctuary ambience has its own
 * bespoke OGG Vorbis asset instead of vanilla placeholder sounds.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
        DeferredRegister.create(Registries.SOUND_EVENT, TempleNihilityMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_RITUAL_CHIME = register("altar_ritual_chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_STRIPPING_COMPLETE = register("altar_stripping_complete");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_PULSE = register("prism_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_DOMAIN_SHIFT = register("boss_domain_shift");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_SLASH = register("void_slash");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_COLLAPSE = register("void_collapse");

    // Bespoke Pure-Nihility Combat, Stasis, Ritual & Boss SFX (Mono 3D)
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_THRUST_PIERCE = register("void_thrust_pierce");
    public static final DeferredHolder<SoundEvent, SoundEvent> DAGGER_PHASE_BLINK = register("dagger_phase_blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREATSWORD_CLEAVE = register("greatsword_cleave");
    public static final DeferredHolder<SoundEvent, SoundEvent> AXE_SHATTER_IMPACT = register("axe_shatter_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> STASIS_LOCK_ON = register("stasis_lock_on");
    public static final DeferredHolder<SoundEvent, SoundEvent> STASIS_DEFLECT_PING = register("stasis_deflect_ping");
    public static final DeferredHolder<SoundEvent, SoundEvent> STASIS_THAW_BURST = register("stasis_thaw_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXISTENCE_ERASURE_PULSE = register("existence_erasure_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> RITUAL_RESONANCE = register("ritual_resonance");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_BEAM_CHARGE = register("boss_beam_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_BEAM_FIRE = register("boss_beam_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> SANCTUARY_CHIME = register("sanctuary_chime");

    // Seamless Stereo Boss Music & Temple Sanctuary Ambience
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_GRAND_ENVOY = register("music_grand_envoy");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_NIHILITY_SAINT = register("music_nihility_saint");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEMPLE_AMBIENCE = register("temple_ambience");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
