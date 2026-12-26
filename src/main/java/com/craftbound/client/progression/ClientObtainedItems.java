package com.craftbound.client.progression;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.craftbound.client.ServerSupport;
import com.craftbound.client.compat.Net;
import com.craftbound.client.storage.ClientStores;
import com.craftbound.client.storage.WorldKey;
import com.craftbound.client.storage.WorldScopedStore;
import com.craftbound.obtained.ObtainedItems;
import com.craftbound.obtained.PlayerItems;
import com.craftbound.obtained.StationOpenedPayload;
import com.mojang.serialization.JsonOps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;

// What the server has recorded, joined with what the client stored per world itself while the server
// could not: everything on one without Craftbound, the opened stations on one with an older Craftbound.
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

    public void tick(LocalPlayer player, Predicate<Item> isStation)
    {
        openedBlock(player).filter(isStation).filter(station -> !knows(station)).ifPresent(this::recordStation);
        if (player.tickCount % PlayerItems.SCAN_INTERVAL_TICKS == 0 && !ServerSupport.installed())
            record(PlayerItems.ids(PlayerItems.carried(player)));
    }

    // The client is not told which block a menu belongs to. The view stands still while one is open, so
    // it is the block still looked at.
    private static Optional<Item> openedBlock(LocalPlayer player)
    {
        if (player.containerMenu.containerId == InventoryMenu.CONTAINER_ID
                || !(Minecraft.getInstance().hitResult instanceof BlockHitResult hit))
            return Optional.empty();
        return Optional.of(player.level().getBlockState(hit.getBlockPos()).getBlock().asItem());
    }

    private boolean knows(Item station)
    {
        return current().filter(known -> known.contains(BuiltInRegistries.ITEM.getKey(station))).isPresent();
    }

    private void recordStation(Item station)
    {
        if (ServerSupport.accepts(StationOpenedPayload.TYPE))
            Net.toServer(new StationOpenedPayload(station));
        else
            record(Set.of(BuiltInRegistries.ITEM.getKey(station)));
    }

    private void record(Collection<ResourceLocation> ids)
    {
        if (ObtainedItems.recordAll(tracked(), ids))
            store.get().markDirty();
        if (joined != null)
            joined.addAll(ids);
    }

    private Set<ResourceLocation> tracked()
    {
        return store.get().open(WorldKey.current(), JsonOps.INSTANCE);
    }
}
