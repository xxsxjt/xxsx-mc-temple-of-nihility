package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class ModTags {
    private ModTags() {
    }

    public static final class Items {
        public static final TagKey<Item> STILLSTONE_REPAIR_MATERIALS = tag("stillstone_repair_materials");
        public static final TagKey<Item> NIHILITY_REPAIR_MATERIALS = tag("nihility_repair_materials");

        private Items() {
        }

        private static TagKey<Item> tag(String name) {
            return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, name));
        }
    }

    public static final class Blocks {
        public static final TagKey<Block> INCORRECT_FOR_STILLSTONE_TOOL = tag("incorrect_for_stillstone_tool");
        public static final TagKey<Block> INCORRECT_FOR_RIFT_TOOL = tag("incorrect_for_rift_tool");
        public static final TagKey<Block> INCORRECT_FOR_NIHILITY_TOOL = tag("incorrect_for_nihility_tool");

        private Blocks() {
        }

        private static TagKey<Block> tag(String name) {
            return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, name));
        }
    }

    public static final class Structures {
        public static final TagKey<Structure> NIHILITY_LANDMARKS = TagKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "nihility_landmarks"));

        private Structures() {
        }
    }

    public static final class EntityTypes {
        public static final TagKey<EntityType<?>> ACTION_INTERRUPT_IMMUNE = tag("action_interrupt_immune");

        private EntityTypes() {
        }

        private static TagKey<EntityType<?>> tag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, name));
        }
    }
}
