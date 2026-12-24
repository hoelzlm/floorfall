package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PassagePayload(int colour, int ticksUntilThere) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PassagePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "passage"));
    public static final StreamCodec<FriendlyByteBuf, PassagePayload> CODEC = StreamCodec.ofMember(PassagePayload::write, PassagePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeInt(colour);
        buf.writeVarInt(ticksUntilThere);
    }

    private static PassagePayload read(FriendlyByteBuf buf) {
        return new PassagePayload(buf.readInt(), buf.readVarInt());
    }

    @Override
    public CustomPacketPayload.Type<PassagePayload> type() {
        return TYPE;
    }
}
