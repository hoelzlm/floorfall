package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PartyOrderPayload(PartyOrderPayload.Action action, String text) implements CustomPacketPayload {
    public static final int MAX_TEXT = 256;

    public enum Action {
        FOUND, RENAME, INVITE, ACCEPT, DECLINE, LEAVE, KICK, LEAD, READY, UNREADY, SAY
    }

    public static final CustomPacketPayload.Type<PartyOrderPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "party_order"));
    public static final StreamCodec<FriendlyByteBuf, PartyOrderPayload> CODEC =
            StreamCodec.ofMember(PartyOrderPayload::write, PartyOrderPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(text, MAX_TEXT);
    }

    private static PartyOrderPayload read(FriendlyByteBuf buf) {
        return new PartyOrderPayload(buf.readEnum(Action.class), buf.readUtf(MAX_TEXT));
    }

    @Override
    public CustomPacketPayload.Type<PartyOrderPayload> type() {
        return TYPE;
    }
}
