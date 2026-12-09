package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom achromatic acoustic soundscape for Temple of Nihility.
 * Uses variable-range resonant stone, glass, vacuum, and shear tones instead of vanilla placeholders.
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
