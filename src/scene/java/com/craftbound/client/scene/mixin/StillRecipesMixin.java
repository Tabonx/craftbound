package com.craftbound.client.scene.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// JEI starts a slot's turns at a random ingredient. Here each slot keeps to its first.
@Pseudo
@Mixin(targets = {"mezz.jei.library.gui.ingredients.CycleTicker", "mezz.jei.library.gui.ingredients.CycleTimer"},
        remap = false)
public abstract class StillRecipesMixin
{
    @ModifyVariable(method = "getCycled", at = @At("HEAD"), argsOnly = true)
    private List<?> craftbound$first(List<?> ingredients)
    {
        return ingredients.isEmpty() ? ingredients : ingredients.subList(0, 1);
    }
}
