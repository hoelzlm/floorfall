package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.audience.Trend;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AudiencePayload(Optional<AudienceView> view) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AudiencePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "audience"));
    public static final StreamCodec<FriendlyByteBuf, AudiencePayload> CODEC =
            StreamCodec.ofMember(AudiencePayload::write, AudiencePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(view.isPresent());
        view.ifPresent(shown -> {
            buf.writeVarLong(shown.viewers());
            buf.writeEnum(shown.trend());
            buf.writeVarLong(shown.nextMilestone());
            buf.writeVarInt(shown.backers().size());
            shown.backers().forEach(backer -> {
                buf.writeUtf(backer.brand());
                buf.writeInt(backer.colour());
                buf.writeVarInt(backer.gifts());
            });
        });
    }

    private static AudiencePayload read(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return new AudiencePayload(Optional.empty());
        }
        long viewers = buf.readVarLong();
        Trend trend = buf.readEnum(Trend.class);
        long nextMilestone = buf.readVarLong();
        int count = buf.readVarInt();
        List<AudienceView.Backer> backers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            backers.add(new AudienceView.Backer(buf.readUtf(), buf.readInt(), buf.readVarInt()));
        }
        return new AudiencePayload(Optional.of(new AudienceView(viewers, trend, nextMilestone, backers)));
    }

    @Override
    public CustomPacketPayload.Type<AudiencePayload> type() {
        return TYPE;
    }
}
