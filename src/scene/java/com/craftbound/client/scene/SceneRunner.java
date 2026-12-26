package com.craftbound.client.scene;

import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

// Runs from a thread of its own, so a scene reads top to bottom while the game goes on. Plays the
// scenes it was started with, or stays up and plays what is sent to it.
final class SceneRunner extends Thread
{
    // The game's own output is wrapped into its log, so results go to the real one.
    private static final PrintStream OUT =
            new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);

    private final SceneFiles files = new SceneFiles(Path.of(System.getProperty("craftbound.scenes.source")));
    private final ErrorLog errors = ErrorLog.listen();
    private final Coverage coverage = new Coverage();
    private final Path output = Path.of(System.getProperty("craftbound.scenes.output"));

    SceneRunner()
    {
        super("Scene runner");
        setDaemon(true);
    }

    @Override
    public void run()
    {
        boolean completed = false;
        try
        {
            GameThread.waitUntil("the title screen", GameThread.LOADING_SECONDS, Stage::atTitle);
            if (Boolean.getBoolean("craftbound.scenes.live"))
                serve();
            // scripts/scenes looks for the file. A failed scene is no failure of the build, which would
            // bury what the scene said under Gradle's advice.
            else if (playAll())
                Files.createFile(output.resolve("passed"));
            completed = true;
        }
        catch (Throwable e)
        {
            e.printStackTrace(OUT);
        }
        Runtime.getRuntime().halt(completed ? 0 : 1);
    }

    // Every screen that takes recipes has to have been toured, except those of mods that only join in
    // with -PsceneMods.
    private boolean playAll() throws IOException
    {
        boolean passed = true;
        String named = System.getProperty("craftbound.scenes");
        for (String scene : named.isEmpty() ? files.all() : List.of(named.split(",")))
        {
            List<SceneStep> steps = files.read(scene);
            if (!ScenePlayer.canPlay(steps))
            {
                finish(scene, "skipped " + scene);
                continue;
            }
            passed &= play(scene, steps);
        }
        List<String> missing = named.isEmpty() ? coverage.missing() : List.of();
        boolean excused = Boolean.getBoolean("craftbound.scenes.mods");
        if (!missing.isEmpty())
            OUT.println((excused ? "note    " : "FAILED  ")
                    + "these take recipes but have no stage in scenes/stages: " + String.join(", ", missing));
        return passed && (excused || missing.isEmpty());
    }

    // What a scene did is worth reading only where it failed.
    private boolean play(String scene, List<SceneStep> steps) throws IOException
    {
        Instant start = Instant.now();
        var said = new ByteArrayOutputStream();
        ScenePlayer player = new ScenePlayer(output.resolve(scene), errors, coverage);
        player.enter();
        boolean passed = player.play(steps, new PrintStream(said, true, StandardCharsets.UTF_8));
        player.leave();
        finish(scene, (passed ? "ok      " : "FAILED  ") + scene + "  "
                + Duration.between(start, Instant.now()).toSeconds() + " s  " + output.resolve(scene));
        if (!passed)
            OUT.print(said.toString(StandardCharsets.UTF_8));
        return passed;
    }

    // scripts/scenes reads the file to tell which scenes a game that died left out.
    private void finish(String scene, String verdict) throws IOException
    {
        OUT.println(verdict);
        Files.writeString(output.resolve("finished"), scene + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    // `restart` begins a fresh world, playing a scene in it when one is named. The world stays as the
    // last request left it.
    private void serve() throws IOException
    {
        ScenePlayer player = new ScenePlayer(output.resolve("live"), errors, coverage);
        player.enter();
        try (LiveRequests requests = new LiveRequests(output.resolve("live")))
        {
            requests.answerEach((request, out) ->
            {
                for (SceneStep step : files.parse(request))
                {
                    List<SceneStep> steps = List.of(step);
                    if (step.verb().equals("restart"))
                    {
                        steps = step.arguments().isEmpty() ? List.of() : files.read(step.argument(0));
                        player.leave();
                        player.enter();
                    }
                    if (!player.play(steps, out))
                        return;
                }
            });
        }
    }
}
