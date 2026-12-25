package com.craftbound.client.scene;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;

// Steps sent to a running game as files: `request` comes in, `response` goes out, and `ready` is
// there for as long as anyone is listening. scripts/scenes is the other side.
final class LiveRequests implements AutoCloseable
{
    interface Answer
    {
        void to(String request, PrintStream out) throws IOException;
    }

    // Nobody sees the game, so one left behind has to end by itself.
    private static final Duration IDLE_LIMIT = Duration.ofMinutes(30);
    private static final int POLL_MILLIS = 50;
    // Drawing for nobody takes a whole core.
    private static final int IDLE_FRAMES = 10;

    private final Path request;
    private final Path response;
    private final Path ready;

    LiveRequests(Path folder) throws IOException
    {
        request = folder.resolve("request");
        response = folder.resolve("response");
        ready = Files.writeString(folder.resolve("ready"), String.valueOf(ProcessHandle.current().pid()));
    }

    void answerEach(Answer answer) throws IOException
    {
        Instant last = Instant.now();
        GameThread.run(() -> Stage.frameRate(IDLE_FRAMES));
        while (Duration.between(last, Instant.now()).compareTo(IDLE_LIMIT) < 0)
        {
            if (!Files.exists(request))
            {
                GameThread.pause(POLL_MILLIS);
                continue;
            }
            String steps = Files.readString(request);
            Files.delete(request);
            if (steps.strip().equals("stop"))
                return;
            GameThread.run(() -> Stage.frameRate(Stage.UNLIMITED_FRAMES));
            answer(answer, steps);
            GameThread.run(() -> Stage.frameRate(IDLE_FRAMES));
            last = Instant.now();
        }
    }

    // Written aside and moved, so a reader never sees half of it.
    private void answer(Answer answer, String steps) throws IOException
    {
        Path draft = response.resolveSibling("response.part");
        try (PrintStream out = new PrintStream(Files.newOutputStream(draft), false, StandardCharsets.UTF_8))
        {
            try
            {
                answer.to(steps, out);
            }
            catch (SceneFailure e)
            {
                out.println("  FAILED  " + e.getMessage());
            }
        }
        Files.move(draft, response, StandardCopyOption.ATOMIC_MOVE);
    }

    @Override
    public void close() throws IOException
    {
        Files.deleteIfExists(ready);
    }
}
