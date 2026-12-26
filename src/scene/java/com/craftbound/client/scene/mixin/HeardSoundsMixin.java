package com.craftbound.client.scene.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.craftbound.client.scene.SoundProbe;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;

// The game tells its own listeners only what it could play, which on a machine without a sound device,
// such as the one of the CI, is nothing.
@Mixin(SoundManager.class)
public abstract class HeardSoundsMixin
{
    @ModifyVariable(method = "play", at = @At("HEAD"), argsOnly = true)
    private SoundInstance craftbound$hear(SoundInstance sound)
    {
        SoundProbe.hear(sound);
        return sound;
    }
}
