package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.content.DataFile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class Front {
    public static final int HEIGHT = 4;
    public static final int BACKED_HEIGHT = 3;
    public static final int WALL = -1;
    public static final int HOUSE = 0;
    public static final int PORCH = 1;
    static final char DOOR = 'd';
    static final char DOOR_TOP = 'u';
    private static final String RESOURCE = "/data/crawlmode/saferoom/fronts.txt";
    private static final String NOTHING = ".#" + DOOR + DOOR_TOP;
    private static final int ROWS = 3;

    public static final List<Front> ALL = Stream.of(DataFile.read(RESOURCE).text().split("(?m)^---\\s*$")).map(Front::parse).toList();

    public record Part(int side, int up, int out) {}

    private final String name;
    private final int half;
    private final Map<Character, String> palette;
    private final Map<Part, Character> parts;

    private Front(String name, int half, Map<Character, String> palette, Map<Part, Character> parts) {
        this.name = name;
        this.half = half;
        this.palette = palette;
        this.parts = parts;
    }

    static Front parse(String text) {
        List<String> lines = text.lines().map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("//")).toList();
        String name = null;
        Map<Character, String> palette = new HashMap<>();
        Map<Part, Character> parts = new HashMap<>();
        int half = 0;
        for (int i = 0; i < lines.size(); i++) {
            String[] words = lines.get(i).split("\\s+");
            switch (words[0]) {
                case "front" -> name = words[1];
                case "palette" -> palette.put(words[1].charAt(0), words[2]);
                case "layer" -> {
                    int up = Integer.parseInt(words[1]) - 1;
                    for (int row = 0; row < ROWS; row++) {
                        String cells = lines.get(++i);
                        half = cells.length() / 2;
                        for (int at = 0; at < cells.length(); at++) {
                            char symbol = cells.charAt(at);
                            if (NOTHING.indexOf(symbol) < 0 && !palette.containsKey(symbol)) {
                                throw new FloorTemplateFormatException("Front " + name + " uses '" + symbol + "' with no palette entry");
                            }
                            parts.put(new Part(at - half, up, row + WALL), symbol);
                        }
                    }
                }
                default -> throw new FloorTemplateFormatException("Unknown line: " + lines.get(i));
            }
        }
        if (name == null || parts.size() != ROWS * HEIGHT * (2 * half + 1) || !Character.valueOf(DOOR).equals(parts.get(new Part(0, 0, HOUSE)))) {
            throw new FloorTemplateFormatException("A front needs a name, " + HEIGHT + " full layers and its door in the middle: " + name);
        }
        return new Front(name, half, Map.copyOf(palette), Map.copyOf(parts));
    }

    public String name() {
        return name;
    }

    public int half() {
        return half;
    }

    boolean standsOnTheGround(int side) {
        return NOTHING.indexOf(parts.get(new Part(side, 0, PORCH))) < 0 && side != 0;
    }

    static int x(DoorPos door, int side, int out) {
        return door.sideX(-side) + out * door.facing().dx();
    }

    static int z(DoorPos door, int side, int out) {
        return door.sideZ(-side) + out * door.facing().dz();
    }

    Map<FloorTemplate.Marker, String> blocks(DoorPos door, FloorStyle style) {
        int turns = switch (door.facing()) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
        };
        Map<FloorTemplate.Marker, String> blocks = new HashMap<>();
        parts.forEach((part, symbol) -> {
            String block = switch (symbol) {
                case DOOR -> doorBlock("lower");
                case DOOR_TOP -> doorBlock("upper");
                default -> palette.get(symbol);
            };
            if (block != null) {
                String dressed = style.dress(block);
                for (int turn = 0; turn < turns; turn++) {
                    dressed = QuarterTurn.of(dressed);
                }
                blocks.put(new FloorTemplate.Marker(Math.floorMod(x(door, part.side(), part.out()), FloorTemplate.SIZE), door.y() - FloorLayout.FLOOR_Y + part.up(),
                        Math.floorMod(z(door, part.side(), part.out()), FloorTemplate.SIZE)), dressed);
            }
        });
        return blocks;
    }

    private static String doorBlock(String half) {
        return "minecraft:spruce_door[facing=north,half=" + half + "]";
    }
}
