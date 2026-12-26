package com.craftbound.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookGeometryTest
{
    private static final int RIGHT = 400;

    @Test
    void browsingPageKeepsVanillaWidthLeftOfItsRightEdge()
    {
        BookGeometry page = BookGeometry.anchored(RIGHT, 20, RecipeBookLayout.BOOK_HEIGHT, false);
        assertEquals(new Rect(RIGHT - BookGeometry.WIDTH, 20, BookGeometry.WIDTH, RecipeBookLayout.BOOK_HEIGHT),
                page.bounds());
    }

    @Test
    void recipePageWidensLeftFromTheSameEdge()
    {
        BookGeometry page = BookGeometry.anchored(RIGHT, 20, RecipeBookLayout.BOOK_HEIGHT, true);
        assertEquals(RecipeBookLayout.RECIPE_WIDTH, page.width());
        assertEquals(RIGHT, page.bounds().right());
    }

    @Test
    void vanillaSpotsOnAVanillaSizedPage()
    {
        BookGeometry page = new BookGeometry(0, 0, BookGeometry.WIDTH, BookGeometry.HEIGHT);
        assertEquals(new Rect(25, 13, 81, 14), page.search());
        assertEquals(new Rect(110, 12, 26, 16), page.filter());
        assertEquals(page.filter(), page.place());
        assertEquals(new Rect(92, 12, 16, 16), page.bookmark(true));
        assertEquals(new Rect(120, 12, 16, 16), page.bookmark(false));
        assertEquals(new Rect(8, 30, 131, 103), page.body());
    }

    @Test
    void pagerAndBodyFollowTheBottomEdge()
    {
        BookGeometry page = new BookGeometry(0, 10, BookGeometry.WIDTH, BookGeometry.HEIGHT + 50);
        assertEquals(10 + 137 + 50, page.pagerY());
        assertEquals(103 + 50, page.body().height());
    }

    @Test
    void arrowsStandEvenlyBesideTheirLabelAndGiveWayToAWideOne()
    {
        BookGeometry page = new BookGeometry(0, 0, BookGeometry.WIDTH, BookGeometry.HEIGHT);
        assertEquals(new BookGeometry.Pager(new Rect(40, 137, 12, 17), 73, new Rect(94, 137, 12, 17)),
                page.pager(30, 0));
        assertEquals(new BookGeometry.Pager(new Rect(28, 137, 12, 17), 73, new Rect(106, 137, 12, 17)),
                page.pager(54, 0));
    }

    @Test
    void aCarriedToggleMovesOnlyAPagerThatWouldReachIt()
    {
        BookGeometry narrow = new BookGeometry(0, 0, BookGeometry.WIDTH, BookGeometry.HEIGHT);
        assertEquals(narrow.pager(30, 0), narrow.pager(30, 20));

        BookGeometry.Pager moved = narrow.pager(54, 20);
        assertEquals(narrow.carriedX() + 20 + 4, moved.back().x());
        assertEquals(moved.center() - moved.back().right(), moved.forward().x() - moved.center());
        assertTrue(moved.forward().right() <= narrow.place().right());

        BookGeometry wide = new BookGeometry(0, 0, 200, BookGeometry.HEIGHT);
        assertEquals(wide.pager(54, 0), wide.pager(54, 20));
    }

    @Test
    void titleEndsBeforeTheButtonsOnShow()
    {
        BookGeometry page = new BookGeometry(0, 0, 200, BookGeometry.HEIGHT);
        assertEquals(new Rect(23, 11, page.bookmark(false).x() - 3 - 23, 17), page.title(false));
        assertEquals(new Rect(23, 11, page.bookmark(true).x() - 3 - 23, 17), page.title(true));
    }

    @Test
    void aWiderPageKeepsItsControlsAsFarFromTheEdges()
    {
        BookGeometry page = new BookGeometry(0, 0, 200, BookGeometry.HEIGHT);
        assertEquals(8, page.back().x());
        assertEquals(200 - 11 - 26, page.place().x());
        assertEquals(11, page.carriedX());
        assertEquals(new Rect(4, 4, 200 - 8, BookGeometry.HEIGHT - 8), page.page());
    }
}
