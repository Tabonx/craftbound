package com.craftbound.client.scene.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.craftbound.client.jei.BookIngredient;

// The variants behind one entry of the book take turns. Only the first shows.
@Mixin(targets = "com.craftbound.client.book.BrowsePanel")
public abstract class StillVariantsMixin
{
    @Inject(method = "shown", at = @At("HEAD"), cancellable = true)
    private void craftbound$first(List<BookIngredient> entry, CallbackInfoReturnable<BookIngredient> shown)
    {
        shown.setReturnValue(entry.get(0));
    }
}
