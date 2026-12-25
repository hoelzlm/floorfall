package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SafeRoomChoicePayload(BlockPos door, UUID owner) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SafeRoomChoicePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "safe_room_choice"));
    public static final StreamCodec<FriendlyByteBuf, SafeRoomChoicePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SafeRoomChoicePayload::door,
            UUIDUtil.STREAM_CODEC, SafeRoomChoicePayload::owner, SafeRoomChoicePayload::new);

    @Override
    public CustomPacketPayload.Type<SafeRoomChoicePayload> type() {
        return TYPE;
    }
}
