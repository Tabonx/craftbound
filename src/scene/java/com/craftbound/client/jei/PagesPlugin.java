package com.craftbound.client.jei;

import java.util.List;

import com.craftbound.Craftbound;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

// What mods tell about items nobody makes: a mob's drops, as Just Enough Resources lists them, and an
// information page, as Farmer's Delight writes for its wild crops.
@JeiPlugin
public final class PagesPlugin implements IModPlugin
{
    private record Drops() {}

    private static final RecipeType<Drops> TYPE = RecipeType.create(Craftbound.MODID, "drops", Drops.class);

    @Override
    public ResourceLocation getPluginUid()
    {
        return ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "pages");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration)
    {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()
                .createDrawableItemStack(new ItemStack(Items.ROTTEN_FLESH))));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration)
    {
        registration.addRecipes(TYPE, List.of(new Drops()));
        registration.addIngredientInfo(new ItemStack(Items.TOTEM_OF_UNDYING), VanillaTypes.ITEM_STACK,
                Component.literal("Evokers carry it in woodland mansions and raids."));
    }

    private static final class Category extends AbstractRecipeCategory<Drops>
    {
        Category(IDrawable icon)
        {
            super(TYPE, Component.literal("Drops"), icon, 54, 18);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Drops recipe, IFocusGroup focuses)
        {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 1, 1).addItemStack(new ItemStack(Items.ROTTEN_FLESH));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 37, 1).addItemStack(new ItemStack(Items.GHAST_TEAR));
        }
    }
}
