package com.craftbound.progression;

import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.resources.ResourceLocation;

// What one recipe slot demands, as alternatives: any one of them satisfies it.
//
// Items are satisfied by having obtained them. Fluids cannot be obtained, since they never enter an
// inventory, so they are satisfied by being unlockable: some unlocked recipe produces them. That
// is what stops a Bar of Chocolate appearing before the chocolate itself is reachable.
//
// `items` also carries a fluid's bucket, which only ever helps satisfy the slot; whether the slot
// can be judged at all is decided by the fluids (see Unlocks#judgeable), so a bucket never turns an
// unjudgeable water slot into a gate.
//
// `variants` are items asked for down to their JEI subtype, such as one potion: a slot wanting a
// Potion of Strength is not satisfied by a water bottle, though both are `minecraft:potion`. They
// are keys like the outputs', satisfied by holding that variant or by a recipe making it.
//
// `catalyst` marks what a recipe needs beside it without using it up.
public record InputSlot(Set<ResourceLocation> items, Set<UnlockKey> fluids, Set<UnlockKey> variants, boolean catalyst)
{
    public InputSlot(Set<ResourceLocation> items, Set<UnlockKey> fluids, Set<UnlockKey> variants)
    {
        this(items, fluids, variants, false);
    }

    public InputSlot(Set<ResourceLocation> items, Set<UnlockKey> fluids)
    {
        this(items, fluids, Set.of());
    }

    public static InputSlot ofItems(Set<ResourceLocation> items)
    {
        return new InputSlot(items, Set.of());
    }

    public InputSlot asCatalyst()
    {
        return new InputSlot(items, fluids, variants, true);
    }

    public Stream<UnlockKey> keys()
    {
        return Stream.of(items.stream().map(UnlockKey::ofItem), fluids.stream(), variants.stream())
                .flatMap(keys -> keys);
    }
}
