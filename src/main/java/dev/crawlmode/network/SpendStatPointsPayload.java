package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SpendStatPointsPayload(String stat, int points) implements CustomPacketPayload {
    private static final int MAX_STAT_LENGTH = 32;
    public static final CustomPacketPayload.Type<SpendStatPointsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spend_stat_points"));
    public static final StreamCodec<FriendlyByteBuf, SpendStatPointsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX_STAT_LENGTH), SpendStatPointsPayload::stat,
            ByteBufCodecs.VAR_INT, SpendStatPointsPayload::points,
            SpendStatPointsPayload::new);

    @Override
    public CustomPacketPayload.Type<SpendStatPointsPayload> type() {
        return TYPE;
    }
}
