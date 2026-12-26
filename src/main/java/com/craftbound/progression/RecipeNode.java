package com.craftbound.progression;

import java.util.List;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;

// `group` is the recipe's vanilla recipe-book group, scoped by category, or empty. Recipes sharing
// one are variants of each other, such as the chest boat in every wood.
//
// `stations` are the machines this one recipe needs, all of them, beside its category's.
public record RecipeNode(String categoryUid, List<InputSlot> inputSlots, Set<UnlockKey> outputKeys, String group,
        Set<ResourceLocation> stations)
{
    public RecipeNode(String categoryUid, List<InputSlot> inputSlots, Set<UnlockKey> outputKeys)
    {
        this(categoryUid, inputSlots, outputKeys, "", Set.of());
    }
}
