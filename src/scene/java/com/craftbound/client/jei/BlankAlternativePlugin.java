package com.craftbound.client.jei;

import java.util.List;

import com.craftbound.Craftbound;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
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

// No recipe of the game or of Create has a slot that is blank in turns, as JEI lets any plugin make.
@JeiPlugin
public final class BlankAlternativePlugin implements IModPlugin
{
    private record Blank() {}

    private static final RecipeType<Blank> TYPE = RecipeType.create(Craftbound.MODID, "blank_alternative", Blank.class);

    @Override
    public ResourceLocation getPluginUid()
    {
        return ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "blank_alternative");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration)
    {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()
                .createDrawableItemStack(new ItemStack(Items.SPONGE))));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration)
    {
        registration.addRecipes(TYPE, List.of(new Blank()));
    }

    private static final class Category extends AbstractRecipeCategory<Blank>
    {
        Category(IDrawable icon)
        {
            super(TYPE, Component.literal("Blank Alternative"), icon, 54, 18);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Blank recipe, IFocusGroup focuses)
        {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStacks(List.of(ItemStack.EMPTY,
                    new ItemStack(Items.NAUTILUS_SHELL), new ItemStack(Items.HEART_OF_THE_SEA), new ItemStack(Items.PRISMARINE_SHARD)));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 37, 1).addItemStack(new ItemStack(Items.SPONGE));
        }
    }
}
