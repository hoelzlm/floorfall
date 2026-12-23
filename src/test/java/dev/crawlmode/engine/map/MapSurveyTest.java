package dev.crawlmode.engine.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MapSurveyTest {
    private static final Set<Side> ALL_SIDES = EnumSet.allOf(Side.class);

    private static Material material(String block) {
        if (block.contains("stairs") || block.contains("slab")) {
            return Material.STEP;
        }
        return switch (block) {
            case "minecraft:grass_block" -> Material.TURF;
            case "minecraft:water" -> Material.WATER;
            case "minecraft:cobweb", "minecraft:poppy", "minecraft:dandelion" -> Material.OPEN;
            default -> Material.SOLID;
        };
    }

    private static char symbol(Terrain terrain) {
        return switch (terrain) {
            case WALL -> '#';
            case FLOOR -> '.';
            case DOORWAY -> '+';
            case OBSTACLE -> 'o';
            case TURF -> '"';
            case WATER -> '~';
        };
    }

    private static List<String> draw(FloorTemplate template, Set<Side> open) {
        MapTile tile = MapSurvey.of(new Cell(new CellPos(0, 0), 1, open, template), MapSurveyTest::material);
        return Stream.iterate(0, z -> z < FloorTemplate.SIZE, z -> z + 1).map(z -> {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < FloorTemplate.SIZE; x++) {
                row.append(symbol(tile.at(x, z)));
            }
            return row.toString();
        }).toList();
    }

    private static Stream<FloorTemplate> templates(int floor) {
        try (InputStream in = MapSurveyTest.class.getResourceAsStream(FloorSpec.forFloor(floor).orElseThrow().templatesResource())) {
            TemplateLibrary library = TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return Stream.of(library.rooms(), library.corridors(), library.villages(), library.stairwellRooms()).flatMap(List::stream);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static FloorTemplate template(int floor, String name) {
        return templates(floor).filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void aHallShowsItsWallsPillarsAndOpenDoorways() {
        assertEquals(List.of(
                "######++++######",
                "#..............#",
                "#..............#",
                "#..............#",
                "#...#......#...#",
                "#..............#",
                "#..............+",
                "#..............+",
                "#..............+",
                "#..............+",
                "#..............#",
                "#...#......#...#",
                "#..............#",
                "#..............#",
                "#..............#",
                "################"), draw(template(1, "hall_pillars"), EnumSet.of(Side.NORTH, Side.EAST)));
    }

    @Test
    void whatIsTooHighToStepOnButOpenAboveIsAnObstacle() {
        assertEquals("#..oo......oo..#", draw(template(2, "hall_machines"), ALL_SIDES).get(4));
    }

    @Test
    void aCorridorIsFloorAllTheWayThroughWithoutDoorways() {
        List<String> map = draw(template(1, "corridor_plain"), EnumSet.of(Side.NORTH, Side.SOUTH));

        assertEquals(Set.of("######....######"), Set.copyOf(map));
    }

    @Test
    void aVillageShowsTurfPathsAndHousesWithTheirDoors() {
        List<String> map = draw(template(3, "village_farmstead"), ALL_SIDES);

        assertEquals("\"#####\"..\"\"\"\"\"\"\"", map.get(1));
        assertEquals("\"#...#\"..\"\"\"\"\"\"\"", map.get(2));
        assertEquals("\"##+##\"..\"oo#o\"\"", map.get(4));
        assertEquals("................", map.get(7));
    }

    @Test
    void waterIsShownAsWater() {
        FloorTemplate pool = FloorTemplate.parse("""
                name pool
                role room
                height 2
                palette # minecraft:stone
                palette W minecraft:water
                layer 0
                """ + "################\n".repeat(8) + "####WWWW########\n" + "################\n".repeat(7));

        assertEquals("....~~~~........", draw(pool, ALL_SIDES).get(8));
    }

    @Test
    void aStairwellLooksLikePlainFloor() {
        for (FloorSpec spec : FloorSpec.ALL) {
            FloorTemplate room = templates(spec.floor()).filter(t -> t.role() == FloorTemplate.Role.STAIRWELL_ROOM)
                    .findFirst().orElseThrow();
            List<String> map = draw(room, ALL_SIDES);

            for (int z = 1; z <= 6; z++) {
                assertEquals("#........", map.get(z).replace('+', '#').substring(0, 9), room.name() + " row " + z);
            }
        }
    }

    @Test
    void everyTemplateHasWayThroughEveryOpenSide() {
        for (FloorSpec spec : FloorSpec.ALL) {
            templates(spec.floor()).forEach(template -> {
                List<String> map = draw(template, ALL_SIDES);
                for (String edge : List.of(map.get(0).substring(6, 10), map.get(15).substring(6, 10))) {
                    assertFalse(edge.contains("#") || edge.contains("o"), template.name() + " is blocked: " + edge);
                }
            });
        }
    }
}
