package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.craftbound.client.scene.GameThread;

import net.minecraft.client.Minecraft;

// Scenes mostly wait for ticks. The server is told to go faster by command, the client only follows
// a slower one.
@Mixin(Minecraft.class)
public abstract class FastTicksMixin
{
    @Inject(method = "getTickTargetMillis", at = @At("RETURN"), cancellable = true)
    private void craftbound$fast(float millis, CallbackInfoReturnable<Float> target)
    {
        target.setReturnValue(target.getReturnValueF() / GameThread.SPEED);
    }
}
