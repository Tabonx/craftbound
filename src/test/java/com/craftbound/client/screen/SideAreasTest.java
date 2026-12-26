package com.craftbound.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.craftbound.client.book.Rect;

class SideAreasTest
{
    private static final int LEFT = 200;
    private static final int TOP = 50;
    private static final int WIDTH = 176;
    private static final int HEIGHT = 200;
    private static final int RIGHT = LEFT + WIDTH;
    private static final int WINDOW = RIGHT + 140;
    private static final Rect SCREEN = new Rect(LEFT, TOP, WIDTH, HEIGHT);

    private static SideAreas of(Rect... areas)
    {
        return SideAreas.of(List.of(areas), List.of(), SCREEN, WINDOW);
    }

    @Test
    void nothingReportedLeavesTheScreenAsItsOwnImage()
    {
        assertEquals(SideAreas.NONE, of());
    }

    // AE2's toolbar overlaps the screen's edge, Refined Storage's buttons stop just short of it.
    @Test
    void elementsOnTheLeftEdgeReachAsFarAsTheWidest()
    {
        assertEquals(new SideAreas(30, Integer.MAX_VALUE, 0),
                of(new Rect(LEFT - 17, TOP + 1, 20, 150), new Rect(LEFT - 30, TOP, 28, 18)));
    }

    @Test
    void areasElsewhereAreNotTheScreens()
    {
        assertEquals(SideAreas.NONE, of(
                new Rect(LEFT + 20, TOP, 30, 30),                          // inside the screen
                new Rect(10, TOP, 30, 30),                                 // far left, a floating window
                new Rect(LEFT - 30, TOP - 40, 28, 34),                     // above the screen's rows
                new Rect(LEFT + 300, 0, 160, 32)));                        // a toast, top right
    }

    // Create's stock keeper claims everything left of itself around its keeper, and draws the keeper taller.
    @Test
    void anAreaFromTheWindowEdgeToTheScreenClaimsThoseRows()
    {
        assertEquals(new SideAreas(0, 140, 0), of(new Rect(0, TOP + 170, LEFT, 300)));
        assertEquals(SideAreas.NONE, of(new Rect(0, TOP - 10, LEFT, 300)));
        assertEquals(new SideAreas(0, 140, 0), of(new Rect(0, TOP + 170, LEFT - 3, 300)));
    }

    // Mekanism's tabs start on the screen's edge. Vanilla's status effects stand two pixels off it.
    @Test
    void elementsTouchingTheRightEdgeReachAsFarAsTheWidest()
    {
        assertEquals(new SideAreas(0, Integer.MAX_VALUE, 26),
                of(new Rect(RIGHT, TOP + 6, 26, 26), new Rect(RIGHT - 4, TOP + 60, 20, 18)));
        assertEquals(SideAreas.NONE, of(new Rect(RIGHT + 2, TOP, 120, 32), new Rect(RIGHT, TOP - 40, 26, 26)));
    }

    @Test
    void aStackOfToastsOverTheScreenIsNotTheScreens()
    {
        assertEquals(SideAreas.NONE, of(new Rect(WINDOW - 160, 0, 160, 96)));
    }

    // Vanilla's warning about chat on an unsecured server is wider than the screen is from its left edge.
    @Test
    void aToastWiderThanTheScreenIsNotTheScreens()
    {
        assertEquals(SideAreas.NONE, of(new Rect(LEFT - 20, 0, WINDOW - LEFT + 20, 64)));
    }

    @Test
    void aWindowLyingAcrossAnEdgeIsNotBesideTheScreen()
    {
        assertTrue(SideAreas.beside(new Rect(LEFT - 17, TOP, 20, 150), SCREEN));
        assertTrue(SideAreas.beside(new Rect(RIGHT - 4, TOP, 63, 100), SCREEN));
        assertFalse(SideAreas.beside(new Rect(LEFT - 60, TOP, 120, 80), SCREEN));
        assertFalse(SideAreas.beside(new Rect(RIGHT - 60, TOP, 120, 80), SCREEN));
    }

    @Test
    void roomForBothTakesTheMostOfEach()
    {
        assertEquals(new SideAreas(30, 90, 26), new SideAreas(30, 120, 0).widened(new SideAreas(5, 90, 26)));
    }

    // Mekanism's QIO dashboard is 178 wide, its crafting window 124. A 1920 px window at gui scale 4 is 480.
    @Test
    void aPanelThatWouldPutTheBookOverTheScreenGetsNoRoom()
    {
        SideAreas window = new SideAreas(124, 90, 26);

        assertEquals(new SideAreas(0, 90, 26), window.besideDockedBook(480, 178));
        assertEquals(window, window.besideDockedBook(640, 178));
    }

    @Test
    void theBooksOwnWidgetsAreNotTheScreens()
    {
        Rect book = new Rect(LEFT - 155, TOP, 147, 166);
        Rect toggle = new Rect(LEFT - 22, TOP, 20, 18);
        Rect tab = new Rect(LEFT - 26, TOP + 6, 26, 26);

        assertEquals(new SideAreas(26, Integer.MAX_VALUE, 0),
                SideAreas.of(List.of(book, tab, toggle), List.of(book, toggle), SCREEN, WINDOW));
    }
}
