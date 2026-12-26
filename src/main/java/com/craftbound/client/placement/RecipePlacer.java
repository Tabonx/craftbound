package com.craftbound.client.placement;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.craftbound.client.book.RecipeOrder;
import com.craftbound.client.jei.RecipeGroup;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

// Moves a recipe the book shows into the open screen: into the grid on a recipe-book screen, or
// wherever a mod's JEI transfer handler takes it, such as the stock keeper's order.
public interface RecipePlacer
{
    // Whether the place button shows for the recipe at all.
    boolean offers(IRecipeLayoutDrawable<?> layout);

    // Whether placing it would work now. The button greys out otherwise.
    boolean canPlace(IRecipeLayoutDrawable<?> layout);

    void place(IRecipeLayoutDrawable<?> layout, boolean placeAll);

    // Whether placing it now would leave a part of it out.
    default boolean placesPart(IRecipeLayoutDrawable<?> layout)
    {
        return false;
    }

    // The inputs to mark while the button is hovered, and after a click on the greyed one.
    default Set<IRecipeSlotView> missing(IRecipeLayoutDrawable<?> layout)
    {
        return Set.of();
    }

    // What keeps it from being placed, or from being placed whole. Shown on the button.
    default List<Component> problem(IRecipeLayoutDrawable<?> layout)
    {
        return List.of();
    }

    // Drawn over the shown recipe, in its own coordinates, while its missing inputs are marked.
    default void showMissing(GuiGraphics graphics, IRecipeLayoutDrawable<?> layout, int mouseX, int mouseY)
    {
    }

    // The tab a recipe opens on.
    int menuGroup(List<RecipeGroup> groups);

    // What shift-clicking an item places: the first recipe that works now, in the order the book lists
    // them. Where that one would leave a part out there is none, rather than another recipe unasked.
    default Optional<IRecipeLayoutDrawable<?>> firstPlaceable(List<RecipeGroup> groups)
    {
        return groups.stream()
                .flatMap(group -> RecipeOrder.craftableFirst(group.recipes()).stream())
                .filter(layout -> offers(layout) && canPlace(layout))
                .findFirst()
                .filter(layout -> !placesPart(layout));
    }
}
