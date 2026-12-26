package com.craftbound.client.scene;

import static com.craftbound.client.scene.GameThread.STEP_SECONDS;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

import com.craftbound.client.book.BookProbe;
import com.craftbound.client.book.Rect;
import com.craftbound.client.screen.Screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;

// What a player can do and see, each ending once the game has drawn the result.
record SceneActions(Path folder, PrintStream out)
{
    static final int WIDTH = 1280;
    static final int HEIGHT = 720;
    static final int SCALE = 3;
    private static final int SETTLE_TICKS = 5;
    private static final int APPEAR_SECONDS = 5;

    // The game only takes a scale that fits the window, so the window goes first.
    static void resize(int width, int height, int scale)
    {
        GameThread.run(() -> Stage.resize(width, height));
        GameThread.waitUntil("the window to be " + width + "x" + height, STEP_SECONDS,
                () -> Stage.resized(width, height));
        GameThread.run(() -> Stage.scale(scale));
        GameThread.waitFrames();
    }

    void openInventory()
    {
        GameThread.run(() -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        park();
    }

    void use(BlockPos block)
    {
        opening(() -> Stage.use(block));
    }

    void use(String entityType)
    {
        opening(() -> Stage.use(entityType));
    }

    private void opening(Runnable use)
    {
        GameThread.run(use);
        GameThread.waitUntil("a screen", STEP_SECONDS, () -> Screens.current() != null);
        park();
    }

    void closeScreen()
    {
        GameThread.run(() -> Minecraft.getInstance().player.closeContainer());
        GameThread.waitUntil("the screen to close", STEP_SECONDS, () -> Screens.current() == null);
    }

    // Opening a screen puts the cursor in the middle, over whatever happens to be there.
    void park()
    {
        GameThread.run(() -> Input.move(0, 0));
        GameThread.waitFrames();
    }

    // `here` leaves the cursor where it is, which in the world is the crosshair.
    void point(String name)
    {
        if (name.equals("here"))
            return;
        GameThread.waitUntil("'" + name + "' to show", APPEAR_SECONDS, () -> ScreenProbe.read().has(name));
        GameThread.run(() ->
        {
            Rect area = ScreenProbe.read().find(name).area();
            Input.move(area.x() + area.width() / 2.0, area.y() + area.height() / 2.0);
        });
        GameThread.waitFrames();
    }

    void click(String name)
    {
        click(name, 0, false);
    }

    void click(String name, int button, boolean shift)
    {
        point(name);
        GameThread.run(() ->
        {
            SoundProbe.forget();
            Input.click(button, shift);
        });
        GameThread.waitFrames();
        // The server answers with a new player, and the next step is meant for that one.
        if (name.equals("button:respawn"))
            GameThread.waitUntil("the respawn", STEP_SECONDS, Stage::alive);
    }

    ScreenProbe look()
    {
        return GameThread.ask(ScreenProbe::read);
    }

    void expect(String... words)
    {
        GameThread.waitUntil("'" + String.join(" ", words) + "' to show", STEP_SECONDS,
                () -> ScreenProbe.read().shows(List.of(words)));
    }

    void expectNot(String... words)
    {
        // A toast goes by itself, so waiting for that would prove nothing.
        if (words[0].equals("toast") && look().shows(List.of(words)))
            throw new SceneFailure("'" + String.join(" ", words) + "' is showing");
        GameThread.waitUntil("'" + String.join(" ", words) + "' to go", STEP_SECONDS,
                () -> !ScreenProbe.read().shows(List.of(words)));
    }

    void check()
    {
        List<String> problems = GameThread.ask(ScreenProbe::layoutProblems);
        if (!problems.isEmpty())
            throw new SceneFailure(String.join(", ", problems));
    }

    // A picture is there to be looked at, so what can be told without looking is checked first.
    Path screenshot(String name)
    {
        check();
        Path file = capture(name);
        out.println("          " + file);
        return file;
    }

    Path capture(String name)
    {
        GameThread.waitTicks(SETTLE_TICKS);
        GameThread.waitUntil("the grid to settle", STEP_SECONDS,
                () -> ScreenProbe.book() == null || BookProbe.settled(ScreenProbe.book()));
        GameThread.waitUntil("the world to be drawn", STEP_SECONDS, Stage::drawn);
        return captureAtOnce(name);
    }

    // Also where nothing settles, which may be what failed.
    Path captureAtOnce(String name)
    {
        GameThread.waitFrames();
        Path file = folder.resolve(name + ".png");
        GameThread.await(GameThread.ask(() -> Stage.screenshot(file)));
        return file;
    }
}
