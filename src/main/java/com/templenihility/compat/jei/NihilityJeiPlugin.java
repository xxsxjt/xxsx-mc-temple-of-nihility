package com.templenihility.compat.jei;

import com.templenihility.TempleNihilityMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

@JeiPlugin
public final class NihilityJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "jei_plugin");
    private static final String CLIENT_COMPAT_CLASS = "com.templenihility.client.compat.jei.NihilityJeiClientCompat";

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        invokeClient("registerCategories", IRecipeCategoryRegistration.class, registration);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        invokeClient("registerRecipes", IRecipeRegistration.class, registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        invokeClient("registerRecipeCatalysts", IRecipeCatalystRegistration.class, registration);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        invokeClient("registerGuiHandlers", IGuiHandlerRegistration.class, registration);
    }

    private static <T> void invokeClient(String methodName, Class<T> parameterType, T argument) {
        if (FMLEnvironment.getDist() != Dist.CLIENT) {
            return;
        }
        try {
            Class.forName(CLIENT_COMPAT_CLASS)
                .getMethod(methodName, parameterType)
                .invoke(null, argument);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to invoke client JEI bridge method: " + methodName, exception);
        }
    }
}
