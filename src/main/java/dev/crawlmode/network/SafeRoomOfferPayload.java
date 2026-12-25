package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SafeRoomOfferPayload(BlockPos door, List<Host> hosts) implements CustomPacketPayload {
    private static final int LONGEST_NAME = 64;

    public record Host(UUID crawler, String name) {
        private static final StreamCodec<FriendlyByteBuf, Host> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Host::crawler, ByteBufCodecs.stringUtf8(LONGEST_NAME), Host::name, Host::new);
    }

    public static final CustomPacketPayload.Type<SafeRoomOfferPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "safe_room_offer"));
    public static final StreamCodec<FriendlyByteBuf, SafeRoomOfferPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SafeRoomOfferPayload::door,
            Host.CODEC.apply(ByteBufCodecs.list()), SafeRoomOfferPayload::hosts, SafeRoomOfferPayload::new);

    public SafeRoomOfferPayload {
        hosts = List.copyOf(hosts);
    }

    @Override
    public CustomPacketPayload.Type<SafeRoomOfferPayload> type() {
        return TYPE;
    }
}
