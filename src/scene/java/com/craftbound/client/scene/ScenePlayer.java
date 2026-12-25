package com.craftbound.client.scene;

import static com.craftbound.client.scene.GameThread.STEP_SECONDS;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.craftbound.client.screen.Screens;
import com.craftbound.obtained.PlayerItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;

// Plays steps in a world of its own and tells `out` how each went.
final class ScenePlayer
{
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final int SCALE = 3;
    // The world is flat and its spawn is not always the same. From here a block at 0 -60 2 is in reach.
    private static final String MARK = "tp @s 0.5 -60 0.5 0 30";
    // The server looks through the inventory for new items, and after it the client for new unlocks.
    private static final int SETTLE_COMMAND_TICKS = 2 * PlayerItems.SCAN_INTERVAL_TICKS + 5;

    private final Path folder;
    private boolean commanded = false;

    ScenePlayer(Path folder) throws IOException
    {
        this.folder = Files.createDirectories(folder);
    }

    void enter()
    {
        GameThread.run(Input::focus);
        resize(WIDTH, HEIGHT, SCALE);
        GameThread.runLoading(() -> Stage.enterWorld("scene-" + System.currentTimeMillis()));
        GameThread.waitUntil("the world", GameThread.LOADING_SECONDS, Stage::inWorld);
        GameThread.await(GameThread.ask(() -> Stage.command(MARK)));
        GameThread.waitTicks(SETTLE_COMMAND_TICKS);
    }

    void leave()
    {
        GameThread.runLoading(Stage::leaveWorld);
        GameThread.waitUntil("the title screen", GameThread.LOADING_SECONDS, Stage::atTitle);
    }

    // A scene about another mod starts with what it requires, and is skipped where that has no release.
    static boolean canPlay(List<SceneStep> steps)
    {
        return steps.stream().filter(step -> step.verb().equals("requires"))
                .allMatch(step -> Stage.modPresent(step.argument(0)));
    }

    private static void require(String mod)
    {
        if (!Stage.modPresent(mod))
            throw new SceneFailure(mod + " is not in this game");
    }

    // Stops at the first step that fails and leaves a picture and a description of the screen behind.
    boolean play(List<SceneStep> steps, PrintStream out) throws IOException
    {
        for (SceneStep step : steps)
        {
            try
            {
                perform(step, out);
                out.println("  ok      " + step.source());
            }
            catch (SceneFailure e)
            {
                out.println("  FAILED  " + step.source() + "\n          " + e.getMessage());
                screenshot("failed", out);
                Files.writeString(folder.resolve("failed.txt"), GameThread.ask(ScreenProbe::read).describe(true));
                return false;
            }
        }
        return true;
    }

    private void perform(SceneStep step, PrintStream out)
    {
        if (step.verb().equals(SceneStep.COMMAND))
        {
            GameThread.await(GameThread.ask(() -> Stage.command(step.argument(0))));
            commanded = true;
            return;
        }
        if (commanded)
            GameThread.waitTicks(SETTLE_COMMAND_TICKS);
        commanded = false;

        switch (step.verb())
        {
            case "requires" -> require(step.argument(0));
            case "open" -> openInventory(step.argument(0));
            case "use" -> use(new BlockPos(step.number(0), step.number(1), step.number(2)));
            case "hover" -> point(step.argument(0));
            case "click" ->
            {
                point(step.argument(0));
                GameThread.run(() -> Input.click(step.has("right") ? 1 : 0, step.has("shift")));
            }
            case "scroll" ->
            {
                point(step.argument(0));
                GameThread.run(() -> Input.scroll(step.argument(1).equals("down") ? -1 : 1));
            }
            case "press" -> GameThread.run(() -> Input.press(step.argument(0), step.has("shift")));
            case "type" -> GameThread.run(() -> Input.type(step.argument(0)));
            case "size" -> resize(step.number(0), step.number(1), step.number(2));
            case "wait" -> GameThread.waitTicks(step.number(0));
            case "clear" -> GameThread.run(Stage::clearMessages);
            case "expect" -> GameThread.waitUntil("that to show", STEP_SECONDS,
                    () -> ScreenProbe.read().shows(step.arguments()));
            case "expect-not" -> GameThread.waitUntil("that to go", STEP_SECONDS,
                    () -> !ScreenProbe.read().shows(step.arguments()));
            case "screenshot" -> screenshot(step.argument(0), out);
            case "dump" -> out.print(GameThread.ask(ScreenProbe::read).describe(step.has("all")).indent(10));
            default -> throw new SceneFailure("there is no step '" + step.verb() + "', see docs/scenes.md");
        }
        GameThread.waitFrames();
    }

    // The game only takes a scale that fits the window, so the window goes first.
    private void resize(int width, int height, int scale)
    {
        GameThread.run(() -> Stage.resize(width, height));
        GameThread.waitUntil("the window to be " + width + "x" + height, STEP_SECONDS,
                () -> Stage.resized(width, height));
        GameThread.run(() -> Stage.scale(scale));
    }

    private void openInventory(String screen)
    {
        if (!screen.equals("inventory"))
            throw new SceneFailure("only the inventory opens by itself, 'use' a block for its screen");
        GameThread.run(() -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        park();
    }

    private void use(BlockPos block)
    {
        GameThread.run(() -> Stage.use(block));
        GameThread.waitUntil("a screen", STEP_SECONDS, () -> Screens.current() != null);
        park();
    }

    // Opening a screen puts the cursor in the middle, over whatever happens to be there.
    private void park()
    {
        GameThread.run(() -> Input.move(0, 0));
    }

    // `here` leaves the cursor where it is, which in the world is the crosshair.
    private void point(String name)
    {
        if (name.equals("here"))
            return;
        GameThread.run(() ->
        {
            var area = ScreenProbe.read().find(name).area();
            Input.move(area.x() + area.width() / 2.0, area.y() + area.height() / 2.0);
        });
        GameThread.waitFrames();
    }

    private void screenshot(String name, PrintStream out)
    {
        GameThread.waitFrames();
        Path file = folder.resolve(name + ".png");
        GameThread.await(GameThread.ask(() -> Stage.screenshot(file)));
        out.println("          " + file);
    }
}
