package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChooseSpellPayload(String spell) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChooseSpellPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "choose_spell"));
    public static final StreamCodec<FriendlyByteBuf, ChooseSpellPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeUtf(payload.spell), buf -> new ChooseSpellPayload(buf.readUtf()));

    @Override
    public CustomPacketPayload.Type<ChooseSpellPayload> type() {
        return TYPE;
    }
}
