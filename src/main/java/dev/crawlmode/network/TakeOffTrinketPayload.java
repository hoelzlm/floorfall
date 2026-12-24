package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TakeOffTrinketPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TakeOffTrinketPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "take_off_trinket"));
    public static final StreamCodec<FriendlyByteBuf, TakeOffTrinketPayload> CODEC = StreamCodec.unit(new TakeOffTrinketPayload());

    @Override
    public CustomPacketPayload.Type<TakeOffTrinketPayload> type() {
        return TYPE;
    }
}
