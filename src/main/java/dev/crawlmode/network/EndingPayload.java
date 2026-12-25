package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.ending.RuinPlan;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.Show;
import dev.crawlmode.engine.floorgen.CellPos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record EndingPayload(Show show, List<RuinPlan.Room> rooms) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EndingPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "ending"));
    public static final StreamCodec<FriendlyByteBuf, EndingPayload> CODEC = StreamCodec.ofMember(EndingPayload::write, EndingPayload::read);
    private static final int STAIRWELL = 1 << 4;

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(show.scene());
        buf.writeVarInt(show.floor());
        buf.writeVarLong(show.ticksLeft());
        buf.writeVarLong(show.lasts());
        buf.writeVarInt(rooms.size());
        for (RuinPlan.Room room : rooms) {
            buf.writeByte(room.cell().x());
            buf.writeByte(room.cell().z());
            buf.writeByte(room.openSides() | (room.stairwell() ? STAIRWELL : 0));
        }
    }

    private static EndingPayload read(FriendlyByteBuf buf) {
        Scene scene = buf.readEnum(Scene.class);
        int floor = buf.readVarInt();
        long ticksLeft = buf.readVarLong();
        Show show = new Show(scene, floor, ticksLeft, buf.readVarLong());
        int count = buf.readVarInt();
        List<RuinPlan.Room> rooms = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            CellPos cell = new CellPos(buf.readByte(), buf.readByte());
            int kind = buf.readByte();
            rooms.add(new RuinPlan.Room(cell, kind & ~STAIRWELL, (kind & STAIRWELL) != 0));
        }
        return new EndingPayload(show, rooms);
    }

    @Override
    public CustomPacketPayload.Type<EndingPayload> type() {
        return TYPE;
    }
}
