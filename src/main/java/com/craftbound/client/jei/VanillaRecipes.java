package com.craftbound.client.jei;

import java.util.List;
import java.util.stream.Stream;

import com.craftbound.placement.Recipes;

import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

// The game's own recipes, read from JEI: since 1.21.2 the client is only told the ones its vanilla
// recipe book has unlocked.
public final class VanillaRecipes
{
    private static final RuntimeScoped<List<RecipeHolder<?>>> CURRENT = new RuntimeScoped<>(VanillaRecipes::read);

    public static List<RecipeHolder<?>> all()
    {
        return CURRENT.get().orElse(List.of());
    }

    private static List<RecipeHolder<?>> read(IJeiRuntime runtime)
    {
        IRecipeManager recipes = runtime.getRecipeManager();
        return recipes.createRecipeCategoryLookup().get()
                .filter(BookCategories::isBrowsable)
                .<Object>flatMap(category -> recipes.createRecipeLookup(category.getRecipeType()).get())
                .<RecipeHolder<?>>mapMulti((recipe, out) ->
                {
                    if (recipe instanceof RecipeHolder<?> holder)
                        out.accept(holder);
                })
                .toList();
    }

    // Some mods' recipes throw when asked for a fixed result.
    public static Stream<Item> resultsOf(RecipeHolder<?> recipe)
    {
        var level = Minecraft.getInstance().level;
        if (level == null)
            return Stream.empty();
        try
        {
            return Recipes.results(recipe.value(), level).stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(ItemStack::getItem);
        }
        catch (RuntimeException e)
        {
            return Stream.empty();
        }
    }

    private VanillaRecipes() {}
}
