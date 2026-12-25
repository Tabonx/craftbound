package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.Util;
import net.minecraft.client.gui.components.EditBox;

// A caret blinks by the time since its field was focused, so it is always focused just now.
@Mixin(EditBox.class)
public abstract class StillCaretMixin
{
    @Shadow
    private long focusedTime;

    @Inject(method = {"renderWidget", "extractWidgetRenderState"}, at = @At("HEAD"))
    private void craftbound$focusedNow(CallbackInfo render)
    {
        focusedTime = Util.getMillis();
    }
}
