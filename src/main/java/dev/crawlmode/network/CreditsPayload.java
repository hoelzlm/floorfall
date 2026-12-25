package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.feat.Credits;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CreditsPayload(Credits credits) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CreditsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "credits"));
    public static final StreamCodec<FriendlyByteBuf, CreditsPayload> CODEC =
            StreamCodec.ofMember(CreditsPayload::write, CreditsPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(credits.place());
        buf.writeVarInt(credits.stillInside());
        buf.writeVarInt(credits.level());
        buf.writeOptional(credits.calling(), FriendlyByteBuf::writeUtf);
        buf.writeVarLong(credits.kills());
        buf.writeVarLong(credits.bosses());
        buf.writeVarLong(credits.weapons());
        buf.writeVarLong(credits.mostViewers());
        buf.writeVarLong(credits.crates());
        buf.writeVarLong(credits.coinsSpent());
    }

    private static CreditsPayload read(FriendlyByteBuf buf) {
        return new CreditsPayload(new Credits(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readOptional(FriendlyByteBuf::readUtf),
                buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));
    }

    @Override
    public CustomPacketPayload.Type<CreditsPayload> type() {
        return TYPE;
    }
}
