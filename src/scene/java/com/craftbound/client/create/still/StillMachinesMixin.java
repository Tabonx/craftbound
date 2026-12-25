package com.craftbound.client.create.still;

import net.createmod.catnip.animation.AnimationTickHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Create turns its machines by this clock, in the world and in recipes.
@Mixin(value = AnimationTickHolder.class, remap = false)
public abstract class StillMachinesMixin
{
    @Inject(method = {"getRenderTime()F", "getRenderTime(Lnet/minecraft/world/level/LevelAccessor;)F",
            "getPartialTicks()F", "getPartialTicks(Lnet/minecraft/world/level/LevelAccessor;)F"},
            at = @At("HEAD"), cancellable = true)
    private static void craftbound$still(CallbackInfoReturnable<Float> time)
    {
        time.setReturnValue(0F);
    }

    @Inject(method = {"getTicks()I", "getTicks(Z)I", "getTicks(Lnet/minecraft/world/level/LevelAccessor;)I"},
            at = @At("HEAD"), cancellable = true)
    private static void craftbound$stopped(CallbackInfoReturnable<Integer> ticks)
    {
        ticks.setReturnValue(0);
    }
}
