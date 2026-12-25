package com.craftbound.client.scene;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// Runs from a thread of its own, so a scene reads top to bottom while the game goes on. Plays the
// scenes it was started with, or stays up and plays what is sent to it.
final class SceneRunner extends Thread
{
    // The game's own output is wrapped into its log, so results go to the real one.
    private static final PrintStream OUT =
            new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);

    private final Path scenes = Path.of(System.getProperty("craftbound.scenes.source"));
    private final Path output = Path.of(System.getProperty("craftbound.scenes.output"));

    SceneRunner()
    {
        super("Scene runner");
        setDaemon(true);
    }

    @Override
    public void run()
    {
        boolean passed = false;
        try
        {
            GameThread.waitUntil("the title screen", GameThread.LOADING_SECONDS, Stage::atTitle);
            passed = Boolean.getBoolean("craftbound.scenes.live") ? serve() : playAll();
        }
        catch (Throwable e)
        {
            e.printStackTrace(OUT);
        }
        Runtime.getRuntime().halt(passed ? 0 : 1);
    }

    private boolean playAll() throws IOException
    {
        boolean passed = true;
        for (String scene : System.getProperty("craftbound.scenes").split(","))
        {
            List<SceneStep> steps = read(scene);
            if (!ScenePlayer.canPlay(steps))
            {
                OUT.println("skipped " + scene);
                continue;
            }
            OUT.println("scene " + scene);
            ScenePlayer player = new ScenePlayer(output.resolve(scene));
            player.enter();
            passed &= player.play(steps, OUT);
            player.leave();
        }
        return passed;
    }

    private List<SceneStep> read(String scene) throws IOException
    {
        Path file = scenes.resolve(scene + ".scene");
        if (!Files.exists(file))
            throw new SceneFailure("there is no scene " + file);
        return SceneStep.parse(Files.readString(file));
    }

    // `restart` begins a fresh world, playing a scene in it when one is named. The world stays as the
    // last request left it.
    private boolean serve() throws IOException
    {
        ScenePlayer player = new ScenePlayer(output.resolve("live"));
        player.enter();
        try (LiveRequests requests = new LiveRequests(output.resolve("live")))
        {
            requests.answerEach((request, out) ->
            {
                for (SceneStep step : SceneStep.parse(request))
                {
                    List<SceneStep> steps = List.of(step);
                    if (step.verb().equals("restart"))
                    {
                        steps = step.arguments().isEmpty() ? List.of() : read(step.argument(0));
                        player.leave();
                        player.enter();
                    }
                    if (!player.play(steps, out))
                        return;
                }
            });
        }
        return true;
    }
}
