package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.craftbound.client.scene.Input;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;

// The game asks the real keyboard which modifiers are down, which knows nothing of a scene's keys.
@Mixin(InputConstants.class)
public abstract class HeldKeysMixin
{
    //? if >=1.21.10 {
    /*@Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void craftbound$heldByScene(Window window, int key, CallbackInfoReturnable<Boolean> held)
    *///?} else {
    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void craftbound$heldByScene(long window, int key, CallbackInfoReturnable<Boolean> held)
    //?}
    {
        held.setReturnValue(Input.holding(key));
    }
}
