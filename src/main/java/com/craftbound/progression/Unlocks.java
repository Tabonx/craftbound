package com.craftbound.progression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.resources.ResourceLocation;

// Unlock state is derived, never stored: the obtained set only ever grows, so anything unlocked
// stays unlocked without a second thing to persist and keep in step.
public final class Unlocks
{
    public static boolean categoryUnlocked(ProgressionRules rules, String categoryUid,
            Set<ResourceLocation> catalysts, Set<ResourceLocation> obtained)
    {
        return !gated(rules, categoryUid) || catalysts.isEmpty() || catalysts.stream().anyMatch(obtained::contains);
    }

    private static boolean gated(ProgressionRules rules, String categoryUid)
    {
        return rules.enabled() && rules.gateCategories() && !rules.exemptCategories().contains(categoryUid);
    }

    public static boolean recipeUnlocked(ProgressionRules rules, RecipeIndex index, RecipeNode node,
            Set<ResourceLocation> obtained, Set<UnlockKey> unlockedOutputs)
    {
        if (!rules.enabled())
            return true;
        return categoryUnlocked(rules, node.categoryUid(), index.catalystsFor(node.categoryUid()), obtained)
                && (!gated(rules, node.categoryUid()) || obtained.containsAll(node.stations()))
                && inputsSatisfied(rules, node.inputSlots(), obtained, unlockedOutputs, index.producedKeys());
    }

    // A recipe with no judgeable slots is always satisfied: there is nothing to hold it back, and
    // refusing to show it would strand recipes whose inputs we cannot read.
    public static boolean inputsSatisfied(ProgressionRules rules, List<InputSlot> inputSlots,
            Set<ResourceLocation> obtained, Set<UnlockKey> unlockedOutputs, Set<UnlockKey> producedKeys)
    {
        boolean anySatisfied = false;
        boolean anyJudgeable = false;
        for (InputSlot slot : inputSlots)
        {
            if (!judgeable(slot, producedKeys))
                continue;

            anyJudgeable = true;
            if (satisfied(slot, obtained, unlockedOutputs))
                anySatisfied = true;
            else if (rules.rule() == UnlockRule.ALL_INPUTS)
                return false;
        }
        return !anyJudgeable || anySatisfied;
    }

    private static boolean satisfied(InputSlot slot, Set<ResourceLocation> obtained,
            Set<UnlockKey> unlockedOutputs)
    {
        return slot.items().stream().anyMatch(obtained::contains)
                || slot.fluids().stream().anyMatch(unlockedOutputs::contains)
                || slot.variants().stream().anyMatch(unlockedOutputs::contains);
    }

    // A slot demanding fluids is judged on those fluids, so a bucket sitting in `items` can help
    // satisfy the slot without turning an ungateable one (water) into a gate. A fluid nothing makes
    // and no bucket carries cannot be had at all, a Potion of Luck's for one, so its slot is judged
    // and never satisfied. Everything else is judged on its items.
    //
    // A catalyst is often a block that stands in the world and cannot be picked up, a Budding Amethyst
    // for one, so it is judged only where some recipe makes it.
    private static boolean judgeable(InputSlot slot, Set<UnlockKey> producedKeys)
    {
        if (slot.catalyst() && slot.keys().noneMatch(producedKeys::contains))
            return false;
        if (slot.fluids().isEmpty())
            return !slot.items().isEmpty() || !slot.variants().isEmpty();
        return slot.items().isEmpty() || slot.fluids().stream().anyMatch(producedKeys::contains);
    }

    // Items whose absence is the only thing still holding a recipe back: obtaining one reveals
    // something the book is not showing yet. This is what the grid marks, rather than "never
    // obtained": a plank nobody has held is only worth marking while it still opens a door, so the
    // mark leaves every plank at once as soon as one of them satisfies the recipes they share.
    //
    // Judged one recipe ahead, not to a fixpoint: a mark promises the next step, not the whole tree.
    public static Set<ResourceLocation> unlockingItems(ProgressionRules rules, RecipeIndex index,
            Set<ResourceLocation> obtained, Set<UnlockKey> unlockedOutputs)
    {
        if (!rules.enabled())
            return Set.of();

        Set<ResourceLocation> unlocking = new HashSet<>();
        Set<ResourceLocation> probe = new HashSet<>(obtained);
        Set<String> openGroups = unlockedGroups(rules, index, obtained, unlockedOutputs);
        index.nodes()
                .filter(node -> revealsSomething(node, unlockedOutputs))
                .filter(node -> !openGroups.contains(node.group()))
                .filter(node -> !recipeUnlocked(rules, index, node, obtained, unlockedOutputs))
                .forEach(node -> {
                    for (ResourceLocation candidate : candidates(index, node))
                    {
                        if (obtained.contains(candidate) || unlocking.contains(candidate))
                            continue;

                        probe.add(candidate);
                        if (recipeUnlocked(rules, index, node, probe, unlockedOutputs))
                            unlocking.add(candidate);
                        probe.remove(candidate);
                    }
                });
        return unlocking;
    }

    // A variant of a recipe the player can already see is no news either: once one chest boat is
    // open, the boats leading to the others are not worth marking.
    private static Set<String> unlockedGroups(ProgressionRules rules, RecipeIndex index,
            Set<ResourceLocation> obtained, Set<UnlockKey> unlockedOutputs)
    {
        Set<String> groups = new HashSet<>();
        index.nodes()
                .filter(node -> !node.group().isEmpty())
                .filter(node -> recipeUnlocked(rules, index, node, obtained, unlockedOutputs))
                .forEach(node -> groups.add(node.group()));
        return groups;
    }

    // A locked recipe whose outputs are all reachable some other way adds nothing to the book.
    private static boolean revealsSomething(RecipeNode node, Set<UnlockKey> unlockedOutputs)
    {
        return node.outputKeys().stream().anyMatch(key -> !unlockedOutputs.contains(key));
    }

    // Everything that could conceivably flip this recipe: its category's machines, its own and whatever
    // its slots accept. Each is then tested for real, so entries that cannot help are dropped.
    private static Set<ResourceLocation> candidates(RecipeIndex index, RecipeNode node)
    {
        Set<ResourceLocation> candidates = new HashSet<>(index.catalystsFor(node.categoryUid()));
        candidates.addAll(node.stations());
        node.inputSlots().forEach(slot -> candidates.addAll(slot.items()));
        return candidates;
    }

    // What the unlocked recipes taking any of these inputs make. A locked recipe is left out even
    // when its output is reachable another way, since opening that output would not show it.
    public static Set<UnlockKey> outputsUsing(ProgressionRules rules, RecipeIndex index, Set<UnlockKey> inputKeys,
            Set<ResourceLocation> obtained, Set<UnlockKey> unlockedOutputs)
    {
        Set<RecipeNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<UnlockKey> outputs = new HashSet<>();
        for (UnlockKey key : inputKeys)
            for (RecipeNode node : index.recipesUsing(key))
                if (seen.add(node) && recipeUnlocked(rules, index, node, obtained, unlockedOutputs))
                    outputs.addAll(node.outputKeys());
        return outputs;
    }

    // The output keys of every unlocked recipe: what the browse grid is allowed to show.
    //
    // Grown to a fixpoint rather than decided in one pass, because unlocking a recipe can unlock
    // another: chocolate becomes reachable the moment sugar and cocoa are in hand, and the Bar of
    // Chocolate that needs it becomes reachable in the same breath.
    public static Set<UnlockKey> unlockedOutputs(ProgressionRules rules, RecipeIndex index,
            Set<ResourceLocation> obtained)
    {
        return unlockedOutputs(rules, index, obtained, Set.of());
    }

    // Variants held count towards the recipes that ask for them, but are not outputs themselves:
    // holding a potion unlocks what it brews into, not the potion's own entry.
    public static Set<UnlockKey> unlockedOutputs(ProgressionRules rules, RecipeIndex index,
            Set<ResourceLocation> obtained, Set<UnlockKey> heldVariants)
    {
        Set<UnlockKey> unlocked = new HashSet<>();
        Set<UnlockKey> available = new HashSet<>(heldVariants);
        List<RecipeNode> pending = new ArrayList<>(index.making());

        boolean grew = true;
        while (grew)
            grew = pending.removeIf(node ->
            {
                if (!recipeUnlocked(rules, index, node, obtained, available))
                    return false;
                unlocked.addAll(node.outputKeys());
                available.addAll(node.outputKeys());
                return true;
            });

        Stream.concat(obtained.stream().map(UnlockKey::ofItem), heldVariants.stream())
                .filter(index.describedKeys()::contains)
                .forEach(unlocked::add);
        return unlocked;
    }

    // Whether the player is allowed to know this item exists: its recipe is unlocked, or they have
    // held one. Holding it matters on its own because plenty of things no recipe produces, a Bell or
    // Create's creative-only blocks, can still be come by, and starting the game able to name them
    // gives away the whole catalogue.
    public static boolean discovered(Set<UnlockKey> unlockedOutputs, Set<ResourceLocation> obtained,
            ResourceLocation itemId)
    {
        return obtained.contains(itemId) || unlockedOutputs.contains(UnlockKey.ofItem(itemId));
    }

    private Unlocks() {}
}
