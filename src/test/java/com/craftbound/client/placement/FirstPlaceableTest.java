package com.craftbound.client.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.craftbound.client.jei.RecipeGroup;

import mezz.jei.api.gui.IRecipeLayoutDrawable;

import org.junit.jupiter.api.Test;

class FirstPlaceableTest
{
    private static final IRecipeLayoutDrawable<?> BLOCKED = layout();
    private static final IRecipeLayoutDrawable<?> PART = layout();
    private static final IRecipeLayoutDrawable<?> WHOLE = layout();

    @Test
    void takesTheFirstThatWorks()
    {
        assertEquals(Optional.of(WHOLE), firstOf(BLOCKED, WHOLE, PART));
    }

    @Test
    void takesNoOtherRecipeForOnePlacedInPart()
    {
        assertEquals(Optional.empty(), firstOf(BLOCKED, PART, WHOLE));
    }

    @Test
    void takesNoneWhereNoneWorks()
    {
        assertEquals(Optional.empty(), firstOf(BLOCKED));
    }

    private static Optional<IRecipeLayoutDrawable<?>> firstOf(IRecipeLayoutDrawable<?>... recipes)
    {
        return new FakePlacer().firstPlaceable(List.of(new RecipeGroup(null, null, List.of(), List.of(recipes), null)));
    }

    private static IRecipeLayoutDrawable<?> layout()
    {
        return (IRecipeLayoutDrawable<?>) Proxy.newProxyInstance(FirstPlaceableTest.class.getClassLoader(),
                new Class<?>[] {IRecipeLayoutDrawable.class},
                (proxy, method, args) -> method.getName().equals("equals") ? proxy == args[0]
                        : method.getName().equals("hashCode") ? System.identityHashCode(proxy) : null);
    }

    private static final class FakePlacer implements RecipePlacer
    {
        @Override
        public boolean offers(IRecipeLayoutDrawable<?> layout)
        {
            return true;
        }

        @Override
        public boolean canPlace(IRecipeLayoutDrawable<?> layout)
        {
            return Set.of(PART, WHOLE).contains(layout);
        }

        @Override
        public boolean placesPart(IRecipeLayoutDrawable<?> layout)
        {
            return layout == PART;
        }

        @Override
        public void place(IRecipeLayoutDrawable<?> layout, boolean placeAll)
        {
        }

        @Override
        public int menuGroup(List<RecipeGroup> groups)
        {
            return 0;
        }
    }
}
