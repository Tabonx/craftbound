package com.craftbound.client.book;

import java.util.function.BiConsumer;

import com.craftbound.client.jei.VanillaRecipes;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

final class RecipeTabs
{
    static void forEach(BiConsumer<Item, BrowseTab> out)
    {
        for (RecipeHolder<?> holder : VanillaRecipes.all())
        {
            BrowseTab tab = tabOf(holder.value());
            if (tab != null)
                VanillaRecipes.resultsOf(holder).forEach(item -> out.accept(item, tab));
        }
    }

    static BrowseTab tabOf(Recipe<?> recipe)
    {
        if (recipe instanceof CraftingRecipe crafting)
            return BrowseTab.of(crafting.category());
        if (recipe instanceof AbstractCookingRecipe cooking)
            return BrowseTab.of(cooking.category());
        return null;
    }

    private RecipeTabs() {}
}
