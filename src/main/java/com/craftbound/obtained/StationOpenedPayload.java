package com.craftbound.obtained;

import com.craftbound.Craftbound;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

// Client -> server: the player opened this station. Only the client has JEI, which knows the stations.
public record StationOpenedPayload(Item station) implements CustomPacketPayload
{
    public static final Type<StationOpenedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "station_opened"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StationOpenedPayload> STREAM_CODEC =
            ByteBufCodecs.registry(Registries.ITEM).map(StationOpenedPayload::new, StationOpenedPayload::station);

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
