package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.texture.TextureAtlas;

// Water, lava and fire hold still, so two pictures of the same thing are the same.
@Mixin(TextureAtlas.class)
public abstract class StillTexturesMixin
{
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void craftbound$still(CallbackInfo tick)
    {
        tick.cancel();
    }
}
