package com.craftbound.client.screen;

import java.util.List;

import com.craftbound.client.book.RecipeBookLayout;
import com.craftbound.client.book.Rect;

// What a screen draws past its own edges, read from the areas mods report to recipe viewers so
// those keep clear of them: AE2's toolbar, Curios' slot panel, Mekanism's side tabs. Relative to the
// screen, so it holds wherever the screen moves.
public record SideAreas(int reach, int floor, int right)
{
    public static final SideAreas NONE = new SideAreas(0, Integer.MAX_VALUE, 0);

    // An area this close to one of the screen's edges belongs to the screen.
    static final int ATTACHED = 8;

    // Whether it stands beside the screen. A window the player drags about, such as Mekanism's, may lie
    // across the edge instead.
    static boolean beside(Rect area, Rect screen)
    {
        return area.right() <= screen.x() + ATTACHED || area.x() >= screen.right() - ATTACHED;
    }

    // Room for both.
    SideAreas widened(SideAreas other)
    {
        return new SideAreas(Math.max(reach, other.reach), Math.min(floor, other.floor), Math.max(right, other.right));
    }

    // What the open book makes room for. Where a panel leaves too little of it, the book would have to
    // cover the screen the player is working in, so the panel overlaps the book instead.
    SideAreas besideDockedBook(int windowWidth, int screenWidth)
    {
        return RecipeBookLayout.fits(windowWidth, screenWidth, RecipeBookLayout.GAP + reach)
                ? this
                : new SideAreas(0, floor, right);
    }

    // `reach`: how far left of leftPos the screen's own elements go. `floor`: how far below topPos
    // the whole left side is taken. An area that spans from the window's edge to the screen claims
    // those rows outright, as Create's stock keeper does for its keeper, rather than saying the screen
    // is that wide. The keeper is drawn taller than the rows claimed for it, so the floor keeps as far
    // above them again as they reach into the screen's height.
    //
    // `right`: how far past the right edge the elements touching it go. Not among them are status
    // effects, which stand clear of the inventory and shrink or hide where they have no room, and
    // toasts, which end at the window's edge.
    //
    // `book` is the book's own widgets. A mod that reports every widget past its edge, as Mekanism
    // does, reports those too.
    public static SideAreas of(List<Rect> areas, List<Rect> book, Rect screen, int windowWidth)
    {
        int reach = 0;
        int floor = Integer.MAX_VALUE;
        int right = 0;
        for (Rect area : areas)
        {
            boolean besideScreen = area.y() < screen.bottom() && area.bottom() > screen.y();
            boolean toast = area.right() == windowWidth;
            if (!besideScreen || toast || book.contains(area))
                continue;
            if (area.x() >= screen.x())
            {
                if (area.x() <= screen.right())
                    right = Math.max(right, area.right() - screen.right());
            }
            else if (area.right() >= screen.x() - ATTACHED)
            {
                if (area.x() > 0)
                    reach = Math.max(reach, screen.x() - area.x());
                else if (area.y() > screen.y())
                    floor = Math.min(floor, 2 * (area.y() - screen.y()) - screen.height());
            }
        }
        return new SideAreas(reach, floor, right);
    }
}
