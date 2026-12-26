package com.craftbound.progression;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.resources.ResourceLocation;

// Every recipe in the game reduced to RecipeNodes, plus each category's catalysts (its
// workstations) so a category can be gated on owning the machine.
//
// Nodes are grouped by category first and only then keyed by the recipe object, because one recipe
// object belongs to several categories: Create re-lists ordinary shaped recipes under its own
// Automatic Shaped Crafting. A single recipe-keyed map would let the mechanical crafter's entry
// overwrite the crafting table's and lock the recipe behind a machine the player cannot have yet.
//
// `producedKeys` is every output anything makes. A fluid outside it, water for example, is not produced
// by any recipe, so requiring it to be "unlocked" would be a gate that can never open; slots
// demanding one are left unjudged instead.
//
// `describedKeys` is what pages tell about without making it: a mob's drops, a mod's note on where an
// item grows. A page opens with an item the player has held and gives away nothing they have not.
//
// `making` is every recipe that is not a page.
//
// `usedBy` maps each input key to the recipes that accept it, so search can find what an item is
// used for without scanning every recipe on each keystroke.
public record RecipeIndex(Map<String, Map<Object, RecipeNode>> byCategory,
        Map<String, Set<ResourceLocation>> catalysts, Set<UnlockKey> producedKeys,
        Map<UnlockKey, List<RecipeNode>> usedBy, Set<UnlockKey> listedKeys, Set<UnlockKey> describedKeys,
        List<RecipeNode> making)
{
    public static final RecipeIndex EMPTY = new RecipeIndex(Map.of(), Map.of(), Set.of(), Map.of(), Set.of(), Set.of(),
            List.of());

    public static RecipeIndex of(Map<String, Map<Object, RecipeNode>> byCategory,
            Map<String, Set<ResourceLocation>> catalysts)
    {
        return of(byCategory, catalysts, Set.of());
    }

    // `noted` is what JEI finds a recipe by without the recipe showing it as made, such as the item an
    // information page is about or a rocket flying longer than the one shown.
    public static RecipeIndex of(Map<String, Map<Object, RecipeNode>> byCategory,
            Map<String, Set<ResourceLocation>> catalysts, Set<UnlockKey> noted)
    {
        Set<UnlockKey> produced = new HashSet<>();
        Set<UnlockKey> listed = new HashSet<>(noted);
        Set<UnlockKey> described = new HashSet<>();
        byCategory.values().forEach(nodes -> nodes.values().forEach(node ->
        {
            if (!takesNothing(node, catalysts))
                produced.addAll(bootstrappable(node));
            listed.addAll(node.outputKeys());
        }));
        List<RecipeNode> making = new ArrayList<>();
        byCategory.values().forEach(nodes -> nodes.values().forEach(node ->
        {
            if (isPage(node, catalysts, produced))
                described.addAll(node.outputKeys());
            else
                making.add(node);
            if (makesNothing(node, catalysts))
                node.inputSlots().stream().flatMap(InputSlot::keys).filter(noted::contains).forEach(described::add);
        }));
        return new RecipeIndex(Map.copyOf(byCategory), Map.copyOf(catalysts), Set.copyOf(produced),
                usedBy(byCategory), Set.copyOf(listed), Set.copyOf(described), List.copyOf(making));
    }

    private static boolean makesNothing(RecipeNode node, Map<String, Set<ResourceLocation>> catalysts)
    {
        return catalysts.getOrDefault(node.categoryUid(), Set.of()).isEmpty() && node.outputKeys().isEmpty();
    }

    private static boolean takesNothing(RecipeNode node, Map<String, Set<ResourceLocation>> catalysts)
    {
        return catalysts.getOrDefault(node.categoryUid(), Set.of()).isEmpty()
                && node.inputSlots().stream().allMatch(slot -> slot.catalyst() || slot.keys().findAny().isEmpty());
    }

    // With neither an input nor a station there is nothing the player could do to make it. A catalyst
    // no recipe makes, such as the egg of the mob that drops it, is no help either.
    private static boolean isPage(RecipeNode node, Map<String, Set<ResourceLocation>> catalysts,
            Set<UnlockKey> produced)
    {
        return takesNothing(node, catalysts)
                && node.inputSlots().stream().flatMap(InputSlot::keys).noneMatch(produced::contains);
    }

    private static Map<UnlockKey, List<RecipeNode>> usedBy(Map<String, Map<Object, RecipeNode>> byCategory)
    {
        Map<UnlockKey, List<RecipeNode>> usedBy = new HashMap<>();
        byCategory.values().forEach(nodes -> nodes.values().forEach(node ->
        {
            Set<UnlockKey> keys = new HashSet<>();
            node.inputSlots().forEach(slot -> slot.keys().forEach(keys::add));
            keys.forEach(key -> usedBy.computeIfAbsent(key, unused -> new ArrayList<>()).add(node));
        }));
        return usedBy;
    }

    // Only what a recipe makes *without already needing it*. Create's brewing both consumes and
    // produces potion fluid, so counting that as "produced" would gate every brewing recipe behind
    // a fluid nothing could ever bootstrap, a cycle with no way in. A fluid reachable only from
    // itself is left unjudged instead, exactly like one nothing produces at all.
    private static Set<UnlockKey> bootstrappable(RecipeNode node)
    {
        Set<UnlockKey> consumed = new HashSet<>();
        node.inputSlots().forEach(slot -> consumed.addAll(slot.fluids()));

        Set<UnlockKey> made = new HashSet<>(node.outputKeys());
        made.removeAll(consumed);
        return made;
    }

    public boolean isEmpty()
    {
        return byCategory.isEmpty();
    }

    public boolean lists(UnlockKey key)
    {
        return listedKeys.contains(key);
    }

    public boolean isStation(ResourceLocation item)
    {
        return catalysts.values().stream().anyMatch(stations -> stations.contains(item));
    }

    // Null when the recipe was never indexed, which callers read as "not gated".
    public RecipeNode node(String categoryUid, Object recipe)
    {
        return byCategory.getOrDefault(categoryUid, Map.of()).get(recipe);
    }

    public Stream<RecipeNode> nodes()
    {
        return byCategory.values().stream().flatMap(nodes -> nodes.values().stream());
    }

    public List<RecipeNode> recipesUsing(UnlockKey inputKey)
    {
        return usedBy.getOrDefault(inputKey, List.of());
    }

    public Set<ResourceLocation> catalystsFor(String categoryUid)
    {
        return catalysts.getOrDefault(categoryUid, Set.of());
    }
}
