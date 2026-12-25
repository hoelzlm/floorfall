package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.party.PartyView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PartyViewPayload(PartyView view) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PartyViewPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "party_view"));
    public static final StreamCodec<FriendlyByteBuf, PartyViewPayload> CODEC =
            StreamCodec.ofMember(PartyViewPayload::write, PartyViewPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(view.name());
        PartyWire.writeList(buf, view.members(), (out, member) -> {
            out.writeUUID(member.crawler());
            out.writeUtf(member.name());
            out.writeBoolean(member.leader());
            out.writeBoolean(member.online());
            out.writeBoolean(member.fallen());
            out.writeBoolean(member.ready());
            out.writeVarInt(member.floor());
        });
        PartyWire.writeList(buf, view.invitations(), PartyWire::write);
    }

    private static PartyViewPayload read(FriendlyByteBuf buf) {
        return new PartyViewPayload(new PartyView(buf.readUtf(),
                PartyWire.readList(buf, in -> new PartyView.Member(in.readUUID(), in.readUtf(), in.readBoolean(), in.readBoolean(),
                        in.readBoolean(), in.readBoolean(), in.readVarInt())),
                PartyWire.readList(buf, PartyWire::read)));
    }

    @Override
    public CustomPacketPayload.Type<PartyViewPayload> type() {
        return TYPE;
    }
}
