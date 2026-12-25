package com.craftbound.client.scene;

import java.util.ArrayList;
import java.util.List;

import com.craftbound.client.book.Rect;
import com.craftbound.client.scene.Element.Owner;

// What must hold for the book on any screen, in any window: all of it is visible, no part of it
// covers another, and none of it covers what the screen shows.
final class LayoutCheck
{
    static List<String> problems(Rect window, List<Element> elements)
    {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < elements.size(); i++)
        {
            Element element = elements.get(i);
            if (ofBook(element) && !inside(window, element.area()))
                problems.add(element.name() + " leaves the window");
            for (Element other : elements.subList(i + 1, elements.size()))
                if (mayNotTouch(element, other) && element.area().overlaps(other.area()))
                    problems.add(element.name() + " and " + other.name() + " overlap");
        }
        return problems;
    }

    private static boolean mayNotTouch(Element one, Element other)
    {
        if (one.owner() == other.owner())
            return one.owner() == Owner.BOOK;
        return ofBook(one) != ofBook(other) && one.owner() != Owner.FRAME && other.owner() != Owner.FRAME
                || one.owner() == Owner.PAGE && other.owner() == Owner.FRAME
                || one.owner() == Owner.FRAME && other.owner() == Owner.PAGE;
    }

    private static boolean ofBook(Element element)
    {
        return element.owner() == Owner.PAGE || element.owner() == Owner.BOOK;
    }

    private static boolean inside(Rect window, Rect area)
    {
        return area.x() >= window.x() && area.y() >= window.y() && area.right() <= window.right()
                && area.bottom() <= window.bottom();
    }

    private LayoutCheck() {}
}
