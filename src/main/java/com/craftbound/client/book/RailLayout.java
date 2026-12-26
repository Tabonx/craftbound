package com.craftbound.client.book;

// Paging math for the book's left tab rail: how many tabs fit, how far it can scroll, and where
// the scroll window has to sit to keep a given tab visible. A taller book fits more tabs.
public record RailLayout(int height)
{
    // The rounded corner of the book, which a tab beside it would cut into.
    private static final int CORNER = 3;

    public int maxTabs()
    {
        return (height - BookRail.TAB_TOP) / BookRail.TAB_H;
    }

    // Past maxTabs the rail pages, with an arrow claiming each end.
    public int pagedTabs()
    {
        return (height - BookRail.TAB_TOP - 2 * BookRail.ARROW_H) / BookRail.TAB_H;
    }

    // From one tab to the next. A rail reaching down to the corner gives up the gap between its tabs.
    public int pitch(int count)
    {
        return !paged(count) && BookRail.TAB_TOP + count * BookRail.TAB_H > height - CORNER
                ? BookRail.TAB_H - 1
                : BookRail.TAB_H;
    }

    public boolean paged(int count)
    {
        return count > maxTabs();
    }

    public int visibleTabs(int count)
    {
        return paged(count) ? pagedTabs() : count;
    }

    public int maxOffset(int count)
    {
        return Math.max(0, count - visibleTabs(count));
    }

    public int clampOffset(int offset, int count)
    {
        return Math.max(0, Math.min(maxOffset(count), offset));
    }

    // The offset that brings tab index into the visible window, moving as little as possible.
    public int offsetShowing(int index, int offset, int count)
    {
        int visible = visibleTabs(count);
        if (index < offset)
            offset = index;
        else if (index >= offset + visible)
            offset = index - visible + 1;
        return clampOffset(offset, count);
    }
}
