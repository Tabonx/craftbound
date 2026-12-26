package com.craftbound.placement;

import java.util.List;
import java.util.Optional;

import com.craftbound.platform.ServerLevels;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;

// The menu places a recipe without asking the player's recipe book; only vanilla's own placement
// packet checks it.
public final class Recipes
{
    public static ResourceLocation id(RecipeHolder<?> recipe)
    {
        return recipe.id().location();
    }

    public static Optional<RecipeHolder<?>> byId(ServerLevel level, ResourceLocation id)
    {
        return level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id));
    }

    // Whether a mod made the recipe up on the client, to show it in JEI. The level no longer holds the
    // server's recipes, so the name tells: JEI asks for a leading slash, and used "jei." before that.
    public static boolean isMadeUp(RecipeHolder<?> recipe, Level level)
    {
        String path = id(recipe).getPath();
        return path.startsWith("/") || path.startsWith("jei.");
    }

    public static List<ItemStack> results(Recipe<?> recipe, Level level)
    {
        ContextMap context = SlotDisplayContext.fromLevel(level);
        return recipe.display().stream()
                .flatMap(display -> display.result().resolveForStacks(context).stream())
                .toList();
    }

    // Special recipes (firework variants, leather dyeing) declare none, so there is nothing to place.
    public static boolean hasIngredients(Recipe<?> recipe)
    {
        return !recipe.isSpecial() && !recipe.placementInfo().isImpossibleToPlace();
    }

    public static boolean fitsMenu(RecipeBookMenu menu, Recipe<?> recipe)
    {
        return recipe.display().stream().allMatch(display -> fits(menu, display));
    }

    // Read off the display, as vanilla's book does. The menu does not check this when placing: a
    // 3x3 recipe sent to the 2x2 grid is laid out cut off, taking its ingredients along.
    private static boolean fits(RecipeBookMenu menu, RecipeDisplay display)
    {
        if (!(menu instanceof AbstractCraftingMenu crafting))
            return true;

        int width = crafting.getGridWidth();
        int height = crafting.getGridHeight();
        return switch (display)
        {
            case ShapedCraftingRecipeDisplay shaped -> shaped.width() <= width && shaped.height() <= height;
            case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients().size() <= width * height;
            default -> true;
        };
    }

    public static void place(ServerPlayer player, RecipeBookMenu menu, RecipeHolder<?> recipe, boolean placeAll)
    {
        menu.handlePlacement(placeAll, player.isCreative(), recipe, ServerLevels.of(player), player.getInventory());
    }

    public static void placeLent(ServerPlayer player, RecipeBookMenu menu, RecipeHolder<?> recipe, boolean placeAll)
    {
        place(player, menu, recipe, placeAll);
    }

    private Recipes() {}
}
