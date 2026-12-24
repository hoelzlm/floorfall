package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WaterTemplateTest {
    private static String layer(String name, String third) {
        String full = "#".repeat(16) + "\n";
        return "layer " + name + "\n" + full.repeat(3) + third + "\n" + full.repeat(12);
    }

    private static String basin(String role, String headers) {
        return "name basin\nrole " + role + "\nheight 6\ndepth 1\npalette # minecraft:stone\npalette W minecraft:water\n"
                + "palette G minecraft:glass\n" + headers
                + layer("-1", "#".repeat(16)) + layer("0", "####WWW~~~f#####");
    }

    private static final String FISH = "dweller f minecraft:cod\n";

    @Test
    void aBasinReachesBelowTheWalkway() {
        FloorTemplate basin = FloorTemplate.parse(basin("room", FISH));

        assertEquals(1, basin.depth());
        assertEquals(6, basin.height());
        assertEquals(Optional.of(new TemplateBlock("minecraft:stone", false)), basin.blockAt(5, -1, 3, Set.of()));
        assertEquals(Optional.empty(), basin.blockAt(5, -2, 3, Set.of()));
        assertTrue(basin.isWet(5, 0, 3));
        assertFalse(basin.isWet(3, 0, 3));
    }

    @Test
    void tideWaterIsAirUntilTheTideComes() {
        FloorTemplate basin = FloorTemplate.parse(basin("room", FISH));

        assertEquals(Optional.empty(), basin.blockAt(8, 0, 3, Set.of()));
        assertTrue(basin.isTide(8, 0, 3));
        assertTrue(basin.isWet(8, 0, 3));
        assertEquals(3, basin.tide().size());
    }

    @Test
    void aDwellerSwimsInItsOwnCellOfWater() {
        FloorTemplate basin = FloorTemplate.parse(basin("room", FISH));

        assertEquals(List.of(new FloorTemplate.Dweller(new FloorTemplate.Marker(10, 0, 3), "minecraft:cod")), basin.dwellers());
        assertTrue(basin.isWet(10, 0, 3));
    }

    @Test
    void aVillageClosesItsSidesWithTheWallsItNames() {
        FloorTemplate village = FloorTemplate.parse(basin("village", FISH + "walling #G#G\n") + layer("1", "...t............"));

        assertEquals(Optional.of(new TemplateBlock("minecraft:glass", false)), village.blockAt(0, 4, 7, EnumSet.noneOf(Side.class)));
        assertEquals(Optional.empty(), village.blockAt(0, 5, 7, EnumSet.noneOf(Side.class)));
        assertThrows(FloorTemplateFormatException.class, () -> FloorTemplate.parse(basin("village", FISH + "walling #Q#\n") + layer("1", "...t............")));
    }

    @Test
    void aSafeRoomDoorNeverStandsWithWaterInFrontOfIt() {
        DoorPos door = new DoorPos(5, 4, FloorLayout.FLOOR_Y + 1, 1, DoorFacing.SOUTH);

        assertTrue(SafeRoomDoorPlanner.candidates(5, new Wall(Set.of()), new CellPos(0, 0)).stream().anyMatch(entrance -> entrance.door().equals(door)));
        assertFalse(SafeRoomDoorPlanner.candidates(5, new Wall(Set.of(List.of(4, FloorLayout.FLOOR_Y, 2))), new CellPos(0, 0)).stream().anyMatch(entrance -> entrance.door().equals(door)));
        assertFalse(SafeRoomDoorPlanner.candidates(5, new Wall(Set.of(List.of(2, FloorLayout.FLOOR_Y + 1, 1))), new CellPos(0, 0)).stream().anyMatch(entrance -> entrance.door().equals(door)));
    }

    private record Wall(Set<List<Integer>> water) implements DoorTerrain {
        @Override
        public boolean solid(int x, int y, int z) {
            return y <= FloorLayout.FLOOR_Y || wall(x, y, z);
        }

        @Override
        public boolean wall(int x, int y, int z) {
            return y > FloorLayout.FLOOR_Y && y <= FloorLayout.FLOOR_Y + 4 && z == 0;
        }

        @Override
        public boolean gate(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean stairwell(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean wet(int x, int y, int z) {
            return water.contains(List.of(x, y, z));
        }
    }
}
