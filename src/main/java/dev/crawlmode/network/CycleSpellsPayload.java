package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CycleSpellsPayload(boolean forwards) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CycleSpellsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "cycle_spells"));
    public static final StreamCodec<FriendlyByteBuf, CycleSpellsPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeBoolean(payload.forwards), buf -> new CycleSpellsPayload(buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<CycleSpellsPayload> type() {
        return TYPE;
    }
}
