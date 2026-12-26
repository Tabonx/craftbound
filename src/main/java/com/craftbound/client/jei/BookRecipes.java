package com.craftbound.client.jei;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IScalableDrawable;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;

public final class BookRecipes
{
    private static final IScalableDrawable NO_CARD = (graphics, x, y, width, height) -> { };

    public static List<RecipeGroup> groupsFor(BookIngredient ingredient, RecipeIngredientRole role, RecipeGate gate)
    {
        return JeiSession.runtime().map(runtime -> groupsFor(runtime, ingredient, role, gate)).orElse(List.of());
    }

    private static List<RecipeGroup> groupsFor(IJeiRuntime runtime, BookIngredient ingredient,
            RecipeIngredientRole role, RecipeGate gate)
    {
        IRecipeManager recipes = runtime.getRecipeManager();
        IFocusFactory focusFactory = runtime.getJeiHelpers().getFocusFactory();
        // As in JEI, what an ingredient is used for includes what is made in it.
        List<IFocus<?>> asked = List.of(focus(focusFactory, role, ingredient.typed()));
        List<IFocus<?>> station = role == RecipeIngredientRole.INPUT
                ? List.of(focus(focusFactory, RecipeIngredientRole.CATALYST, ingredient.typed()))
                : List.of();
        List<IFocus<?>> focuses = Stream.concat(asked.stream(), station.stream()).toList();
        IFocusGroup group = focusFactory.createFocusGroup(focuses);

        return categoriesFor(recipes, focuses)
                .filter(category -> gate.isCategoryUnlocked(category.getRecipeType().getUid().toString()))
                .map(category -> groupOf(runtime, category, asked, station, group, gate))
                .filter(found -> !found.isEmpty())
                .toList();
    }

    // Lazy: a whole category can hold thousands of recipes, so only the one viewed is laid out.
    public static List<Supplier<IRecipeLayoutDrawable<?>>> allIn(RecipeGroup group, RecipeGate gate)
    {
        return JeiSession.runtime().map(runtime -> recipeSuppliers(runtime, group.category(), gate)).orElse(List.of());
    }

    private static <T> List<Supplier<IRecipeLayoutDrawable<?>>> recipeSuppliers(IJeiRuntime runtime,
            IRecipeCategory<T> category, RecipeGate gate)
    {
        IFocusGroup noFocus = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        return unlocked(runtime, category, List.of(), gate)
                .<Supplier<IRecipeLayoutDrawable<?>>>map(recipe -> () -> layout(runtime, category, recipe, noFocus, gate))
                .toList();
    }

    private static <T> Stream<T> unlocked(IJeiRuntime runtime, IRecipeCategory<T> category, List<IFocus<?>> focuses,
            RecipeGate gate)
    {
        String categoryUid = category.getRecipeType().getUid().toString();
        return runtime.getRecipeManager().createRecipeLookup(category.getRecipeType())
                .limitFocus(focuses)
                .get()
                .filter(recipe -> gate.isRecipeUnlocked(categoryUid, recipe));
    }

    private static List<String> stationsOf(IRecipeManager recipes, IIngredientManager manager,
            IRecipeCategory<?> category, RecipeGate gate)
    {
        return recipes.createRecipeCatalystLookup(category.getRecipeType())
                .get()
                .filter(station -> BookIngredient.itemIdOf(station).map(gate::isDiscovered).orElse(true))
                .map(station -> nameOf(manager, station))
                .distinct()
                .toList();
    }

    private static <V> String nameOf(IIngredientManager manager, ITypedIngredient<V> typed)
    {
        return manager.getIngredientHelper(typed.getType()).getDisplayName(typed.getIngredient());
    }

    // Falls back to the first catalyst, as JEI does.
    private static RecipeGroup.Icon iconFor(IRecipeManager recipes, IIngredientManager manager,
            IRecipeCategory<?> category)
    {
        IDrawable icon = category.getIcon();
        if (icon != null)
            return icon::draw;

        return recipes.createRecipeCatalystLookup(category.getRecipeType())
                .get()
                .findFirst()
                .map(catalyst -> catalystIcon(manager, catalyst))
                .orElse((graphics, x, y) -> { });
    }

    private static <V> RecipeGroup.Icon catalystIcon(IIngredientManager manager, ITypedIngredient<V> catalyst)
    {
        var renderer = manager.getIngredientRenderer(catalyst.getType());
        V ingredient = catalyst.getIngredient();
        return (graphics, x, y) -> renderer.render(graphics, ingredient, x, y);
    }

    private static Stream<IRecipeCategory<?>> categoriesFor(IRecipeManager recipes, List<IFocus<?>> focuses)
    {
        return recipes.createRecipeCategoryLookup()
                .limitFocus(focuses)
                .get()
                .filter(BookCategories::isBrowsable);
    }

    private static <V> IFocus<V> focus(IFocusFactory focusFactory, RecipeIngredientRole role,
            ITypedIngredient<V> typed)
    {
        return focusFactory.createFocus(role, typed);
    }

    private static <T> RecipeGroup groupOf(IJeiRuntime runtime, IRecipeCategory<T> category,
            List<IFocus<?>> asked, List<IFocus<?>> station, IFocusGroup group, RecipeGate gate)
    {
        Set<T> direct = unlocked(runtime, category, asked, gate).collect(Collectors.toCollection(LinkedHashSet::new));
        Stream<T> made = station.isEmpty() ? Stream.empty() : unlocked(runtime, category, station, gate);
        return new RecipeGroup(category, category.getTitle(),
                stationsOf(runtime.getRecipeManager(), runtime.getIngredientManager(), category, gate),
                direct.stream()
                        .<IRecipeLayoutDrawable<?>>map(recipe -> layout(runtime, category, recipe, group, gate))
                        .toList(),
                made.filter(recipe -> !direct.contains(recipe))
                        .<Supplier<IRecipeLayoutDrawable<?>>>map(recipe -> () -> layout(runtime, category, recipe, group, gate))
                        .toList(),
                iconFor(runtime.getRecipeManager(), runtime.getIngredientManager(), category));
    }

    private static <T> IRecipeLayoutDrawable<T> layout(IJeiRuntime runtime, IRecipeCategory<T> category,
            T recipe, IFocusGroup group, RecipeGate gate)
    {
        IRecipeManager recipes = runtime.getRecipeManager();
        IRecipeLayoutDrawable<T> layout = bareLayout(recipes, category, recipe, group);
        if (!gate.narrowsSlots())
            return layout;

        IIngredientManager manager = runtime.getIngredientManager();
        List<List<ITypedIngredient<?>>> slots = layout.getRecipeSlotsView()
                .getSlotViews(RecipeIngredientRole.INPUT).stream()
                .map(slot -> slot.getAllIngredients().toList())
                .toList();
        HeldFocus.Narrowing<ITypedIngredient<?>> narrowing = HeldFocus.of(slots,
                typed -> gate.hasInput(BookIngredient.unlockKey(manager, typed), BookIngredient.itemIdOf(typed)));
        if (!narrowing.narrowed())
            return layout;

        IFocusFactory focusFactory = runtime.getJeiHelpers().getFocusFactory();
        List<IFocus<?>> focuses = new ArrayList<>(group.getAllFocuses());
        narrowing.focuses().forEach(typed -> focuses.add(focus(focusFactory, RecipeIngredientRole.INPUT, typed)));
        return bareLayout(recipes, category, recipe, focusFactory.createFocusGroup(focuses));
    }

    // Without the card JEI draws around a recipe: the book's page is the background.
    static <T> IRecipeLayoutDrawable<T> bareLayout(IRecipeManager recipes, IRecipeCategory<T> category,
            T recipe, IFocusGroup group)
    {
        IRecipeCategory<T> page = InformationPage.replacing(category, group);
        return recipes.createRecipeLayoutDrawable(page, recipe, group, NO_CARD, 0)
                .orElseGet(() -> recipes.createRecipeLayoutDrawableOrShowError(page, recipe, group));
    }

    private BookRecipes() {}
}
