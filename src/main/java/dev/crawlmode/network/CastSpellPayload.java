package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CastSpellPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CastSpellPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "cast_spell"));
    public static final StreamCodec<FriendlyByteBuf, CastSpellPayload> CODEC = StreamCodec.unit(new CastSpellPayload());

    @Override
    public CustomPacketPayload.Type<CastSpellPayload> type() {
        return TYPE;
    }
}
