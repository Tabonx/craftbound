package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.21.4 {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
*///?} else {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//?}

// Arms sway and heads nod by age, so everyone is drawn newborn. The age itself stays, the book scans by it.
//? if >=1.21.4 {
/*@Mixin(EntityRenderer.class)
public abstract class StillPosesMixin
{
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void craftbound$newborn(Entity entity, EntityRenderState state, float partialTick, CallbackInfo extract)
    {
        state.ageInTicks = 0;
    }
}
*///?} else {
@Mixin(LivingEntityRenderer.class)
public abstract class StillPosesMixin
{
    @Inject(method = "getBob", at = @At("HEAD"), cancellable = true)
    private void craftbound$newborn(CallbackInfoReturnable<Float> age)
    {
        age.setReturnValue(0F);
    }
}
//?}
