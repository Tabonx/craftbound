package com.craftbound.client.scene;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import com.craftbound.client.screen.Screens;

import net.minecraft.client.Minecraft;

// How the scene's thread talks to the game's: it hands over work, asks questions and waits.
public final class GameThread
{
    // How many times faster than in a normal game both sides tick.
    public static final int SPEED = 5;
    static final int STEP_SECONDS = 20;
    static final int LOADING_SECONDS = 180;
    private static final int SETTLE_FRAMES = 3;
    private static final int POLL_MILLIS = 5;

    private static volatile long frames = 0;
    private static volatile int ticks = 0;

    static void frameDrawn()
    {
        frames++;
    }

    // Counted by the client itself, as a screen can pause the game.
    static void ticked()
    {
        ticks++;
    }

    static void run(Runnable action)
    {
        await(CompletableFuture.runAsync(action, Minecraft.getInstance()), STEP_SECONDS);
    }

    // For work that swaps worlds. The game drops whatever else is queued meanwhile, so nothing is
    // asked of it until this returns.
    static void runLoading(Runnable action)
    {
        await(CompletableFuture.runAsync(action, Minecraft.getInstance()), LOADING_SECONDS);
    }

    static <T> T ask(Supplier<T> question)
    {
        return await(CompletableFuture.supplyAsync(question, Minecraft.getInstance()), STEP_SECONDS);
    }

    static <T> T await(CompletableFuture<T> future)
    {
        return await(future, STEP_SECONDS);
    }

    private static <T> T await(CompletableFuture<T> future, int seconds)
    {
        try
        {
            return future.orTimeout(seconds, TimeUnit.SECONDS).join();
        }
        catch (CompletionException e)
        {
            if (e.getCause() instanceof SceneFailure failure)
                throw failure;
            if (e.getCause() instanceof TimeoutException)
                throw new SceneFailure("the game did not answer within " + seconds + " s", e);
            throw new SceneFailure(String.valueOf(e.getCause()), e.getCause());
        }
    }

    static void waitFrames()
    {
        long until = frames + SETTLE_FRAMES;
        waitUntil("a frame", STEP_SECONDS, () -> frames >= until);
    }

    static void waitTicks(int ticks)
    {
        int until = GameThread.ticks + ticks;
        waitUntil(ticks + " ticks", STEP_SECONDS + ticks / 20, () -> GameThread.ticks >= until);
    }

    static void waitUntil(String what, int seconds, Supplier<Boolean> condition)
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (!ask(condition))
        {
            if (System.nanoTime() > deadline)
                throw new SceneFailure("waited " + seconds + " s for " + what + ", the screen is "
                        + ask(() -> String.valueOf(Screens.current())));
            pause(POLL_MILLIS);
        }
    }

    static void pause(int millis)
    {
        try
        {
            Thread.sleep(millis);
        }
        catch (InterruptedException e)
        {
            throw new SceneFailure("interrupted", e);
        }
    }

    private GameThread() {}
}
