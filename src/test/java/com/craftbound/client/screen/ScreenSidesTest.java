package com.craftbound.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.util.function.BiFunction;

import com.craftbound.client.book.RecipeBookLayout;

import org.junit.jupiter.api.Test;

class ScreenSidesTest
{
    private static final SideAreas TOOLBAR = new SideAreas(20, Integer.MAX_VALUE, 0);

    private final ScreenSides sides = new ScreenSides();

    private static final class Terminal
    {
    }

    @Test
    void aKindOfScreenKeepsWhatWasLearnedFromAnyOfIt()
    {
        sides.learn(new Terminal(), TOOLBAR);

        assertEquals(TOOLBAR, sides.of(new Terminal()));
        assertEquals(RecipeBookLayout.GAP + 20, sides.gap(new Terminal()));
        assertEquals(SideAreas.NONE, sides.of(new Object()));
    }

    @Test
    void aNewAnswerLaysTheScreenOutAgainOnTheNextTick()
    {
        Terminal screen = new Terminal();
        sides.learn(screen, TOOLBAR);

        assertTrue(sides.relayoutDue(screen));
        assertFalse(sides.relayoutDue(screen));
    }

    @Test
    void theSameAnswerLaysNothingOut()
    {
        Terminal screen = new Terminal();
        sides.learn(screen, SideAreas.NONE);

        assertFalse(sides.relayoutDue(screen));
    }

    private boolean tick(Terminal screen, SideAreas found)
    {
        sides.learn(screen, found);
        boolean due = sides.relayoutDue(screen);
        if (due)
            sides.laidOut();
        return due;
    }

    // How often the screen is laid out over many ticks, when what it draws depends on how often it was.
    private int layouts(Terminal screen, BiFunction<Integer, Integer, SideAreas> found)
    {
        int layouts = 0;
        for (int tick = 0; tick < 1000; tick++)
            if (tick(screen, found.apply(tick, layouts)))
                layouts++;
        return layouts;
    }

    private static SideAreas right(int width)
    {
        return new SideAreas(0, Integer.MAX_VALUE, width);
    }

    @Test
    void aPanelOpenedLaterLaysTheScreenOutOnceItStoppedGrowing()
    {
        Terminal screen = new Terminal();
        assertFalse(tick(screen, SideAreas.NONE));
        assertFalse(tick(screen, right(20)));
        assertFalse(tick(screen, right(40)));
        assertFalse(tick(screen, right(63)));
        assertTrue(tick(screen, right(63)));
        assertEquals(right(63), sides.of(screen));
        assertFalse(tick(screen, right(63)));
        assertFalse(tick(screen, right(63)));
    }

    @Test
    void aPanelThatClosesKeepsItsRoomUntilTheScreenIsOpenedAnew()
    {
        Terminal screen = new Terminal();
        assertEquals(1, layouts(screen, (tick, layouts) -> tick / 10 % 2 == 0 ? SideAreas.NONE : right(63)));
        assertEquals(right(63), sides.of(screen));

        assertTrue(tick(new Terminal(), SideAreas.NONE));
        assertEquals(SideAreas.NONE, sides.of(screen));
    }

    // Create's stock keeper is as tall as the window, and so is the room it claims for its keeper.
    @Test
    void aResizeOrAToggleLearnsEverythingAnew()
    {
        Terminal screen = new Terminal();
        SideAreas tall = new SideAreas(20, 346, 63);
        SideAreas low = new SideAreas(0, 226, 0);
        assertEquals(1, layouts(screen, (tick, layouts) -> tall));

        sides.laidOut();
        assertEquals(1, layouts(screen, (tick, layouts) -> low));
        assertEquals(low, sides.of(screen));

        sides.laidOut();
        assertEquals(1, layouts(screen, (tick, layouts) -> tall));
        assertEquals(tall, sides.of(screen));
    }

    @Test
    void whatMovesWithTheScreenIsNotChased()
    {
        assertEquals(1, layouts(new Terminal(), (tick, layouts) -> right(20 + 20 * layouts)));
        assertEquals(1, layouts(new Terminal(), (tick, layouts) -> layouts % 2 == 0 ? TOOLBAR : right(30)));
    }

    @Test
    void whatNeverHoldsStillIsLeftAlone()
    {
        assertEquals(0, layouts(new Terminal(), (tick, layouts) -> tick == 0 ? SideAreas.NONE : right(tick)));
    }

    @Test
    void aClosedScreenIsNotKeptAlive()
    {
        WeakReference<Terminal> closed = laidOutTwice();

        for (int i = 0; i < 50 && closed.get() != null; i++)
            System.gc();

        assertNull(closed.get());
    }

    private WeakReference<Terminal> laidOutTwice()
    {
        Terminal screen = new Terminal();
        sides.learn(screen, TOOLBAR);
        sides.relayoutDue(screen);
        return new WeakReference<>(screen);
    }

    @Test
    void aScreenClosedBeforeTheTickMissesItsLayout()
    {
        Terminal screen = new Terminal();
        sides.learn(screen, TOOLBAR);

        assertFalse(sides.relayoutDue(new Terminal()));
        assertFalse(sides.relayoutDue(screen));
    }
}
