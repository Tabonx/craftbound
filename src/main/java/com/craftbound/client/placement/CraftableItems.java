package com.craftbound.client.placement;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.craftbound.client.jei.VanillaRecipes;
import com.craftbound.obtained.PlayerItems;
import com.craftbound.placement.RecipePlacement;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

// Ignores progression: the grid it filters has already dropped everything still locked.
public final class CraftableItems
{
    private static int unlocksVersion = 0;

    public static void unlocksChanged()
    {
        unlocksVersion++;
    }

    // By content, as Inventory.getTimesChanged misses what a number key moves in or out.
    public static int version(AbstractContainerMenu menu)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return -1;
        int version = unlocksVersion;
        for (ItemStack stack : PlayerItems.craftingPool(player, menu))
            version = Objects.hash(version, ItemStack.hashItemAndComponents(stack), stack.getCount());
        return version;
    }

    public static Set<Item> craftableIn(RecipeBookMenu menu)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return Set.of();

        StackedContents contents = RecipePlacement.available(player, menu);
        // The game rule only binds crafting: a furnace smelts what the player has not unlocked too.
        boolean limited = player.getDoLimitedCrafting() && menu.getRecipeBookType() == RecipeBookType.CRAFTING;
        return madeBy(recipe -> RecipePlacement.canPlace(menu, recipe)
                && contents.canCraft(recipe.value(), null)
                && (!limited || VanillaPlacement.knows(player, recipe)));
    }

    public static Set<Item> madeBy(Predicate<RecipeHolder<?>> craftable)
    {
        return VanillaRecipes.all().stream()
                .filter(craftable)
                .flatMap(VanillaRecipes::resultsOf)
                .collect(Collectors.toSet());
    }

    private CraftableItems() {}
}
