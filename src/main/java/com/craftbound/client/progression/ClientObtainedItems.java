package com.craftbound.client.progression;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.craftbound.client.ServerSupport;
import com.craftbound.client.storage.ClientStores;
import com.craftbound.client.storage.WorldKey;
import com.craftbound.client.storage.WorldScopedStore;
import com.craftbound.obtained.ObtainedItems;
import com.craftbound.obtained.PlayerItems;
import com.mojang.serialization.JsonOps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;

// What the server has recorded, joined with what the client stores per world itself: the stations the
// player has opened, and on a server without Craftbound everything they have held.
public final class ClientObtainedItems
{
    private final Supplier<WorldScopedStore<Set<ResourceLocation>>> store;
    // Null until the server has sent its set.
    private Set<ResourceLocation> joined = null;

    public ClientObtainedItems(ClientStores stores)
    {
        this.store = stores.lazy("craftbound-obtained.json", ObtainedItems.CODEC, HashSet::new);
    }

    public void accept(Set<ResourceLocation> items)
    {
        joined = new HashSet<>(tracked());
        joined.addAll(items);
    }

    // Empty until the server has sent its set, or while there is no world.
    public Optional<Set<ResourceLocation>> current()
    {
        if (Minecraft.getInstance().player == null)
            return Optional.empty();
        return ServerSupport.installed() ? Optional.ofNullable(joined) : Optional.of(tracked());
    }

    public void tick(LocalPlayer player, Predicate<ResourceLocation> isStation)
    {
        openedBlock(player).filter(isStation).ifPresent(station -> record(Set.of(station)));
        if (player.tickCount % PlayerItems.SCAN_INTERVAL_TICKS == 0 && !ServerSupport.installed())
            record(PlayerItems.ids(PlayerItems.carried(player)));
    }

    // The client is not told which block a menu belongs to. The view stands still while one is open, so
    // it is the block still looked at.
    private static Optional<ResourceLocation> openedBlock(LocalPlayer player)
    {
        if (player.containerMenu == player.inventoryMenu
                || !(Minecraft.getInstance().hitResult instanceof BlockHitResult hit))
            return Optional.empty();
        return Optional.of(BuiltInRegistries.ITEM.getKey(
                player.level().getBlockState(hit.getBlockPos()).getBlock().asItem()));
    }

    private void record(Collection<ResourceLocation> ids)
    {
        if (current().filter(known -> known.containsAll(ids)).isPresent())
            return;
        ObtainedItems.recordAll(tracked(), ids);
        store.get().markDirty();
        if (joined != null)
            joined.addAll(ids);
    }

    private Set<ResourceLocation> tracked()
    {
        return store.get().open(WorldKey.current(), JsonOps.INSTANCE);
    }
}
