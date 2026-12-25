package com.craftbound.client.scene.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;

// The hints in a smithing table's empty slots take turns. Only the first shows.
@Mixin(CyclingSlotBackground.class)
public abstract class StillSlotIconsMixin
{
    @ModifyVariable(method = "tick", at = @At("HEAD"), argsOnly = true)
    private List<?> craftbound$first(List<?> icons)
    {
        return icons.isEmpty() ? icons : icons.subList(0, 1);
    }
}
