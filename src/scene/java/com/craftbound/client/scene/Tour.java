package com.craftbound.client.scene;

import static com.craftbound.client.scene.GameThread.STEP_SECONDS;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

import com.craftbound.client.scene.Element.Owner;
import com.craftbound.client.screen.HostProbe;
import com.craftbound.client.screen.Screens;

// Takes the open screen through every state the book has beside it, in windows that leave the book
// plenty of room, just enough and too little, and ends with all of them on one picture.
final class Tour
{
    private record Window(String name, int width, int height, int scale)
    {
    }

    private static final List<Window> WINDOWS = List.of(
            new Window("wide", SceneActions.WIDTH, SceneActions.HEIGHT, SceneActions.SCALE),
            new Window("roomy", 1280, 720, 2),
            new Window("narrow", 960, 720, 3));
    private static final int STATES = 3;
    private static final int PAGES_TO_TRY = 4;
    private static final int PAGES_TO_SEARCH = 200;

    private static final int RELAYOUT_TICKS = 5;

    private final SceneActions actions;
    private final Runnable reopen;
    private final ContactSheet overview = new ContactSheet(STATES);

    // `reopen` closes the screen and opens it once more.
    Tour(SceneActions actions, Runnable reopen)
    {
        this.actions = actions;
        this.reopen = reopen;
    }

    void play() throws IOException
    {
        if (!actions.look().has("toggle"))
            throw new SceneFailure("this screen has no book");
        if (actions.look().shows(List.of("book open")))
            actions.click("toggle");
        checkFirstOpening("closed");
        actions.click("toggle");
        checkFirstOpening("open");
        actions.click("toggle");

        String recipe = null;
        for (Window window : WINDOWS)
        {
            SceneActions.resize(window.width(), window.height(), window.scale());
            boolean first = recipe == null;
            take(window, "closed", "book closed");
            actions.click("toggle");
            take(window, "grid", "showing grid");
            if (first)
            {
                hoverEverything();
                recipe = findPlaceable();
            }
            else
                open(recipe);
            take(window, "recipe", "showing recipe");
            if (first)
            {
                hoverEverything();
                place();
            }
            actions.click("back");
            actions.click("toggle");
        }
        overview.write(actions.folder().resolve("overview.png"));
        actions.out().println("          " + actions.folder().resolve("overview.png")
                + "  closed, grid, recipe in a wide, roomy and narrow window");
        SceneActions.resize(SceneActions.WIDTH, SceneActions.HEIGHT, SceneActions.SCALE);
    }

    // The book learns what a kind of screen has at its sides only once one has opened. The first must
    // not look any different for it.
    private void checkFirstOpening(String book)
    {
        GameThread.run(HostProbe::forgetSides);
        reopen.run();
        actions.expect("book " + book);
        GameThread.waitTicks(RELAYOUT_TICKS);
        List<Element> first = actions.look().elements();
        actions.check();
        GameThread.run(() -> Screens.rebuild(Screens.current()));
        GameThread.waitFrames();
        List<Element> again = actions.look().elements();
        List<String> moved = Stream.concat(
                        first.stream().filter(element -> !again.contains(element)).map(element -> "- " + element),
                        again.stream().filter(element -> !first.contains(element)).map(element -> "+ " + element))
                .toList();
        if (!moved.isEmpty())
            throw new SceneFailure("opened for the first time with the book " + book
                    + ", the screen changes when it is laid out again: " + String.join("; ", moved));
    }

    private void take(Window window, String state, String expected) throws IOException
    {
        actions.expect(expected);
        actions.park();
        GameThread.run(Stage::clearMessages);
        actions.check();
        overview.add(actions.capture(window.name() + "-" + state));
    }

    // Tooltips are where other mods' code runs under the book's cursor.
    private void hoverEverything()
    {
        for (Element element : actions.look().elements())
            if (element.owner() == Owner.BOOK)
                actions.point(element.name());
    }

    private String findPlaceable()
    {
        for (int page = 0; page < PAGES_TO_TRY; page++)
        {
            for (Element entry : actions.look().elements())
            {
                if (!entry.name().startsWith("entry:"))
                    continue;
                actions.click(entry.name());
                if (actions.look().shows(List.of("place", "enabled")))
                    return entry.name();
                actions.click("back");
            }
            if (!actions.look().has("next"))
                break;
            actions.click("next");
        }
        throw new SceneFailure("the book offers nothing this screen could take, the stage has to bring it");
    }

    // The pages go round, so it does not matter which one was left open.
    private void open(String entry)
    {
        for (int page = 0; page < PAGES_TO_SEARCH && !actions.look().has(entry); page++)
            actions.click("next");
        actions.click(entry);
    }

    private void place()
    {
        List<Element> before = screen();
        actions.click("place");
        GameThread.waitUntil("placing to change the screen", STEP_SECONDS,
                () -> !screenOf(ScreenProbe.read()).equals(before));
        actions.screenshot("placed");
    }

    private List<Element> screen()
    {
        return screenOf(actions.look());
    }

    private static List<Element> screenOf(ScreenProbe probe)
    {
        return probe.elements().stream().filter(element -> element.owner() == Owner.SCREEN).toList();
    }
}
