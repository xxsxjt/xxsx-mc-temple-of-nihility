package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import com.templenihility.effect.VoidPhaseEffect;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
        DeferredRegister.create(Registries.MOB_EFFECT, TempleNihilityMod.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> INTO_NIHILITY =
        EFFECTS.register("into_nihility", () -> new VoidPhaseEffect(0x8C9196));

    public static final DeferredHolder<MobEffect, MobEffect> MELT_INTO_NIHILITY =
        EFFECTS.register("melt_into_nihility", () -> new VoidPhaseEffect(0xC5C9CC));

    public static final DeferredHolder<MobEffect, MobEffect> HIDDEN_IN_NIHILITY =
        EFFECTS.register("hidden_in_nihility", () -> new VoidPhaseEffect(0x555B61));

    public static final DeferredHolder<MobEffect, MobEffect> STILLNESS =
        EFFECTS.register("stillness", () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xCBD5E1));

    public static final DeferredHolder<MobEffect, MobEffect> ZEROED =
        EFFECTS.register("zeroed", ZeroedEffect::new);

    private static class SimpleEffect extends MobEffect {
        private SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private static final class ZeroedEffect extends SimpleEffect {
        private static final Identifier FLAT_ARMOR_ID =
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "zeroed_flat_armor");

        private ZeroedEffect() {
            super(MobEffectCategory.HARMFUL, 0xF43F5E);
            addAttributeModifier(Attributes.ARMOR,
                Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "zeroed_armor"),
                -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE,
                Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "zeroed_knockback_resistance"),
                -0.35, AttributeModifier.Operation.ADD_VALUE);
        }

        // MobEffect's template map permits only one modifier per attribute. Keep
        // the second armor modifier explicit so neither negative value is lost.
        @Override
        public void createModifiers(int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
            super.createModifiers(amplifier, consumer);
            consumer.accept(Attributes.ARMOR, flatArmor(amplifier));
        }

        @Override
        public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
            super.addAttributeModifiers(attributes, amplifier);
            var armor = attributes.getInstance(Attributes.ARMOR);
            if (armor != null) {
                armor.removeModifier(FLAT_ARMOR_ID);
                armor.addPermanentModifier(flatArmor(amplifier));
            }
        }

        @Override
        public void removeAttributeModifiers(AttributeMap attributes) {
            super.removeAttributeModifiers(attributes);
            var armor = attributes.getInstance(Attributes.ARMOR);
            if (armor != null) {
                armor.removeModifier(FLAT_ARMOR_ID);
            }
        }

        private static AttributeModifier flatArmor(int amplifier) {
            return new AttributeModifier(FLAT_ARMOR_ID, -6.0 * (amplifier + 1.0),
                AttributeModifier.Operation.ADD_VALUE);
        }
    }

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }

    private ModEffects() {
    }
}
