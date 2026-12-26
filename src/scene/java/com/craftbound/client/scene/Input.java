package com.craftbound.client.scene;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;

// Plays input through the callbacks the game registered with GLFW, so it takes the very path a real
// mouse and keyboard would, whatever the Minecraft version does behind them.
public final class Input
{
    private static final Set<Integer> HELD = ConcurrentHashMap.newKeySet();

    public static boolean holding(int key)
    {
        return HELD.contains(key);
    }

    static void focus()
    {
        registered(GLFW::glfwSetWindowFocusCallback).invoke(window(), true);
    }

    static void move(double guiX, double guiY)
    {
        var window = Minecraft.getInstance().getWindow();
        double x = guiX * window.getScreenWidth() / window.getGuiScaledWidth();
        double y = guiY * window.getScreenHeight() / window.getGuiScaledHeight();
        registered(GLFW::glfwSetCursorPosCallback).invoke(window(), x, y);
    }

    // Mods round where the cursor is each their own way.
    static boolean pointsAt(int guiX, int guiY)
    {
        var game = Minecraft.getInstance();
        var window = game.getWindow();
        double x = game.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = game.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        return Math.abs(x - guiX) < 2 && Math.abs(y - guiY) < 2;
    }

    static void click(int button, boolean shift)
    {
        whileShifted(shift, () ->
        {
            var mouse = registered(GLFW::glfwSetMouseButtonCallback);
            mouse.invoke(window(), button, GLFW.GLFW_PRESS, modifiers());
            mouse.invoke(window(), button, GLFW.GLFW_RELEASE, modifiers());
        });
    }

    static void scroll(double amount)
    {
        registered(GLFW::glfwSetScrollCallback).invoke(window(), 0, amount);
    }

    static void press(String name, boolean shift)
    {
        int key = keyNamed(name);
        whileShifted(shift, () -> tap(key, name.length() == 1 && !shift ? name : ""));
    }

    static void type(String text)
    {
        var typed = registered(GLFW::glfwSetCharModsCallback);
        if (typed != null)
            text.codePoints().forEach(codePoint -> typed.invoke(window(), codePoint, 0));
        else
        {
            var plain = registered(GLFW::glfwSetCharCallback);
            text.codePoints().forEach(codePoint -> plain.invoke(window(), codePoint));
        }
    }

    private static void whileShifted(boolean shift, Runnable input)
    {
        if (!shift)
        {
            input.run();
            return;
        }
        HELD.add(GLFW.GLFW_KEY_LEFT_SHIFT);
        try
        {
            input.run();
        }
        finally
        {
            // The game queues what the callbacks told it, and asks for shift only then.
            Minecraft.getInstance().execute(() -> HELD.remove(GLFW.GLFW_KEY_LEFT_SHIFT));
        }
    }

    // A key with a character on it types it before it is let go.
    private static void tap(int key, String character)
    {
        var keyboard = registered(GLFW::glfwSetKeyCallback);
        int scanCode = GLFW.glfwGetKeyScancode(key);
        keyboard.invoke(window(), key, scanCode, GLFW.GLFW_PRESS, modifiers());
        type(character);
        keyboard.invoke(window(), key, scanCode, GLFW.GLFW_RELEASE, modifiers());
    }

    private static int keyNamed(String name)
    {
        try
        {
            return InputConstants.getKey("key.keyboard." + name).getValue();
        }
        catch (IllegalArgumentException e)
        {
            throw new SceneFailure("no key named '" + name + "', use the game's names such as e, escape or left.shift");
        }
    }

    private static int modifiers()
    {
        return holding(GLFW.GLFW_KEY_LEFT_SHIFT) ? GLFW.GLFW_MOD_SHIFT : 0;
    }

    private interface Setter<I, C extends I>
    {
        C set(long window, I callback);
    }

    // GLFW only tells which callback is set when it is replaced.
    private static <I, C extends I> C registered(Setter<I, C> setter)
    {
        C callback = setter.set(window(), null);
        setter.set(window(), callback);
        return callback;
    }

    static long window()
    {
        //? if >=1.21.10 {
        /*return Minecraft.getInstance().getWindow().handle();
        *///?} else {
        return Minecraft.getInstance().getWindow().getWindow();
        //?}
    }

    private Input() {}
}
