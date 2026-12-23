package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CloseShopPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CloseShopPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "close_shop"));
    public static final StreamCodec<FriendlyByteBuf, CloseShopPayload> CODEC = StreamCodec.unit(new CloseShopPayload());

    @Override
    public CustomPacketPayload.Type<CloseShopPayload> type() {
        return TYPE;
    }
}
