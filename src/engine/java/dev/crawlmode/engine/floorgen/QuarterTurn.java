package dev.crawlmode.engine.floorgen;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class QuarterTurn {
    private static final int SIXTEENTHS = 16;
    private static final Map<Character, Character> GATES = Map.of('n', 'e', 'e', 's', 's', 'w', 'w', 'n');
    private static final Map<String, String> SIDES = Map.of("north", "east", "east", "south", "south", "west", "west", "north");
    private static final Map<String, String> AXES = Map.of("x", "z", "z", "x");
    private static final Map<String, String> SHAPES = Map.ofEntries(Map.entry("north_south", "east_west"), Map.entry("east_west", "north_south"),
            Map.entry("ascending_north", "ascending_east"), Map.entry("ascending_east", "ascending_south"),
            Map.entry("ascending_south", "ascending_west"), Map.entry("ascending_west", "ascending_north"),
            Map.entry("north_east", "south_east"), Map.entry("south_east", "south_west"),
            Map.entry("south_west", "north_west"), Map.entry("north_west", "north_east"));

    private QuarterTurn() {}

    static char[][][] of(char[][][] grid) {
        int last = FloorTemplate.SIZE - 1;
        char[][][] turned = new char[grid.length][FloorTemplate.SIZE][FloorTemplate.SIZE];
        for (int y = 0; y < grid.length; y++) {
            for (int z = 0; z <= last; z++) {
                for (int x = 0; x <= last; x++) {
                    turned[y][x][last - z] = GATES.getOrDefault(grid[y][z][x], grid[y][z][x]);
                }
            }
        }
        return turned;
    }

    static FloorTemplate.Marker of(FloorTemplate.Marker marker) {
        return new FloorTemplate.Marker(FloorTemplate.SIZE - 1 - marker.z(), marker.y(), marker.x());
    }

    static List<FloorTemplate.Marker> of(List<FloorTemplate.Marker> markers) {
        return markers.stream().map(QuarterTurn::of).toList();
    }

    static String of(String block) {
        int open = block.indexOf('[');
        return open < 0 ? block : block.substring(0, open + 1)
                + Stream.of(block.substring(open + 1, block.length() - 1).split(",")).map(QuarterTurn::state).collect(Collectors.joining(",")) + "]";
    }

    private static String state(String property) {
        String[] pair = property.split("=");
        String name = SIDES.getOrDefault(pair[0], pair[0]);
        return name + "=" + switch (name) {
            case "facing" -> SIDES.getOrDefault(pair[1], pair[1]);
            case "axis" -> AXES.getOrDefault(pair[1], pair[1]);
            case "shape" -> SHAPES.getOrDefault(pair[1], pair[1]);
            case "rotation" -> String.valueOf((Integer.parseInt(pair[1]) + SIXTEENTHS / 4) % SIXTEENTHS);
            default -> pair[1];
        };
    }
}
