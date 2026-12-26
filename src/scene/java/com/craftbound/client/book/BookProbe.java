package com.craftbound.client.book;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.craftbound.Craftbound;
import com.craftbound.client.jei.BookIngredient;
import com.craftbound.client.jei.BookIngredients;
import com.craftbound.client.jei.JeiProbe;
import com.craftbound.client.progression.Progression;
import com.craftbound.client.scene.Element;
import com.craftbound.progression.UnlockKey;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.inputs.RecipeSlotUnderMouse;
import mezz.jei.api.recipe.RecipeIngredientRole;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;

// Reads what the book shows from the same geometry its clicks are answered from.
public final class BookProbe
{
    private static final int SLOT_SEARCH_STEP = 4;

    public static List<String> state(RecipeBookWidget book)
    {
        if (!book.visible)
            return List.of("book closed");
        BookPanel panel = book.panel();
        List<String> state = new ArrayList<>(List.of("book open", "page " + (panel.page() + 1) + "/" + panel.pages()));
        state.add("on page " + (panel.page() + 1));
        if (panel.page() == panel.pages() - 1)
            state.add("on last page");
        if (panel == book.browse)
        {
            state.add("showing " + (book.browse.variantsOpen() ? "variants" : "grid"));
            state.add("search \"" + book.browse.search().getValue() + "\"");
        }
        else
            state.add("showing recipe");
        BookRail rail = panel.rail();
        if (rail.selected >= 0)
            state.add("tab " + tabName(rail.tabs.get(rail.selected)));
        return state;
    }

    // Whether nothing on show is still swelling to say it is new.
    public static boolean settled(RecipeBookWidget book)
    {
        return !book.visible || book.panel() != book.browse
                || book.state.highlights.isEmpty() && book.browse.rail().swelling.isEmpty();
    }

    public static List<Element> elements(RecipeBookWidget book)
    {
        if (!book.visible)
            return List.of();
        List<Element> found = new ArrayList<>();
        found.add(new Element("book", book.geometry.bounds(), "", Element.Owner.PAGE));
        if (book.browse.variantsOpen() && book.panel() == book.browse)
        {
            addVariants(book.browse.variants, found);
            return found;
        }
        if (book.panel() == book.browse)
            addGrid(book, found);
        else
            addRecipe(book, found);
        addRail(book.panel().rail(), found);
        addButton("previous", book.backButton, "", found);
        addButton("next", book.forwardButton, "", found);
        return found;
    }

    // Shows how something is made in one category, as clicking it and then the category's tab would.
    public static boolean show(RecipeBookWidget book, UnlockKey product, String category)
    {
        boolean shown = Progression.displayFor(product)
                .filter(item -> book.showRecipes(item, RecipeIngredientRole.OUTPUT)).isPresent();
        int tab = shown ? JeiProbe.categoriesOf(book.state.recipes.groups()).indexOf(category) : -1;
        if (tab >= 0)
            book.recipe.selectTab(tab, 0);
        return tab >= 0;
    }

    private static void addVariants(VariantsOverlay overlay, List<Element> found)
    {
        for (int i = 0; i < overlay.variants.size(); i++)
        {
            BookIngredient variant = overlay.variants.get(i);
            found.add(Element.ofBook("variant:" + variant.unlockKey().id(), new Rect(overlay.slotX(i), overlay.slotY(i),
                    VariantsOverlay.SLOT, VariantsOverlay.SLOT), variant.displayName()));
        }
    }

    private static void addGrid(RecipeBookWidget book, List<Element> found)
    {
        found.add(Element.ofBook("search", book.geometry.search(), book.browse.search().getValue()));
        if (book.browse.craftable.bound())
            found.add(Element.ofBook("filter", book.geometry.filter(), book.browse.filtering() ? "on" : "off"));

        if (book.state.hint != null)
            found.add(Element.ofBook("hint", book.geometry.body(), book.state.hint.getString()));

        GridPager pager = book.state.pager;
        for (int i = 0; i < pager.shown(); i++)
        {
            List<BookIngredient> entry = book.state.entries.get(pager.first() + i);
            BookIngredient first = entry.get(0);
            String variants = entry.size() > 1 ? ", " + entry.size() + " variants" : "";
            found.add(Element.ofBook("entry:" + first.unlockKey().id(),
                    new Rect(book.geometry.gridX() + GridPager.cellX(i), book.geometry.gridY() + GridPager.cellY(i),
                            GridPager.CELL, GridPager.CELL),
                    first.displayName() + variants + marks(book, book.browse.slotFor(entry))));
        }
    }

    // An entry's slot tells it all: vanilla's sprite, or Craftbound's where the item unlocks more. On a
    // screen that does not say what it can use, nothing is known to be craftable.
    private static String marks(RecipeBookWidget book, ResourceLocation sprite)
    {
        String makeable = sprite.getPath().endsWith("uncraftable") ? ", uncraftable" : ", craftable";
        return (book.browse.craftable.bound() ? makeable : "")
                + (sprite.getNamespace().equals(Craftbound.MODID) ? ", unlocks more" : "");
    }

    private static void addRecipe(RecipeBookWidget book, List<Element> found)
    {
        found.add(Element.ofBook("back", book.geometry.back(), ""));
        found.add(Element.ofBook("title", book.geometry.title(book.place.shown()), ""));
        if (!book.recipe.outputs().isEmpty())
            found.add(Element.ofBook("bookmark", book.geometry.bookmark(book.place.shown()), ""));
        addButton("place", book.place.button, (book.place.button.active ? "enabled: " : "disabled: ")
                + CommonComponents.joinLines(book.place.tooltip).getString().replace("\n", ", "), found);

        IRecipeLayoutDrawable<?> recipe = book.state.recipes.current();
        RecipeViewport view = book.recipe.viewport(recipe);
        Rect page = book.geometry.page();
        found.add(new Element("recipe", drawn(view, recipe.getRectWithBorder()), view.scale() < 1 ? "shrunk" : "",
                Element.Owner.PAGE));
        Set<IRecipeSlotView> missing = book.place.missing(recipe);
        Set<IRecipeSlotDrawable> seen = new LinkedHashSet<>();
        for (int y = page.y(); y < page.bottom(); y += SLOT_SEARCH_STEP)
            for (int x = page.x(); x < page.right(); x += SLOT_SEARCH_STEP)
            {
                int hitX = x;
                int hitY = y;
                recipe.getSlotUnderMouse(view.localX(x), view.localY(y))
                        .map(RecipeSlotUnderMouse::slot)
                        .filter(seen::add)
                        .ifPresent(slot -> found.add(slot(seen.size(), slot, missing.contains(slot),
                                new Rect(hitX, hitY, 1, 1))));
            }
    }

    private static Rect drawn(RecipeViewport view, Rect2i bounds)
    {
        return new Rect(view.originX(), view.originY(), Math.round(bounds.getWidth() * view.scale()),
                Math.round(bounds.getHeight() * view.scale()));
    }

    private static Element slot(int number, IRecipeSlotDrawable slot, boolean missing, Rect hit)
    {
        String shown = slot.getDisplayedIngredient().flatMap(BookIngredients::of)
                .map(ingredient -> ingredient.unlockKey().id())
                .orElse("empty");
        return Element.ofBook("ingredient:" + number, hit, slot.getRole().name().toLowerCase(Locale.ROOT) + " " + shown
                + (missing ? ", missing" : ""));
    }

    private static void addRail(BookRail rail, List<Element> found)
    {
        for (int row = 0; row < rail.layout.visibleTabs(rail.tabs.size()); row++)
        {
            int index = rail.offset + row;
            found.add(Element.ofBook("tab:" + tabName(rail.tabs.get(index)), rail.tabArea(row),
                    index == rail.selected ? "selected" : ""));
        }
        if (rail.layout.paged(rail.tabs.size()))
        {
            found.add(Element.ofBook("tabs-up", rail.upArrow(), ""));
            found.add(Element.ofBook("tabs-down", rail.downArrow(), ""));
        }
    }

    private static String tabName(BookRail.Tab tab)
    {
        return Element.slug(tab.title().getString());
    }

    private static void addButton(String name, AbstractWidget button, String label, List<Element> found)
    {
        if (button.visible)
            found.add(Element.ofBook(name, new Rect(button.getX(), button.getY(), button.getWidth(), button.getHeight()),
                    label));
    }

    private BookProbe() {}
}
