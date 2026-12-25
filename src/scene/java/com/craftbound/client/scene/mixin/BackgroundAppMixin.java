package com.craftbound.client.scene.mixin;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mojang.blaze3d.platform.GLX;

// Without a menu bar macOS gives the game no dock icon and never brings it to the front.
@Mixin(GLX.class)
public abstract class BackgroundAppMixin
{
    @Redirect(method = "_initGlfw", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwInit()Z"))
    private static boolean craftbound$initInBackground()
    {
        GLFW.glfwInitHint(GLFW.GLFW_COCOA_MENUBAR, GLFW.GLFW_FALSE);
        return GLFW.glfwInit();
    }
}
