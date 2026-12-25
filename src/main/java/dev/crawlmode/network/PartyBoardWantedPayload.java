package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PartyBoardWantedPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PartyBoardWantedPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "party_board_wanted"));
    public static final StreamCodec<FriendlyByteBuf, PartyBoardWantedPayload> CODEC =
            StreamCodec.unit(new PartyBoardWantedPayload());

    @Override
    public CustomPacketPayload.Type<PartyBoardWantedPayload> type() {
        return TYPE;
    }
}
