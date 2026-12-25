package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PartyHealthPayload(List<PartyHealthPayload.Health> mates) implements CustomPacketPayload {
    public record Health(UUID crawler, int health, int most) {}

    public static final CustomPacketPayload.Type<PartyHealthPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "party_health"));
    public static final StreamCodec<FriendlyByteBuf, PartyHealthPayload> CODEC =
            StreamCodec.ofMember(PartyHealthPayload::write, PartyHealthPayload::read);

    private void write(FriendlyByteBuf buf) {
        PartyWire.writeList(buf, mates, (out, mate) -> {
            out.writeUUID(mate.crawler());
            out.writeVarInt(mate.health());
            out.writeVarInt(mate.most());
        });
    }

    private static PartyHealthPayload read(FriendlyByteBuf buf) {
        return new PartyHealthPayload(PartyWire.readList(buf, in -> new Health(in.readUUID(), in.readVarInt(), in.readVarInt())));
    }

    @Override
    public CustomPacketPayload.Type<PartyHealthPayload> type() {
        return TYPE;
    }
}
