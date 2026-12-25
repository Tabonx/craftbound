package com.craftbound.placement;

import com.craftbound.obtained.PlayerItems;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

// Which recipes a given menu can lay out in its input slots. The client uses this to decide whether
// to offer the place button; the server uses it to reject anything the menu could not handle.
public final class RecipePlacement
{
    // Null for a book type a mod added.
    public static RecipeType<?> recipeTypeFor(RecipeBookType bookType)
    {
        return switch (bookType)
        {
            case CRAFTING -> RecipeType.CRAFTING;
            case FURNACE -> RecipeType.SMELTING;
            case BLAST_FURNACE -> RecipeType.BLASTING;
            case SMOKER -> RecipeType.SMOKING;
            default -> null;
        };
    }

    // What the player can make a recipe from. A furnace keeps what it holds, so an item already
    // smelting, or already smelted, is not something the player still has. Counted the way vanilla's
    // own placement counts, which leaves out damaged, enchanted and renamed stacks.
    public static StackedContents available(Player player, RecipeBookMenu menu)
    {
        StackedContents contents = new StackedContents();
        PlayerItems.craftingPool(player, menu).forEach(contents::accountSimpleStack);
        return contents;
    }

    public static boolean canPlace(RecipeBookMenu menu, RecipeHolder<?> recipe)
    {
        return takes(menu, recipe) && Recipes.fitsMenu(menu, recipe.value());
    }

    // Whether a menu of this kind takes the recipe, whatever the size of its grid. The recipe type must
    // match or the menu would cast it to the wrong type.
    public static boolean takes(RecipeBookMenu menu, RecipeHolder<?> recipe)
    {
        Recipe<?> value = recipe.value();
        return Recipes.hasIngredients(value) && value.getType() == recipeTypeFor(menu.getRecipeBookType());
    }

    private RecipePlacement() {}
}
