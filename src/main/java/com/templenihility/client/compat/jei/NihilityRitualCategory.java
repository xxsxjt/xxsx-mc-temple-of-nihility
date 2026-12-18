package com.templenihility.client.compat.jei;

import com.templenihility.init.ModBlocks;
import com.templenihility.ritual.NihilityRitualRecipe;
import java.util.function.Supplier;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class NihilityRitualCategory implements IRecipeCategory<RecipeHolder<NihilityRitualRecipe>> {
    public static final Supplier<IRecipeHolderType<NihilityRitualRecipe>> TYPE =
        IRecipeHolderType.createDeferred(com.templenihility.init.ModRecipes.NIHILITY_RITUAL_TYPE);

    private static final int WIDTH = 148;
    private static final int HEIGHT = 56;

    private final IDrawable icon;
    private final IDrawable arrow;

    public NihilityRitualCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModBlocks.NIHILITY_ALTAR.get());
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public IRecipeType<RecipeHolder<NihilityRitualRecipe>> getRecipeType() {
        return TYPE.get();
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.templenihility.ritual.title");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<NihilityRitualRecipe> holder,
                          IFocusGroup focuses) {
        NihilityRitualRecipe recipe = holder.value();
        builder.addInputSlot(10, 16)
            .setStandardSlotBackground()
            .add(recipe.input());
        builder.addOutputSlot(118, 16)
            .setOutputSlotBackground()
            .add(recipe.result());
    }

    @Override
    public void draw(RecipeHolder<NihilityRitualRecipe> holder, IRecipeSlotsView slots,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        NihilityRitualRecipe recipe = holder.value();
        var font = Minecraft.getInstance().font;
        arrow.draw(graphics, 62, 17);
        graphics.text(font, Component.literal("x" + recipe.inputCount()), 32, 21, 0xFF60686A, false);

        Component tierComp = Component.translatable("jei.templenihility.ritual.tier", recipe.minTier());
        Component energyComp = Component.translatable("jei.templenihility.ritual.energy", recipe.energyCost());
        graphics.text(font, tierComp, 6, 42, 0xFF60686A, false);
        graphics.text(font, energyComp, WIDTH - 6 - font.width(energyComp), 42, 0xFF52777A, false);
    }
}
