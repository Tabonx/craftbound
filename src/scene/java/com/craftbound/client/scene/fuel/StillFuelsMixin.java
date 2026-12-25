package com.craftbound.client.scene.fuel;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.stream.Collectors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.FuelValues;

// The order of fuels is another in every game, and JEI shows only the first hundred.
@Mixin(FuelValues.class)
public abstract class StillFuelsMixin
{
    @Inject(method = "fuelItems", at = @At("RETURN"), cancellable = true)
    private void craftbound$inOrder(CallbackInfoReturnable<SequencedSet<Item>> fuels)
    {
        fuels.setReturnValue(fuels.getReturnValue().stream()
                .sorted(Comparator.comparingInt(BuiltInRegistries.ITEM::getId))
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }
}
