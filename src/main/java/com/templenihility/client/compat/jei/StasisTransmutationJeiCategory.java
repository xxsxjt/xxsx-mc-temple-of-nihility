package com.templenihility.client.compat.jei;

import com.templenihility.TempleNihilityMod;
import com.templenihility.init.ModItems;
import com.templenihility.stasis.StasisTransmutationPolicy;
import com.templenihility.stasis.StasisTransmutationPolicy.IngredientSpec;
import com.templenihility.stasis.StasisTransmutationPolicy.RecipeSpec;
import com.templenihility.stasis.StasisTransmutationPolicy.TriggerMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * JEI category for world-space Stasis Transmutation (停滞凝变):
 * throwing items into any active Void Stasis field (Stasis Anchor or Stasis Lens).
 * Supports both automatic mid-air condensation and thaw-snap multi-item fusion.
 */
public final class StasisTransmutationJeiCategory
        implements IRecipeCategory<StasisTransmutationJeiCategory.TransmutationDisplay> {

    public static final IRecipeType<TransmutationDisplay> TYPE =
        IRecipeType.create(TempleNihilityMod.MOD_ID, "stasis_transmutation", TransmutationDisplay.class);

    public record TransmutationDisplay(
        String id,
        List<ItemStack> inputs,
        ItemStack output,
        double chargeSeconds,
        TriggerMode triggerMode,
        boolean frozenEntitySpeedBonus
    ) {
    }

    private static final int WIDTH = 176;
    private static final int HEIGHT = 76;

    private final IDrawable icon;
    private final IDrawable arrow;

    public StasisTransmutationJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.STASIS_LENS.get());
        this.arrow = guiHelper.getRecipeArrow();
    }

    public static List<TransmutationDisplay> allJeiRecipes() {
        List<TransmutationDisplay> list = new ArrayList<>();
        for (RecipeSpec spec : StasisTransmutationPolicy.allRecipes()) {
            List<ItemStack> inputs = new ArrayList<>();
            boolean valid = true;
            for (IngredientSpec ing : spec.ingredients()) {
                ItemStack stack = resolveStack(ing.itemId(), ing.count());
                if (stack.isEmpty()) {
                    valid = false;
                    break;
                }
                inputs.add(stack);
            }
            ItemStack output = resolveStack(spec.outputItemId(), spec.outputCount());
            if (valid && !output.isEmpty()) {
                list.add(new TransmutationDisplay(
                    spec.id(),
                    List.copyOf(inputs),
                    output,
                    spec.chargeSeconds(),
                    spec.triggerMode(),
                    spec.frozenEntitySpeedBonus()));
            }
        }
        return List.copyOf(list);
    }

    private static ItemStack resolveStack(String itemId, int count) {
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.getValue(id);
        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, Math.max(1, count));
    }

    @Override
    public IRecipeType<TransmutationDisplay> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.templenihility.stasis_transmute.title");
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
    public void setRecipe(IRecipeLayoutBuilder builder, TransmutationDisplay recipe, IFocusGroup focuses) {
        List<ItemStack> inputs = recipe.inputs();
        int count = inputs.size();
        if (count == 1) {
            builder.addInputSlot(32, 14).setStandardSlotBackground().add(inputs.get(0));
        } else if (count == 2) {
            builder.addInputSlot(20, 14).setStandardSlotBackground().add(inputs.get(0));
            builder.addInputSlot(44, 14).setStandardSlotBackground().add(inputs.get(1));
        } else if (count == 3) {
            builder.addInputSlot(20, 4).setStandardSlotBackground().add(inputs.get(0));
            builder.addInputSlot(44, 4).setStandardSlotBackground().add(inputs.get(1));
            builder.addInputSlot(32, 24).setStandardSlotBackground().add(inputs.get(2));
        } else {
            int[][] coords = {{20, 4}, {44, 4}, {20, 24}, {44, 24}};
            for (int i = 0; i < Math.min(count, coords.length); i++) {
                builder.addInputSlot(coords[i][0], coords[i][1])
                    .setStandardSlotBackground()
                    .add(inputs.get(i));
            }
        }
        builder.addOutputSlot(132, 14)
            .setOutputSlotBackground()
            .add(recipe.output());
    }

    @Override
    public void draw(TransmutationDisplay recipe, IRecipeSlotsView slots,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        arrow.draw(graphics, 84, 15);

        String secText = formatSeconds(recipe.chargeSeconds());
        Component modeLine = recipe.triggerMode() == TriggerMode.RELEASE_SNAP
            ? Component.translatable("jei.templenihility.stasis_transmute.snap", secText)
            : Component.translatable("jei.templenihility.stasis_transmute.auto", secText);

        Component detailLine;
        int detailColor;
        if (recipe.frozenEntitySpeedBonus()) {
            detailLine = Component.translatable("jei.templenihility.stasis_transmute.bonus");
            detailColor = 0xFF3E6B78;
        } else if (recipe.triggerMode() == TriggerMode.RELEASE_SNAP) {
            detailLine = Component.translatable("jei.templenihility.stasis_transmute.snap_hint");
            detailColor = 0xFF5D6670;
        } else {
            detailLine = Component.translatable("jei.templenihility.stasis_transmute.auto_hint");
            detailColor = 0xFF6B737C;
        }

        int modeX = Math.max(2, (WIDTH - font.width(modeLine)) / 2);
        int detailX = Math.max(2, (WIDTH - font.width(detailLine)) / 2);
        graphics.text(font, modeLine, modeX, 48, 0xFF3A424A, false);
        graphics.text(font, detailLine, detailX, 60, detailColor, false);
    }

    private static String formatSeconds(double seconds) {
        if (Math.abs(seconds - Math.rint(seconds)) < 1e-6) {
            return Integer.toString((int) Math.rint(seconds));
        }
        return String.format(Locale.ROOT, "%.1f", seconds);
    }
}
