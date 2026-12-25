package com.craftbound.client.scene.mixin;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.Window;

// The game draws into its own framebuffer, so it needs a window but nobody has to see it. One pixel
// per point keeps screenshots the same size on a retina display.
//? if >=26.1 {
/*@Mixin(GLX.class)
*///?} else {
@Mixin(Window.class)
//?}
public abstract class HiddenWindowMixin
{
    //? if >=26.1 {
    /*@Redirect(method = "_initGlfw",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwDefaultWindowHints()V"))
    private static void craftbound$hide()
    *///?} else {
    @Redirect(method = "<init>",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwDefaultWindowHints()V"))
    private void craftbound$hide()
    //?}
    {
        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_COCOA_RETINA_FRAMEBUFFER, GLFW.GLFW_FALSE);
    }
}
