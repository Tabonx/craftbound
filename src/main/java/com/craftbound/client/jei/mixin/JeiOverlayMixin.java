package com.craftbound.client.jei.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// JeiOverlayHider hides JEI's lists, but JEI draws its corner buttons whenever the screen is valid,
// so drawing is stopped here. JEI renames these entry points within a single Minecraft version, so
// every known name is listed rather than picked per version. Every release has one of each handler's
// names, and the handlers take no arguments because those differ too.
@Mixin(targets = "mezz.jei.gui.events.GuiEventHandler", remap = false)
public class JeiOverlayMixin
{
    @Inject(method = {"onDrawScreenPost", "drawForScreen", "drawForScreenForeground"},
            at = @At("HEAD"), cancellable = true)
    private void craftbound$hideOverlays(CallbackInfo ci)
    {
        ci.cancel();
    }

    @Inject(method = {"onDrawForeground", "drawForContainerScreen", "drawForScreenBackground"},
            at = @At("HEAD"), cancellable = true)
    private void craftbound$hideOtherHalf(CallbackInfo ci)
    {
        ci.cancel();
    }
}
