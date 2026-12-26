package com.craftbound.client.integration;

import java.util.Optional;

import com.craftbound.client.placement.CraftableItems;
import com.craftbound.client.placement.GridPlacer;
import com.craftbound.client.placement.MadeUpRecipePlacer;
import com.craftbound.client.placement.RecipePlacer;
import com.craftbound.placement.RecipePlacement;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;

final class VanillaIntegration implements BookIntegration
{
    @Override
    public Optional<MenuBinding> bind(AbstractContainerMenu menu, RecipePlacer transfer)
    {
        return menu instanceof RecipeBookMenu recipeBook
                && RecipePlacement.recipeTypeFor(recipeBook.getRecipeBookType()) != null
                ? Optional.of(new MenuBinding(new MadeUpRecipePlacer(new GridPlacer(recipeBook), transfer),
                        () -> CraftableItems.craftableIn(recipeBook), () -> CraftableItems.version(menu),
                        filterName(recipeBook.getRecipeBookType()),
                        recipeBook.getRecipeBookType() != RecipeBookType.CRAFTING))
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
}
