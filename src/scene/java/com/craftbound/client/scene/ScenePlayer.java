package com.craftbound.client.scene;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.craftbound.obtained.PlayerItems;

import net.minecraft.core.BlockPos;

// Plays steps in a world of its own and tells `out` how each went.
final class ScenePlayer
{
    // The world is flat and its spawn is not always the same. From here a block at 0 -60 2 is in reach.
    private static final String MARK = "tp @s 0.5 -60 0.5 0 30";
    // Nothing walks into the picture.
    //? if >=1.21.11 {
    /*private static final String NO_MOBS = "gamerule spawn_mobs false";
    *///?} else {
    private static final String NO_MOBS = "gamerule doMobSpawning false";
    //?}
    // The server looks through the inventory for new items, and after it the client for new unlocks.
    private static final int SETTLE_COMMAND_TICKS = 2 * PlayerItems.SCAN_INTERVAL_TICKS + 5;

    private final Path folder;
    private final ErrorLog errors;
    private final Coverage coverage;
    private boolean commanded = false;

    ScenePlayer(Path folder, ErrorLog errors, Coverage coverage) throws IOException
    {
        this.folder = Files.createDirectories(folder);
        this.errors = errors;
        this.coverage = coverage;
    }

    void enter()
    {
        GameThread.run(Input::focus);
        SceneActions.resize(SceneActions.WIDTH, SceneActions.HEIGHT, SceneActions.SCALE);
        GameThread.runLoading(() -> Stage.enterWorld("scene-" + System.currentTimeMillis()));
        GameThread.waitUntil("the world", GameThread.LOADING_SECONDS, Stage::inWorld);
        GameThread.await(GameThread.ask(() -> Stage.command(NO_MOBS)));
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
        SceneActions actions = new SceneActions(folder, out);
        for (SceneStep step : steps)
        {
            try
            {
                perform(step, actions);
                List<String> logged = errors.take();
                if (!logged.isEmpty())
                    throw new SceneFailure("the log says: " + String.join("; ", logged));
                out.println("  ok      " + step.source());
            }
            catch (SceneFailure e)
            {
                out.println("  FAILED  " + step.source() + "\n          " + e.getMessage());
                out.println("          " + actions.capture("failed"));
                Files.writeString(folder.resolve("failed.txt"), actions.look().describe(true));
                return false;
            }
        }
        return true;
    }

    private void perform(SceneStep step, SceneActions actions) throws IOException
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
            case "config" ->
            {
                GameThread.run(() -> Stage.config(step.argument(0), step.argument(1)));
                commanded = true;
            }
            case "open" -> open(step.argument(0), actions);
            case "use" -> use(step, actions);
            case "hover" -> actions.point(step.argument(0));
            case "click" -> actions.click(step.argument(0), step.has("right") ? 1 : 0, step.has("shift"));
            case "scroll" ->
            {
                actions.point(step.argument(0));
                GameThread.run(() -> Input.scroll(step.argument(1).equals("down") ? -1 : 1));
            }
            case "press" -> GameThread.run(() -> Input.press(step.argument(0), step.has("shift")));
            case "type" -> GameThread.run(() -> Input.type(step.argument(0)));
            case "size" -> SceneActions.resize(step.number(0), step.number(1), step.number(2));
            case "wait" -> GameThread.waitTicks(step.number(0));
            case "clear" -> GameThread.run(Stage::clearMessages);
            case "expect" -> actions.expect(step.arguments().toArray(String[]::new));
            case "expect-not" -> actions.expectNot(step.arguments().toArray(String[]::new));
            case "check" -> actions.check();
            case "screenshot" -> actions.screenshot(step.argument(0));
            case "dump" -> actions.out().print(actions.look().describe(step.has("all")).indent(10));
            case "tour" ->
            {
                new Tour(actions).play();
                GameThread.run(coverage::tour);
            }
            case "gallery" -> new Gallery(actions).play();
            default -> throw new SceneFailure("there is no step '" + step.verb() + "', see docs/scenes.md");
        }
        GameThread.waitFrames();
    }

    private static void open(String screen, SceneActions actions)
    {
        if (!screen.equals("inventory"))
            throw new SceneFailure("only the inventory opens by itself, 'use' a block for its screen");
        actions.openInventory();
    }

    // A block by its place, or the nearest entity by its type.
    private static void use(SceneStep step, SceneActions actions)
    {
        if (step.arguments().size() == 1)
            actions.use(step.argument(0));
        else
            actions.use(new BlockPos(step.number(0), step.number(1), step.number(2)));
    }
}
