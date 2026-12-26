package com.craftbound.client.placement;

import java.util.List;
import java.util.Set;

import com.craftbound.client.jei.RecipeGroup;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

// JEI makes recipes up to show what a special one does, such as an arrow tipped with each potion. The
// server knows none of them by name, so JEI's own transfer moves their items instead.
public record MadeUpRecipePlacer(GridPlacer grid, RecipePlacer transfer) implements RecipePlacer
{
    private RecipePlacer placerOf(IRecipeLayoutDrawable<?> layout)
    {
        return grid.isMadeUp(layout) ? transfer : grid;
    }

    @Override
    public boolean offers(IRecipeLayoutDrawable<?> layout)
    {
        return placerOf(layout).offers(layout);
    }

    @Override
    public boolean canPlace(IRecipeLayoutDrawable<?> layout)
    {
        return placerOf(layout).canPlace(layout);
    }

    @Override
    public boolean placesPart(IRecipeLayoutDrawable<?> layout)
    {
        return placerOf(layout).placesPart(layout);
    }

    @Override
    public void place(IRecipeLayoutDrawable<?> layout, boolean placeAll)
    {
        placerOf(layout).place(layout, placeAll);
    }

    @Override
    public Set<IRecipeSlotView> missing(IRecipeLayoutDrawable<?> layout)
    {
        return placerOf(layout).missing(layout);
    }

    @Override
    public List<Component> problem(IRecipeLayoutDrawable<?> layout)
    {
        return placerOf(layout).problem(layout);
    }

    @Override
    public void showMissing(GuiGraphics graphics, IRecipeLayoutDrawable<?> layout, int mouseX, int mouseY)
    {
        placerOf(layout).showMissing(graphics, layout, mouseX, mouseY);
    }

    @Override
    public int menuGroup(List<RecipeGroup> groups)
    {
        return grid.menuGroup(groups);
    }
}
