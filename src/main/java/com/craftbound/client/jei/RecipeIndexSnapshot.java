package com.craftbound.client.jei;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.craftbound.progression.RecipeIndex;
import com.craftbound.progression.UnlockKey;

import mezz.jei.api.ingredients.ITypedIngredient;

// Representatives are kept because a key names a fluid and its subtype, not a stack that can be
// drawn. `browsable` is every key the browse grid can show.
public record RecipeIndexSnapshot(RecipeIndex index, Map<UnlockKey, ITypedIngredient<?>> representatives,
        Set<UnlockKey> browsable)
{
    public static final RecipeIndexSnapshot EMPTY = new RecipeIndexSnapshot(RecipeIndex.EMPTY, Map.of(), Set.of());

    public List<BookIngredient> producible(List<BookIngredient> ingredients)
    {
        return ingredients.stream().filter(ingredient -> index.lists(ingredient.unlockKey())).toList();
    }

    public Optional<BookIngredient> displayFor(UnlockKey unlockKey)
    {
        ITypedIngredient<?> typed = representatives.get(unlockKey);
        return typed == null ? Optional.empty() : BookIngredients.of(typed);
    }
}
