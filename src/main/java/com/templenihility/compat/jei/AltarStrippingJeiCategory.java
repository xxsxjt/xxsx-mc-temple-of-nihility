package com.templenihility.compat.jei;

import com.templenihility.TempleNihilityMod;
import com.templenihility.init.ModBlocks;
import com.templenihility.init.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category documenting the 4-stage world-space Altar Stripping Ritual
 * (Sneak + Right-Click Nihility Altar with a Nihility Core -> Zero Pendulum).
 */
public final class AltarStrippingJeiCategory implements IRecipeCategory<AltarStrippingJeiCategory.StrippingRecipe> {
    public static final IRecipeType<StrippingRecipe> TYPE =
        IRecipeType.create(TempleNihilityMod.MOD_ID, "altar_stripping", StrippingRecipe.class);

    public record StrippingRecipe(ItemStack catalyst, ItemStack result, int durationSeconds) {
        public static StrippingRecipe defaultZeroPendulum() {
            return new StrippingRecipe(
                new ItemStack(ModItems.NIHILITY_CORE.get()),
                new ItemStack(ModItems.ZERO_PENDULUM.get()),
                9);
        }
    }

    private final IDrawable icon;
    private final IDrawable arrow;

    public AltarStrippingJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.ZERO_PENDULUM.get());
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public IRecipeType<StrippingRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.templenihility.stripping.title");
    }

    @Override
    public int getWidth() {
        return 146;
    }

    @Override
    public int getHeight() {
        return 62;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, StrippingRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(8, 16)
            .setStandardSlotBackground()
            .add(recipe.catalyst());
        builder.addInputSlot(56, 16)
            .setStandardSlotBackground()
            .add(new ItemStack(ModBlocks.NIHILITY_ALTAR.get()));
        builder.addOutputSlot(120, 16)
            .setOutputSlotBackground()
            .add(recipe.result());
    }

    @Override
    public void draw(StrippingRecipe recipe, IRecipeSlotsView slots,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.text(font, Component.literal("+"), 36, 20, 0xFF60686A, false);
        arrow.draw(graphics, 84, 17);
        graphics.text(font,
            Component.translatable("jei.templenihility.stripping.hint", recipe.durationSeconds()),
            4, 40, 0xFF525860, false);
        graphics.text(font,
            Component.translatable("jei.templenihility.stripping.stages"),
            4, 51, 0xFF6E7680, false);
    }
}
