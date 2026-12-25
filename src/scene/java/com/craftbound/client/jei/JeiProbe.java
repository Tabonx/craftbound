package com.craftbound.client.jei;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.craftbound.progression.RecipeNode;
import com.craftbound.progression.UnlockKey;
import com.google.common.collect.Table;

import net.minecraft.world.inventory.AbstractContainerMenu;

public final class JeiProbe
{
    // Every menu some mod registered a recipe transfer for. JEI answers only for a menu it is handed.
    @SuppressWarnings("unchecked")
    public static Set<Class<? extends AbstractContainerMenu>> menusTakingRecipes()
    {
        Object transfers = JeiSession.runtime().orElseThrow().getRecipeTransferManager();
        try
        {
            var handlers = transfers.getClass().getDeclaredField("recipeTransferHandlers");
            handlers.setAccessible(true);
            return ((Table<Class<? extends AbstractContainerMenu>, ?, ?>) handlers.get(transfers)).rowKeySet();
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException("JEI keeps its transfer handlers elsewhere now", e);
        }
    }

    // For each category something it makes, from the recipe with the most inputs.
    public static Map<String, UnlockKey> productOfEachCategory()
    {
        Map<String, UnlockKey> products = new TreeMap<>();
        Comparator<RecipeNode> size = Comparator.comparingInt(node -> node.inputSlots().size());
        RecipeIndexBuilder.current().orElseThrow().index().byCategory().forEach((category, nodes) ->
                nodes.values().stream().filter(node -> !node.outputKeys().isEmpty())
                        .max(size.thenComparing(node -> firstOutput(node).toString()))
                        .ifPresent(node -> products.put(category, firstOutput(node))));
        return products;
    }

    private static UnlockKey firstOutput(RecipeNode node)
    {
        return node.outputKeys().stream().min(Comparator.comparing(UnlockKey::toString)).orElseThrow();
    }

    public static List<String> categoriesOf(List<RecipeGroup> groups)
    {
        return groups.stream().map(group -> group.category().getRecipeType().getUid().toString()).toList();
    }

    private JeiProbe() {}
}
