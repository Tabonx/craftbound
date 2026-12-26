package com.craftbound.client.book;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

// Which recipe the book shows: the groups an item's recipes fall into, one of them chosen, and one
// recipe of it. A group's recipes come either for the focused item or for the whole group, and are
// built only once shown, since a whole crafting category runs to thousands. Opening an item from
// another's recipe remembers that one, exactly as it was left.
public final class RecipeNavigator<G, R>
{
    private record View<G, R>(List<G> groups, int group, List<Supplier<R>> body, List<R> built, int index)
    {
    }

    private final Function<G, List<Supplier<R>>> focused;
    private final Function<G, List<Supplier<R>>> whole;

    private List<G> groups = List.of();
    private int group = 0;
    private List<Supplier<R>> body = List.of();
    private List<R> built = List.of();
    private int index = 0;
    private final Deque<View<G, R>> history = new ArrayDeque<>();

    public RecipeNavigator(Function<G, List<Supplier<R>>> focused, Function<G, List<Supplier<R>>> whole)
    {
        this.focused = focused;
        this.whole = whole;
    }

    public boolean isOpen()
    {
        return !groups.isEmpty();
    }

    public void open(List<G> groups, int start)
    {
        if (isOpen())
            history.push(new View<>(this.groups, group, body, built, index));
        this.groups = groups;
        selectGroup(start);
    }

    // To the recipe the shown one was opened from. The first one closes.
    public void back()
    {
        if (history.isEmpty())
        {
            close();
            return;
        }
        View<G, R> last = history.pop();
        groups = last.groups();
        group = last.group();
        body = last.body();
        built = last.built();
        index = last.index();
    }

    public void close()
    {
        history.clear();
        groups = List.of();
        group = 0;
        show(List.of());
    }

    public void selectGroup(int target)
    {
        group = clampGroup(target);
        show(focused.apply(groups.get(group)));
    }

    // Stays on the group shown when the chosen one has nothing to show.
    public void showAll(int target)
    {
        int chosen = clampGroup(target);
        List<Supplier<R>> all = whole.apply(groups.get(chosen));
        if (all.isEmpty())
            return;
        group = chosen;
        show(all);
    }

    // Past the last recipe comes the first, as in JEI.
    public void step(int delta)
    {
        index = Math.floorMod(index + delta, body.size());
    }

    public R current()
    {
        R recipe = built.get(index);
        if (recipe == null)
        {
            recipe = body.get(index).get();
            built.set(index, recipe);
        }
        return recipe;
    }

    // Puts another in place of the recipe on show, and keeps it when it is come back to.
    public void replace(UnaryOperator<R> change)
    {
        built.set(index, change.apply(current()));
    }

    public List<G> groups()
    {
        return groups;
    }

    public int group()
    {
        return group;
    }

    public int index()
    {
        return index;
    }

    public int size()
    {
        return body.size();
    }

    private void show(List<Supplier<R>> recipes)
    {
        body = recipes;
        built = new ArrayList<>(Collections.nCopies(recipes.size(), null));
        index = 0;
    }

    private int clampGroup(int target)
    {
        return Math.max(0, Math.min(groups.size() - 1, target));
    }
}
