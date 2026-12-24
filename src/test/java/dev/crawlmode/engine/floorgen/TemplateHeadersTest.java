package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TemplateHeadersTest {
    private static final Set<Side> WEST_EAST = EnumSet.of(Side.WEST, Side.EAST);
    private static final Set<Side> NORTH_SOUTH = EnumSet.of(Side.NORTH, Side.SOUTH);

    private static String template(String role, String headers, String upper) {
        String floor = "################\n".repeat(16);
        String middle = "w..............e\n";
        String edge = "################\n";
        return "name test\nrole " + role + "\nheight 7\npalette # minecraft:stone\n" + headers
                + "layer 0\n" + floor + "layer 1-3\n" + edge + upper + "\n" + middle.repeat(13) + edge;
    }

    private static final String PLAIN = "w..............e";
    private static final String BENCH = "w..B...........e";
    private static final String BENCH_BLOCK = "palette B minecraft:oak_stairs[facing=east,half=bottom]\n";

    private static Optional<String> block(FloorTemplate template, int x, int z, Set<Side> open) {
        return template.blockAt(x, 1, z, open).map(TemplateBlock::blockId);
    }

    @Test
    void aTemplateThatTurnsLiesAlongTheOpenSidesOfItsCell() {
        FloorTemplate template = FloorTemplate.parse(template("corridor", "turns\n" + BENCH_BLOCK, BENCH));

        FloorTemplate along = template.lyingAlong(WEST_EAST);
        FloorTemplate across = template.lyingAlong(NORTH_SOUTH);

        assertEquals(Optional.of("minecraft:oak_stairs[facing=east,half=bottom]"), block(along, 3, 1, WEST_EAST));
        assertEquals(Optional.of("minecraft:oak_stairs[facing=south,half=bottom]"), block(across, 14, 3, NORTH_SOUTH));
        assertTrue(block(across, 7, 0, NORTH_SOUTH).isEmpty() && block(across, 7, 15, NORTH_SOUTH).isEmpty(), "open at both ends");
        assertEquals(Optional.of("minecraft:stone"), block(across, 0, 7, NORTH_SOUTH));
    }

    @Test
    void aTemplateStaysAsItIsWithoutTheWordOrWhenItsOwnSidesAreOpen() {
        FloorTemplate still = FloorTemplate.parse(template("corridor", "", PLAIN));
        FloorTemplate turning = FloorTemplate.parse(template("room", "turns\n", PLAIN));

        assertEquals(still, still.lyingAlong(NORTH_SOUTH));
        assertEquals(turning, turning.lyingAlong(EnumSet.allOf(Side.class)));
        assertEquals(turning, turning.lyingAlong(EnumSet.of(Side.NORTH, Side.WEST)));
    }

    @Test
    void blockStatesTurnWithTheirBlock() {
        for (List<String> pair : List.of(
                List.of("minecraft:chain[axis=x]", "minecraft:chain[axis=z]"),
                List.of("minecraft:rail[shape=east_west]", "minecraft:rail[shape=north_south]"),
                List.of("minecraft:iron_bars[east=true,west=true]", "minecraft:iron_bars[south=true,north=true]"),
                List.of("minecraft:lever[face=wall,facing=north]", "minecraft:lever[face=wall,facing=east]"),
                List.of("minecraft:oak_sign[rotation=14]", "minecraft:oak_sign[rotation=2]"),
                List.of("minecraft:stone", "minecraft:stone"))) {
            FloorTemplate template = FloorTemplate.parse(template("corridor", "turns\npalette B " + pair.getFirst() + "\n", BENCH));
            assertEquals(Optional.of(pair.getLast()), block(template.lyingAlong(NORTH_SOUTH), 14, 3, NORTH_SOUTH));
        }
    }

    @Test
    void aTraderKeepsAPlaceInATurnedVillage() {
        FloorTemplate village = FloorTemplate.parse(template("village", "turns\n", "w....t.........e")).lyingAlong(NORTH_SOUTH);

        assertEquals(List.of(new FloorTemplate.Marker(14, 1, 5)), village.markers(FloorTemplate.Furniture.TRADER));
    }

    @Test
    void theWallAroundAVillageIsThreeBlocksHighOrAsHighAsItSays() {
        String open = "................";
        FloorTemplate low = FloorTemplate.parse(template("village", "", ".....t..........").replace("################\nw", open + "\nw"));
        FloorTemplate high = FloorTemplate.parse(template("village", "walls 5\n", ".....t..........").replace("################\nw", open + "\nw"));

        assertTrue(low.blockAt(5, 4, 0, Set.of()).isEmpty());
        assertTrue(high.blockAt(5, 5, 0, Set.of()).isPresent());
        assertTrue(high.blockAt(5, 5, 0, Set.of(Side.NORTH)).isEmpty());
    }

    @Test
    void aTrackHasAWidthInsideTheCell() {
        assertEquals(Optional.empty(), FloorTemplate.parse(template("corridor", "", PLAIN)).track());
        FloorTemplate track = FloorTemplate.parse(template("corridor", "turns\ntrack 6 9\n", PLAIN));

        assertEquals(Optional.of(new Track(Side.EAST, 6, 9)), track.track());
        assertEquals(Optional.of(new Track(Side.SOUTH, 6, 9)), track.lyingAlong(NORTH_SOUTH).track());
        assertThrows(FloorTemplateFormatException.class, () -> FloorTemplate.parse(template("corridor", "track 9 6\n", PLAIN)));
        assertThrows(FloorTemplateFormatException.class, () -> FloorTemplate.parse(template("corridor", "track 9 16\n", PLAIN)));
    }

    @Test
    void noTrackLeadsThroughATradersPlaceOrAStairwell() {
        assertThrows(FloorTemplateFormatException.class,
                () -> FloorTemplate.parse(template("village", "track 6 9\n", "w....t.........e")));
    }

    @Test
    void heatersStandInARoomAndTurnWithIt() {
        FloorTemplate room = FloorTemplate.parse(template("corridor", "turns\nheater 2 5\nheater 13 10\n", PLAIN));

        assertEquals(List.of(new FloorTemplate.Marker(2, 1, 5), new FloorTemplate.Marker(13, 1, 10)), room.heaters());
        assertEquals(List.of(new FloorTemplate.Marker(10, 1, 2), new FloorTemplate.Marker(5, 1, 13)), room.lyingAlong(NORTH_SOUTH).heaters());
        assertThrows(FloorTemplateFormatException.class, () -> FloorTemplate.parse(template("corridor", "heater 16 5\n", PLAIN)));
        assertThrows(FloorTemplateFormatException.class,
                () -> FloorTemplate.parse(template("village", "heater 6 9\n", "w....t.........e")));
    }
}
