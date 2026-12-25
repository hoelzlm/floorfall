package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.party.PartyBoard;
import dev.crawlmode.engine.ranking.Rank;
import dev.crawlmode.engine.ranking.Ranks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PartyBoardPayload(PartyBoard board, Ranks ranks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PartyBoardPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "party_board"));
    public static final StreamCodec<FriendlyByteBuf, PartyBoardPayload> CODEC =
            StreamCodec.ofMember(PartyBoardPayload::write, PartyBoardPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(board.self());
        PartyWire.writeList(buf, board.parties(), (out, party) -> {
            out.writeUtf(party.name());
            out.writeBoolean(party.mine());
            PartyWire.writeList(out, party.members(), (inner, member) -> {
                inner.writeUtf(member.name());
                inner.writeBoolean(member.leader());
                inner.writeBoolean(member.online());
                inner.writeBoolean(member.fallen());
                inner.writeBoolean(member.ready());
            });
        });
        PartyWire.writeList(buf, board.alone(), (out, crawler) -> {
            out.writeUtf(crawler.name());
            out.writeBoolean(crawler.ready());
        });
        PartyWire.writeList(buf, board.invitations(), PartyWire::write);
        buf.writeBoolean(board.leads());
        buf.writeBoolean(board.ready());
        buf.writeVarInt(board.readyCount());
        buf.writeVarInt(board.present());
        buf.writeBoolean(board.begun());
        PartyWire.writeList(buf, ranks.parties(), PartyBoardPayload::writeRank);
        PartyWire.writeList(buf, ranks.crawlers(), PartyBoardPayload::writeRank);
    }

    private static void writeRank(FriendlyByteBuf buf, Rank rank) {
        buf.writeVarInt(rank.place());
        buf.writeUtf(rank.name());
        buf.writeBoolean(rank.own());
        buf.writeBoolean(rank.out());
        buf.writeVarInt(rank.floor());
        buf.writeVarInt(rank.level());
        buf.writeVarInt(rank.bosses());
        buf.writeVarLong(rank.viewers());
        buf.writeVarLong(rank.points());
    }

    private static Rank readRank(FriendlyByteBuf buf) {
        return new Rank(buf.readVarInt(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarLong(), buf.readVarLong());
    }

    private static PartyBoardPayload read(FriendlyByteBuf buf) {
        return new PartyBoardPayload(new PartyBoard(buf.readUtf(),
                PartyWire.readList(buf, in -> new PartyBoard.Listing(in.readUtf(), in.readBoolean(),
                        PartyWire.readList(in, inner -> new PartyBoard.Entry(inner.readUtf(), inner.readBoolean(), inner.readBoolean(),
                                inner.readBoolean(), inner.readBoolean())))),
                PartyWire.readList(buf, in -> new PartyBoard.Unattached(in.readUtf(), in.readBoolean())),
                PartyWire.readList(buf, PartyWire::read), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean()),
                new Ranks(PartyWire.readList(buf, PartyBoardPayload::readRank), PartyWire.readList(buf, PartyBoardPayload::readRank)));
    }

    @Override
    public CustomPacketPayload.Type<PartyBoardPayload> type() {
        return TYPE;
    }
}
