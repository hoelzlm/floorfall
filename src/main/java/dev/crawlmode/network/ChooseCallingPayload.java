package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChooseCallingPayload(String calling) implements CustomPacketPayload {
    private static final int LONGEST_ID = 64;
    public static final CustomPacketPayload.Type<ChooseCallingPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "choose_calling"));
    public static final StreamCodec<FriendlyByteBuf, ChooseCallingPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(LONGEST_ID), ChooseCallingPayload::calling, ChooseCallingPayload::new);

    @Override
    public CustomPacketPayload.Type<ChooseCallingPayload> type() {
        return TYPE;
    }
}
