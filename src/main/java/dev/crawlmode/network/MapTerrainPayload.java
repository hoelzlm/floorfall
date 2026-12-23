package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.map.MapTile;
import dev.crawlmode.engine.map.Terrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record MapTerrainPayload(int floor, List<MapTile> tiles) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MapTerrainPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "map_terrain"));
    public static final StreamCodec<FriendlyByteBuf, MapTerrainPayload> CODEC =
            StreamCodec.ofMember(MapTerrainPayload::write, MapTerrainPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(floor);
        buf.writeVarInt(tiles.size());
        for (MapTile tile : tiles) {
            buf.writeVarInt(tile.pos().x());
            buf.writeVarInt(tile.pos().z());
            tile.terrain().forEach(buf::writeEnum);
        }
    }

    private static MapTerrainPayload read(FriendlyByteBuf buf) {
        int floor = buf.readVarInt();
        int count = buf.readVarInt();
        List<MapTile> tiles = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            CellPos pos = new CellPos(buf.readVarInt(), buf.readVarInt());
            List<Terrain> terrain = new ArrayList<>(MapTile.COLUMNS);
            for (int column = 0; column < MapTile.COLUMNS; column++) {
                terrain.add(buf.readEnum(Terrain.class));
            }
            tiles.add(new MapTile(pos, terrain));
        }
        return new MapTerrainPayload(floor, tiles);
    }

    @Override
    public CustomPacketPayload.Type<MapTerrainPayload> type() {
        return TYPE;
    }
}
