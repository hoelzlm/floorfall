package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.calling.CallingOffer;
import dev.crawlmode.engine.calling.CallingView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CallingPayload(CallingView view) implements CustomPacketPayload {
    private static final byte NONE = 0;
    private static final byte CHOOSING = 1;
    private static final byte CALLED = 2;
    private static final byte GROWING = 3;
    private static final byte GROWN = 4;
    public static final CustomPacketPayload.Type<CallingPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "calling"));
    public static final StreamCodec<FriendlyByteBuf, CallingPayload> CODEC =
            StreamCodec.ofMember(CallingPayload::write, CallingPayload::read);

    private void write(FriendlyByteBuf buf) {
        switch (view) {
            case CallingView.None ignored -> buf.writeByte(NONE);
            case CallingView.Choosing choosing -> {
                buf.writeByte(CHOOSING);
                buf.writeVarInt(choosing.ticksLeft());
                buf.writeVarInt(choosing.offers().size());
                choosing.offers().forEach(offer -> {
                    buf.writeUtf(offer.calling());
                    buf.writeUtf(offer.reason());
                });
            }
            case CallingView.Called called -> {
                buf.writeByte(CALLED);
                buf.writeUtf(called.calling());
            }
            case CallingView.Growing growing -> {
                buf.writeByte(GROWING);
                buf.writeUtf(growing.calling());
                buf.writeVarInt(growing.ticksLeft());
            }
            case CallingView.Grown grown -> {
                buf.writeByte(GROWN);
                buf.writeUtf(grown.calling());
                buf.writeUtf(grown.improvement());
            }
        }
    }

    private static CallingPayload read(FriendlyByteBuf buf) {
        return new CallingPayload(switch (buf.readByte()) {
            case CHOOSING -> {
                int ticksLeft = buf.readVarInt();
                int count = buf.readVarInt();
                List<CallingOffer> offers = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    offers.add(new CallingOffer(buf.readUtf(), buf.readUtf()));
                }
                yield new CallingView.Choosing(offers, ticksLeft);
            }
            case CALLED -> new CallingView.Called(buf.readUtf());
            case GROWING -> new CallingView.Growing(buf.readUtf(), buf.readVarInt());
            case GROWN -> new CallingView.Grown(buf.readUtf(), buf.readUtf());
            default -> new CallingView.None();
        });
    }

    @Override
    public CustomPacketPayload.Type<CallingPayload> type() {
        return TYPE;
    }
}
