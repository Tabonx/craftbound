package com.craftbound.client.scene;

import static com.craftbound.client.scene.GameThread.STEP_SECONDS;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.craftbound.obtained.PlayerItems;

import net.minecraft.core.BlockPos;

// Plays steps in a world of its own and tells `out` how each went.
final class ScenePlayer
{
    // The world is flat and its spawn is not always the same. From here a block at 0 -60 2 is in reach.
    private static final String MARK = "tp @s 0.5 -60 0.5 0 30";
    // Nothing walks into the picture.
    private static final String NO_MOBS = Stage.gameRule("doMobSpawning", "false");
    private static final String FAST = "tick rate " + 20 * GameThread.SPEED;
    // A sky and shadows that are the same in every picture.
    private static final String NOON = "time set noon";
    private static final int TAKEN_TICKS = 2;
    private static final int SCAN_TICKS = PlayerItems.SCAN_INTERVAL_TICKS + 5;

    private final Path folder;
    private final ErrorLog errors;
    private final Coverage coverage;
    // The command whose effect nobody waited for yet, null for none.
    private String unsettled = null;
    private String world;
    // Null in singleplayer.
    private DedicatedServer server = null;
    private boolean lan = false;
    private final List<SceneStep> played = new ArrayList<>();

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
        world = "scene-" + System.currentTimeMillis();
        played.clear();
        GameThread.runLoading(() -> Stage.enterWorld(world));
        arrive(FAST, NOON, NO_MOBS, MARK);
    }

    private void enterServer(String kind, boolean asLan)
    {
        leave();
        lan = asLan;
        server = DedicatedServer.start(kind, folder.resolve("server.log"), false);
        GameThread.runLoading(() -> Stage.joinServer(world, DedicatedServer.address(), lan));
        arrive(FAST, NOON, NO_MOBS, MARK);
    }

    private void changeServer(String kind)
    {
        command("save-all flush");
        leave();
        server = DedicatedServer.start(kind, folder.resolve("server.log"), true);
        rejoin();
    }

    private void arrive(String... commands)
    {
        GameThread.waitUntil("the world", GameThread.LOADING_SECONDS, Stage::inWorld);
        for (String command : commands)
            command(command);
        settle();
    }

    private void rejoin()
    {
        disconnect();
        GameThread.runLoading(server == null
                ? () -> Stage.reenterWorld(world)
                : () -> Stage.joinServer(world, DedicatedServer.address(), lan));
        arrive(FAST);
    }

    private void command(String command)
    {
        if (server == null)
            GameThread.await(GameThread.ask(() -> Stage.command(command)));
        else
            server.command(command);
    }

    private int serverTicks()
    {
        return server == null ? Stage.serverTicks() : server.ticks();
    }

    // The server looks through the inventory for new items, and after it the client for new unlocks.
    private void settle()
    {
        waitForServer(SCAN_TICKS);
        GameThread.waitTicks(SCAN_TICKS);
    }

    private void waitForServer(int ticks)
    {
        int until = GameThread.ask(this::serverTicks) + ticks;
        GameThread.waitUntil("the server", STEP_SECONDS, () -> serverTicks() >= until);
    }

    void leave()
    {
        disconnect();
        if (server != null)
            server.close();
        server = null;
    }

    private static void disconnect()
    {
        GameThread.runLoading(Stage::leaveWorld);
        GameThread.waitUntil("the title screen", GameThread.LOADING_SECONDS, Stage::atTitle);
    }

    // A scene about another mod starts with what it requires, and is skipped where that has no release.
    static boolean canPlay(List<SceneStep> steps)
    {
        return steps.stream().filter(step -> step.verb().equals("requires"))
                .allMatch(ScenePlayer::met);
    }

    private static boolean met(SceneStep requirement)
    {
        return Stage.modPresent(requirement.argument(0),
                requirement.arguments().size() > 1 ? requirement.argument(1) : Stage.ANY_VERSION);
    }

    private static void require(SceneStep step)
    {
        if (!met(step))
            throw new SceneFailure("this game has no " + String.join(" ", step.arguments()));
    }

    // Stops at the first step that fails and leaves a picture and a description of the screen behind.
    boolean play(List<SceneStep> steps, PrintStream out) throws IOException
    {
        SceneActions actions = new SceneActions(folder, out);
        for (SceneStep step : steps)
        {
            try
            {
                played.add(step);
                perform(step, actions);
                List<String> logged = errors.take();
                if (server != null)
                    logged.addAll(server.takeErrors());
                if (!logged.isEmpty())
                    throw new SceneFailure("the log says: " + String.join("; ", logged));
                out.println("  ok      " + step.source());
            }
            catch (SceneFailure e)
            {
                out.println("  FAILED  " + step.source() + "\n          " + e.getMessage());
                out.println("          " + actions.captureAtOnce("failed"));
                Files.writeString(folder.resolve("failed.txt"), actions.look().describe(true));
                return false;
            }
        }
        return true;
    }

    // Null for a step that is none.
    private static String commandOf(SceneStep step)
    {
        return switch (step.verb())
        {
            case SceneStep.COMMAND -> step.argument(0);
            case "gamerule" -> Stage.gameRule(step.argument(0), step.argument(1));
            default -> null;
        };
    }

    private void perform(SceneStep step, SceneActions actions) throws IOException
    {
        String command = commandOf(step);
        String kind = command == null ? null : command.split(" ")[0];
        if (unsettled != null && !unsettled.equals(kind))
            settle();
        // The server takes what a click sent with its next tick, so a command could overtake it.
        if (command != null && unsettled == null)
            waitForServer(TAKEN_TICKS);
        unsettled = kind;
        if (command != null)
        {
            command(command);
            return;
        }

        switch (step.verb())
        {
            case "requires" -> require(step);
            case "server" -> enterServer(step.argument(0), step.has("lan"));
            case "upgrade" -> changeServer(step.argument(0));
            case "config" ->
            {
                if (server != null)
                    throw new SceneFailure("'config' does not reach a server");
                GameThread.run(() -> Stage.config(step.argument(0), step.argument(1)));
                unsettled = step.verb();
            }
            case "rejoin" -> rejoin();
            case "open" -> open(step.argument(0), actions);
            case "use" -> use(step, actions);
            case "hover" -> actions.point(step.argument(0));
            case "click" -> actions.click(step.argument(0), step.has("right") ? 1 : 0, step.has("shift"));
            case "scroll" ->
            {
                actions.point(step.argument(0));
                double notches = step.arguments().size() > 2 ? step.decimal(2) : 1;
                GameThread.run(() -> Input.scroll(step.argument(1).equals("down") ? -notches : notches));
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
                List<SceneStep> again = SceneStep.opening(played);
                if (again.isEmpty())
                    throw new SceneFailure("a tour opens the screen again, so a 'use' or 'open' has to come first");
                new Tour(actions, () -> reopen(again, actions)).play();
                GameThread.run(coverage::tour);
            }
            case "gallery" -> new Gallery(actions).play();
            default -> throw new SceneFailure("there is no step '" + step.verb() + "', see docs/scenes.md");
        }
        GameThread.waitFrames();
    }

    private void reopen(List<SceneStep> steps, SceneActions actions)
    {
        actions.closeScreen();
        try
        {
            for (SceneStep step : steps)
                perform(step, actions);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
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
