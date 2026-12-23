package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record HostLinePayload(String text, boolean aside) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HostLinePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "host_line"));
    public static final StreamCodec<FriendlyByteBuf, HostLinePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, HostLinePayload::text,
                    ByteBufCodecs.BOOL, HostLinePayload::aside, HostLinePayload::new);

    @Override
    public CustomPacketPayload.Type<HostLinePayload> type() {
        return TYPE;
    }
}
