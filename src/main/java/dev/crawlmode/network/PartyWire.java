package dev.crawlmode.network;

import dev.crawlmode.engine.party.PartyView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

final class PartyWire {
    private PartyWire() {}

    static <T> void writeList(FriendlyByteBuf buf, List<T> list, BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        list.forEach(element -> writer.accept(buf, element));
    }

    static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        int size = buf.readVarInt();
        List<T> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            list.add(reader.apply(buf));
        }
        return list;
    }

    static void write(FriendlyByteBuf buf, PartyView.Offer offer) {
        buf.writeUtf(offer.party());
        buf.writeUtf(offer.from());
    }

    static PartyView.Offer read(FriendlyByteBuf buf) {
        return new PartyView.Offer(buf.readUtf(), buf.readUtf());
    }
}
