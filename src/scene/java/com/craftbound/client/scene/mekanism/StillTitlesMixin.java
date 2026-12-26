package com.craftbound.client.scene.mekanism;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// A title too long for its place slides back and forth by the clock. It stays at its start.
@Pseudo
@Mixin(targets = "mekanism.client.render.IFancyFontRenderer", remap = false)
public interface StillTitlesMixin
{
    @Inject(method = "getOverflowedBy", at = @At("HEAD"), cancellable = true)
    private static void craftbound$start(CallbackInfoReturnable<Double> overflow)
    {
        overflow.setReturnValue(0.0);
    }
}
