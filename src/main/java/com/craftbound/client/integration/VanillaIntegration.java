package com.craftbound.client.integration;

import java.util.Objects;
import java.util.Optional;

import com.craftbound.client.placement.CraftableItems;
import com.craftbound.client.placement.GridPlacer;
import com.craftbound.client.placement.RecipePlacer;
import com.craftbound.obtained.PlayerItems;
import com.craftbound.placement.RecipePlacement;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;

final class VanillaIntegration implements BookIntegration
{
    @Override
    public Optional<MenuBinding> bind(AbstractContainerMenu menu, RecipePlacer transfer)
    {
        return menu instanceof RecipeBookMenu recipeBook
                && RecipePlacement.recipeTypeFor(recipeBook.getRecipeBookType()) != null
                ? Optional.of(new MenuBinding(new GridPlacer(recipeBook), () -> CraftableItems.craftableIn(recipeBook),
                        () -> itemsVersion(menu)))
                : Optional.empty();
    }

    // By content, as Inventory.getTimesChanged misses what a number key moves in or out.
    private static int itemsVersion(AbstractContainerMenu menu)
    {
        var player = Minecraft.getInstance().player;
        if (player == null)
            return -1;
        int version = 0;
        for (ItemStack stack : PlayerItems.craftingPool(player, menu))
            version = Objects.hash(version, ItemStack.hashItemAndComponents(stack), stack.getCount());
        return version;
    }
}
