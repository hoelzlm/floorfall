package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record ShopPayload(String trader, List<Line> lines) implements CustomPacketPayload {
    private static final int LONGEST_ID = 64;

    public record Line(ItemStack goods, int price, int left) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, Line::goods, ByteBufCodecs.VAR_INT, Line::price, ByteBufCodecs.VAR_INT, Line::left,
                Line::new);
    }

    public static final CustomPacketPayload.Type<ShopPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "shop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(LONGEST_ID), ShopPayload::trader,
            Line.CODEC.apply(ByteBufCodecs.list()), ShopPayload::lines,
            ShopPayload::new);

    @Override
    public CustomPacketPayload.Type<ShopPayload> type() {
        return TYPE;
    }
}
