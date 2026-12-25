package com.craftbound.client.integration;

import java.util.Objects;
import java.util.Optional;

import com.craftbound.client.placement.CraftableItems;
import com.craftbound.client.placement.GridPlacer;
import com.craftbound.client.placement.RecipePlacer;
import com.craftbound.obtained.PlayerItems;
import com.craftbound.placement.RecipePlacement;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;

final class VanillaIntegration implements BookIntegration
{
    @Override
    public Optional<MenuBinding> bind(AbstractContainerMenu menu, RecipePlacer transfer)
    {
        return menu instanceof RecipeBookMenu recipeBook
                && RecipePlacement.recipeTypeFor(recipeBook.getRecipeBookType()) != null
                ? Optional.of(new MenuBinding(new GridPlacer(recipeBook), () -> CraftableItems.craftableIn(recipeBook),
                        () -> itemsVersion(menu), filterName(recipeBook.getRecipeBookType())))
                : Optional.empty();
    }

    private static Component filterName(RecipeBookType bookType)
    {
        return switch (bookType)
        {
            case FURNACE -> Component.translatable("gui.recipebook.toggleRecipes.smeltable");
            case BLAST_FURNACE -> Component.translatable("gui.recipebook.toggleRecipes.blastable");
            case SMOKER -> Component.translatable("gui.recipebook.toggleRecipes.smokable");
            default -> MenuBinding.CRAFTABLE;
        };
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
