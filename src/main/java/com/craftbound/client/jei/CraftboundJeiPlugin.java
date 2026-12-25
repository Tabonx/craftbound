package com.craftbound.client.jei;

import com.craftbound.Craftbound;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;

@JeiPlugin
public final class CraftboundJeiPlugin implements IModPlugin
{
    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "jei");

    @Override
    public ResourceLocation getPluginUid()
    {
        return ID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration)
    {
        registration.addGlobalGuiHandler(new JeiOverlayHider());
    }

    //? if <1.21.11 {
    // JEI 19.21 and 20 to 26 take the result slot for the first of the player's own. Once it fills,
    // their handler reports itself broken, and the last hotbar slot is never counted.
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration)
    {
        registration.addRecipeTransferHandler(SmithingMenu.class, MenuType.SMITHING, RecipeTypes.SMITHING,
                0, SmithingMenu.RESULT_SLOT, SmithingMenu.RESULT_SLOT + 1, 36);
    }
    //?}

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime)
    {
        JeiSession.start(jeiRuntime);
    }

    @Override
    public void onRuntimeUnavailable()
    {
        JeiSession.stop();
    }
}
