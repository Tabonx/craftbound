package com.craftbound.placement;

import java.util.List;
import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

// The menu places a recipe only when the player's recipe book holds it.
public final class Recipes
{
    public static ResourceLocation id(RecipeHolder<?> recipe)
    {
        return recipe.id();
    }

    public static Optional<RecipeHolder<?>> byId(ServerLevel level, ResourceLocation id)
    {
        return level.getRecipeManager().byKey(id);
    }

    // Whether a mod made the recipe up on the client, to show it in JEI.
    public static boolean isMadeUp(RecipeHolder<?> recipe, Level level)
    {
        return level.getRecipeManager().byKey(recipe.id()).isEmpty();
    }

    public static List<ItemStack> results(Recipe<?> recipe, Level level)
    {
        return List.of(recipe.getResultItem(level.registryAccess()));
    }

    // Special recipes (firework variants, leather dyeing) declare none, so there is nothing to place.
    public static boolean hasIngredients(Recipe<?> recipe)
    {
        return !recipe.isSpecial();
    }

    public static boolean fitsMenu(RecipeBookMenu menu, Recipe<?> recipe)
    {
        return recipe.canCraftInDimensions(menu.getGridWidth(), menu.getGridHeight());
    }

    public static void place(ServerPlayer player, RecipeBookMenu menu, RecipeHolder<?> recipe, boolean placeAll)
    {
        menu.handlePlacement(placeAll, recipe, player);
    }

    // The add and remove are the recipe book's silent ones: the client hears of neither, so no toast
    // shows and the client's vanilla book never lists the lent recipe.
    public static void placeLent(ServerPlayer player, RecipeBookMenu menu, RecipeHolder<?> recipe, boolean placeAll)
    {
        player.getRecipeBook().add(recipe);
        try
        {
            place(player, menu, recipe, placeAll);
        }
        finally
        {
            player.getRecipeBook().remove(recipe);
        }
    }

    private Recipes() {}
}
