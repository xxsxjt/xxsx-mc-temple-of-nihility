package com.templenihility.compat.jei;

import com.templenihility.TempleNihilityMod;
import com.templenihility.client.NihilityClientRecipes;
import com.templenihility.client.screen.NihilityTerminalScreen;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class NihilityJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
            new NihilityRitualCategory(guiHelper),
            new AltarStrippingJeiCategory(guiHelper),
            new StasisTransmutationJeiCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(new ItemStack(ModItems.NIHILITY_GUIDE.get()),
            Component.translatable("jei.templenihility.guide.0").withStyle(ChatFormatting.DARK_AQUA),
            Component.translatable("jei.templenihility.guide.1").withStyle(ChatFormatting.GRAY),
            Component.translatable("jei.templenihility.guide.2").withStyle(ChatFormatting.AQUA));
        registration.addItemStackInfo(new ItemStack(ModBlocks.NIHILITY_TRANSPORT_CORE.get()),
            Component.translatable("jei.templenihility.transport.0").withStyle(ChatFormatting.DARK_AQUA),
            Component.translatable("jei.templenihility.transport.1").withStyle(ChatFormatting.GRAY),
            Component.translatable("jei.templenihility.transport.2").withStyle(ChatFormatting.AQUA));

        // Zeroing Altar renewable vanilla-to-nihility transmutation & progression loop
        registration.addItemStackInfo(new ItemStack(ModBlocks.NIHILITY_ALTAR.get()),
            Component.translatable("jei.templenihility.altar.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.altar.1").withStyle(ChatFormatting.GRAY));
        // 4-Stage Altar Stripping Ritual & Zero Pendulum
        registration.addItemStackInfo(new ItemStack(ModItems.ZERO_PENDULUM.get()),
            Component.translatable("jei.templenihility.zero_pendulum.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.zero_pendulum.1").withStyle(ChatFormatting.GRAY));

        // T4/T5 Repeatable Boss Summoners, Exclusive Drops & Endgame Relics
        registration.addItemStackInfo(new ItemStack(ModItems.ENVOY_EDICT.get()),
            Component.translatable("jei.templenihility.envoy_edict.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.envoy_edict.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.ORDER_ASTROLABE_CORE.get()),
            Component.translatable("jei.templenihility.order_astrolabe_core.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.order_astrolabe_core.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.SAINT_COVENANT.get()),
            Component.translatable("jei.templenihility.saint_covenant.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.saint_covenant.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.SAINT_HEART.get()),
            Component.translatable("jei.templenihility.saint_heart.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.saint_heart.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.TERMINUS_HALO_SHARD.get()),
            Component.translatable("jei.templenihility.terminus_halo_shard.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.terminus_halo_shard.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.COLLAPSE_SIGIL.get()),
            Component.translatable("jei.templenihility.collapse_sigil.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.collapse_sigil.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModBlocks.SAINT_HALO_TROPHY.get()),
            Component.translatable("jei.templenihility.saint_halo_trophy.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.saint_halo_trophy.1").withStyle(ChatFormatting.GRAY));

        // Dual-Axis Foundational Material Compression (Avaritia-inspired balance)
        registration.addItemStackInfo(new ItemStack(ModItems.VOID_FORGED_ALLOY.get()),
            Component.translatable("jei.templenihility.void_forged_alloy.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.void_forged_alloy.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.COMPRESSED_MATTER_MATRIX.get()),
            Component.translatable("jei.templenihility.compressed_matter_matrix.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.compressed_matter_matrix.1").withStyle(ChatFormatting.GRAY));

        // Interactive Void Energy Stations (GUI + 4-tier world charge state)
        registration.addItemStackInfo(new ItemStack(ModBlocks.NIHILITY_ENERGY_CELL.get()),
            Component.translatable("jei.templenihility.energy_cell.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.energy_cell.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModBlocks.NIHILITY_ENERGY_PRISM.get()),
            Component.translatable("jei.templenihility.energy_prism.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.energy_prism.1").withStyle(ChatFormatting.GRAY));

        registration.addRecipes(NihilityRitualCategory.TYPE.get(), NihilityClientRecipes.rituals());
        registration.addItemStackInfo(new ItemStack(ModItems.COMPRESSED_MATTER_MATRIX.get()),
            Component.translatable("jei.templenihility.law_vessel.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.law_vessel.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.NIHILITY_SINGULARITY.get()),
            Component.translatable("jei.templenihility.zero_state_imprint.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.zero_state_imprint.1").withStyle(ChatFormatting.GRAY));
        registration.addRecipes(AltarStrippingJeiCategory.TYPE,
            List.of(
                AltarStrippingJeiCategory.StrippingRecipe.defaultZeroPendulum(),
                AltarStrippingJeiCategory.StrippingRecipe.zeroStateImprint()));
        registration.addItemStackInfo(new ItemStack(ModBlocks.STASIS_ANCHOR.get()),
            Component.translatable("jei.templenihility.stasis_anchor.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.stasis_anchor.1").withStyle(ChatFormatting.GRAY));
        registration.addItemStackInfo(new ItemStack(ModItems.STASIS_LENS.get()),
            Component.translatable("jei.templenihility.stasis_lens.0").withStyle(ChatFormatting.WHITE),
            Component.translatable("jei.templenihility.stasis_lens.1").withStyle(ChatFormatting.GRAY));
        registration.addRecipes(StasisTransmutationJeiCategory.TYPE,
            StasisTransmutationJeiCategory.allJeiRecipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(NihilityRitualCategory.TYPE.get(), ModBlocks.NIHILITY_ALTAR.get());
        registration.addCraftingStation(AltarStrippingJeiCategory.TYPE, ModBlocks.NIHILITY_ALTAR.get());
        registration.addCraftingStation(StasisTransmutationJeiCategory.TYPE, ModBlocks.STASIS_ANCHOR.get());
        registration.addCraftingStation(StasisTransmutationJeiCategory.TYPE, ModItems.STASIS_LENS.get());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(NihilityTerminalScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(NihilityTerminalScreen screen) {
                return List.of(new Rect2i(screen.getLeftPos(), screen.getTopPos(), screen.getImageWidth(), 44));
            }

            @Override
            public java.util.Optional<? extends mezz.jei.api.runtime.IClickableIngredient<?>> getClickableIngredientUnderMouse(
                    mezz.jei.api.gui.builder.IClickableIngredientFactory factory,
                    NihilityTerminalScreen screen,
                    double mouseX,
                    double mouseY) {
                return screen.getJeiIngredientUnderMouse(mouseX, mouseY)
                    .flatMap(stack -> factory.createBuilder(stack).buildWithArea(screen.getJeiSlotArea(mouseX, mouseY)));
            }
        });
        registration.addGhostIngredientHandler(NihilityTerminalScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(NihilityTerminalScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
                java.util.Optional<ItemStack> stack = ingredient.getItemStack();
                if (stack.isEmpty()) {
                    return List.of();
                }
                Rect2i searchArea = screen.getSearchAreaForJei();
                return List.of(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return searchArea;
                    }

                    @Override
                    public void accept(I ignored) {
                        screen.searchFromJei(stack.get());
                    }
                });
            }

            @Override
            public void onComplete() {
            }
        });
    }
}
