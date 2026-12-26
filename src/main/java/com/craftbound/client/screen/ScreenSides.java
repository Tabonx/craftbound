package com.craftbound.client.screen;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import com.craftbound.client.book.RecipeBookLayout;

// What each kind of screen draws past its edges, learned when it is shown. The screen is laid out
// before any of that exists, so a sighting that needs more room lays it out again: the first one, and
// any after a panel the player opened has stopped growing.
//
// What a mod reports may move with the screen or come and go under the cursor. So the screen does not
// swing, what changes with a layout of ours is never answered with another one, and the room only
// grows until the player causes a layout. Screens are held weakly, so a closed one is let go.
final class ScreenSides
{
    private static final Reference<Object> NONE = new WeakReference<>(null);

    private final Map<Class<?>, SideAreas> learned = new HashMap<>();
    private Reference<Object> shown = NONE;
    private Reference<Object> pending = NONE;
    private SideAreas last;
    // Whether what holds next comes from a layout of ours.
    private boolean relaidOut;

    SideAreas of(Object screen)
    {
        return learned.getOrDefault(screen.getClass(), SideAreas.NONE);
    }

    // Everything between the book and the screen's left edge.
    int gap(Object screen)
    {
        return RecipeBookLayout.GAP + of(screen).reach();
    }

    boolean seen(Object screen)
    {
        return shown.get() == screen;
    }

    // The screen is laid out: opened, resized or its book toggled, unless this is a layout of ours. All of
    // it is learned anew then, room no longer needed included.
    void laidOut()
    {
        if (!relaidOut)
            shown = NONE;
    }

    void learn(Object screen, SideAreas found)
    {
        if (!seen(screen))
        {
            shown = new WeakReference<>(screen);
            relaidOut = false;
            last = found;
            if (makeRoom(screen, found))
                pending = shown;
            return;
        }

        boolean holds = found.equals(last);
        last = found;
        if (!holds)
            return;
        if (makeRoom(screen, of(screen).widened(found)) && !relaidOut)
            pending = shown;
        relaidOut = false;
    }

    private boolean makeRoom(Object screen, SideAreas room)
    {
        SideAreas used = of(screen);
        learned.put(screen.getClass(), room);
        return !room.equals(used);
    }

    // Whether the open screen is due another layout. Asked once a tick, and a screen that is no
    // longer open by then misses it.
    boolean relayoutDue(Object current)
    {
        Object due = pending.get();
        pending = NONE;
        if (due == null || due != current)
            return false;
        relaidOut = true;
        return true;
    }
}
