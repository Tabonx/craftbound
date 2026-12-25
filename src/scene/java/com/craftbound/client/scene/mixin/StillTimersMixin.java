package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mezz.jei.api.gui.ITickTimer;

// JEI's arrows, flames and bubbles stand where they would be at the end of their way.
@Pseudo
@Mixin(targets = {"mezz.jei.common.util.TickTimer",
        "mezz.jei.library.plugins.vanilla.brewing.BrewingRecipeCategory$BrewingBubblesTickTimer"}, remap = false)
public abstract class StillTimersMixin
{
    @Inject(method = "getValue", at = @At("HEAD"), cancellable = true)
    private void craftbound$finished(CallbackInfoReturnable<Integer> value)
    {
        value.setReturnValue(((ITickTimer) this).getMaxValue());
    }
}
