package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChooseOfferPayload(int offer) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChooseOfferPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "choose_offer"));
    public static final StreamCodec<FriendlyByteBuf, ChooseOfferPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChooseOfferPayload::offer, ChooseOfferPayload::new);

    @Override
    public CustomPacketPayload.Type<ChooseOfferPayload> type() {
        return TYPE;
    }
}
