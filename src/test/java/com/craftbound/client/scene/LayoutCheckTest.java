package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.craftbound.client.book.Rect;
import com.craftbound.client.scene.Element.Owner;

class LayoutCheckTest
{
    private static final Rect WINDOW = new Rect(0, 0, 400, 200);
    private static final Element PAGE = new Element("book", new Rect(40, 10, 147, 166), "", Owner.PAGE);
    private static final Element FRAME = new Element("screen", new Rect(200, 10, 176, 166), "", Owner.FRAME);

    @Test
    void aBookBesideAScreenIsFine()
    {
        assertEquals(List.of(), problems(PAGE, FRAME, book("search", 60, 20), screen("slot:0", 210, 20)));
    }

    @Test
    void theToggleMayStandOnTheScreenButNotOnASlot()
    {
        assertEquals(List.of(), problems(FRAME, book("toggle", 205, 80)));
        assertEquals(List.of("toggle and slot:0 overlap"),
                problems(FRAME, book("toggle", 205, 80), screen("slot:0", 210, 85)));
    }

    @Test
    void thePageMayNotReachIntoTheScreen()
    {
        Element wide = new Element("book", new Rect(40, 10, 161, 166), "", Owner.PAGE);

        assertEquals(List.of("book and screen overlap"), problems(wide, FRAME));
    }

    @Test
    void partsOfTheBookMayNotCoverEachOther()
    {
        assertEquals(List.of("place and bookmark overlap"), problems(book("place", 60, 20), book("bookmark", 65, 20)));
    }

    @Test
    void whatTheScreenDoesToItselfIsItsOwnBusiness()
    {
        assertEquals(List.of(), problems(screen("slot:0", 390, 20), screen("slot:1", 395, 20)));
    }

    @Test
    void nothingOfTheBookLeavesTheWindow()
    {
        assertEquals(List.of("tab:all leaves the window"), problems(book("tab:all", -1, 20)));
    }

    private static List<String> problems(Element... elements)
    {
        return LayoutCheck.problems(WINDOW, List.of(elements));
    }

    private static Element book(String name, int x, int y)
    {
        return Element.ofBook(name, new Rect(x, y, 16, 16), "");
    }

    private static Element screen(String name, int x, int y)
    {
        return Element.ofScreen(name, new Rect(x, y, 16, 16), "");
    }
}
