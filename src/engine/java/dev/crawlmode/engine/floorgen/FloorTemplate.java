package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class FloorTemplate {
    public static final int SIZE = 16;

    public enum Role {
        ROOM,
        CORRIDOR,
        VILLAGE,
        STAIRWELL_ROOM,
        SAFE_ROOM
    }

    public enum Furniture {
        CHEST('c', 3),
        FOOD_POT('f', 1),
        EXIT_DOOR('d', 1),
        ARRIVAL('a', 1),
        PANTRY_BARREL('y', 2),
        GUIDE('g', 1),
        TRADER('t', 1);

        private final char symbol;
        private final int required;

        Furniture(char symbol, int required) {
            this.symbol = symbol;
            this.required = required;
        }

        static Optional<Furniture> of(char symbol) {
            for (Furniture f : values()) {
                if (f.symbol == symbol) {
                    return Optional.of(f);
                }
            }
            return Optional.empty();
        }

        private int requiredIn(Role role) {
            return role == Role.SAFE_ROOM || role == Role.VILLAGE && this == TRADER ? required : 0;
        }

        static boolean marks(char symbol, Role role) {
            return of(symbol).filter(kind -> kind.requiredIn(role) > 0).isPresent();
        }
    }

    public record Marker(int x, int y, int z) {}

    private static final String RESERVED = ".newsk";
    private static final char SEAL = '%';
    private static final int VILLAGE_WALL = 3;
    private static final String AIR = "minecraft:air";

    private final String name;
    private final Role role;
    private final int height;
    private final Map<Character, String> palette;
    private final char[][][] grid;
    private final Marker marker;
    private final List<Marker> seals;
    private final Map<Furniture, List<Marker>> furniture;
    private final Headers headers;

    private record Headers(int walls, boolean turns, Track track, List<Marker> heaters) {}

    private FloorTemplate(String name, Role role, int height, Map<Character, String> palette, char[][][] grid, Marker marker,
            List<Marker> seals, Map<Furniture, List<Marker>> furniture, Headers headers) {
        this.headers = headers;
        this.name = name;
        this.role = role;
        this.height = height;
        this.palette = palette;
        this.grid = grid;
        this.marker = marker;
        this.seals = seals;
        this.furniture = furniture;
    }

    public String name() {
        return name;
    }

    public Role role() {
        return role;
    }

    public int height() {
        return height;
    }

    public Optional<Track> track() {
        return Optional.ofNullable(headers.track());
    }

    public List<Marker> heaters() {
        return headers.heaters();
    }

    public FloorTemplate lyingAlong(Set<Side> open) {
        boolean across = open.contains(Side.NORTH) && open.contains(Side.SOUTH) && !(open.contains(Side.WEST) && open.contains(Side.EAST));
        return headers.turns() && across ? turned() : this;
    }

    private FloorTemplate turned() {
        Map<Character, String> blocks = new HashMap<>();
        palette.forEach((symbol, block) -> blocks.put(symbol, QuarterTurn.of(block)));
        Map<Furniture, List<Marker>> places = new EnumMap<>(Furniture.class);
        furniture.forEach((kind, found) -> places.put(kind, QuarterTurn.of(found)));
        return new FloorTemplate(name, role, height, Map.copyOf(blocks), QuarterTurn.of(grid), marker, seals, Map.copyOf(places),
                new Headers(headers.walls(), false, headers.track() == null ? null : headers.track().turned(),
                        QuarterTurn.of(headers.heaters())));
    }

    public Optional<Marker> stairwellMarker() {
        return Optional.ofNullable(marker);
    }

    public List<Marker> sealMarkers() {
        return seals;
    }

    public boolean isSeal(int x, int y, int z) {
        if (x < 0 || x >= SIZE || z < 0 || z >= SIZE || y < 0 || y >= height) {
            return false;
        }
        return grid[y][z][x] == SEAL;
    }

    public List<String> paletteBlocks() {
        return palette.values().stream().distinct().sorted().toList();
    }

    public List<Marker> markers(Furniture kind) {
        return furniture.getOrDefault(kind, List.of());
    }

    public boolean isGate(int x, int y, int z) {
        if (x < 0 || x >= SIZE || z < 0 || z >= SIZE || y < 0 || y >= height) {
            return false;
        }
        return "news".indexOf(grid[y][z][x]) >= 0;
    }

    public Optional<TemplateBlock> blockAt(int x, int y, int z, Set<Side> open) {
        if (x < 0 || x >= SIZE || z < 0 || z >= SIZE || y < 0 || y >= height) {
            return Optional.empty();
        }
        char c = grid[y][z][x];
        if (c == 0 || c == '.' || Furniture.marks(c, role)) {
            return walledOff(x, y, z, open) ? Optional.of(new TemplateBlock(palette.get('#'), false)) : Optional.empty();
        }
        switch (c) {
            case 'n', 'e', 's', 'w' -> {
                Side side = c == 'n' ? Side.NORTH : c == 'e' ? Side.EAST : c == 's' ? Side.SOUTH : Side.WEST;
                return open.contains(side) ? Optional.empty() : Optional.of(new TemplateBlock(palette.get('#'), false));
            }
            case 'k' -> {
                return Optional.of(new TemplateBlock(palette.get('#'), true));
            }
            default -> {
                String id = palette.get(c);
                return AIR.equals(id) ? Optional.empty() : Optional.of(new TemplateBlock(id, false));
            }
        }
    }

    private boolean walledOff(int x, int y, int z, Set<Side> open) {
        return role == Role.VILLAGE && y > 0 && y <= headers.walls()
                && (z == 0 && !open.contains(Side.NORTH) || z == SIZE - 1 && !open.contains(Side.SOUTH)
                || x == 0 && !open.contains(Side.WEST) || x == SIZE - 1 && !open.contains(Side.EAST));
    }

    boolean fitsArrival() {
        int x = Math.floorMod(SpawnPoint.ARRIVAL.x(), SIZE);
        int y = SpawnPoint.ARRIVAL.y() - FloorLayout.FLOOR_Y;
        int z = Math.floorMod(SpawnPoint.ARRIVAL.z(), SIZE);
        return blockAt(x, y - 1, z, Set.of()).isPresent()
                && blockAt(x, y, z, Set.of()).isEmpty()
                && blockAt(x, y + 1, z, Set.of()).isEmpty();
    }

    public static FloorTemplate parse(String text) {
        String name = null;
        Role role = null;
        Integer height = null;
        Map<Character, String> palette = new HashMap<>();
        String[] lines = text.split("\\R");
        char[][][] grid = null;
        Marker marker = null;
        int walls = VILLAGE_WALL;
        boolean turns = false;
        Track track = null;
        List<Marker> heaters = new ArrayList<>();
        List<Marker> seals = new ArrayList<>();
        List<Marker> cells = new ArrayList<>();
        List<Furniture> kinds = new ArrayList<>();
        int i = 0;
        while (i < lines.length) {
            String line = lines[i].strip();
            i++;
            if (line.isEmpty() || line.startsWith("//")) {
                continue;
            }
            String[] parts = line.split("\\s+");
            switch (parts[0]) {
                case "name" -> name = need(parts, 2, line)[1];
                case "role" -> role = parseRole(need(parts, 2, line)[1]);
                case "height" -> {
                    height = Integer.parseInt(need(parts, 2, line)[1]);
                    if (height < 1) {
                        throw new FloorTemplateFormatException("Height must be positive");
                    }
                    grid = new char[height][SIZE][SIZE];
                }
                case "walls" -> walls = Integer.parseInt(need(parts, 2, line)[1]);
                case "turns" -> turns = true;
                case "heater" -> {
                    need(parts, 3, line);
                    heaters.add(new Marker(Integer.parseInt(parts[1]), 1, Integer.parseInt(parts[2])));
                }
                case "track" -> {
                    need(parts, 3, line);
                    track = new Track(Side.EAST, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                }
                case "palette" -> {
                    need(parts, 3, line);
                    if (parts[1].length() != 1 || RESERVED.indexOf(parts[1].charAt(0)) >= 0 && parts[1].charAt(0) != 'k') {
                        throw new FloorTemplateFormatException("Bad palette character in: " + line);
                    }
                    if (RESERVED.indexOf(parts[1].charAt(0)) >= 0) {
                        throw new FloorTemplateFormatException("Reserved palette character in: " + line);
                    }
                    palette.put(parts[1].charAt(0), parts[2]);
                }
                case "layer" -> {
                    if (grid == null || name == null) {
                        throw new FloorTemplateFormatException("'height' must come before layers");
                    }
                    String[] range = need(parts, 2, line)[1].split("-");
                    int from = Integer.parseInt(range[0]);
                    int to = range.length > 1 ? Integer.parseInt(range[1]) : from;
                    if (from < 0 || to < from || to >= height) {
                        throw new FloorTemplateFormatException("Layer out of range: " + line);
                    }
                    if (i + SIZE > lines.length) {
                        throw new FloorTemplateFormatException("Layer needs 16 rows: " + line);
                    }
                    for (int z = 0; z < SIZE; z++) {
                        String row = lines[i + z];
                        if (row.length() != SIZE) {
                            throw new FloorTemplateFormatException("Row must be 16 characters in " + name + ": '" + row + "'");
                        }
                        for (int x = 0; x < SIZE; x++) {
                            char c = row.charAt(x);
                            int px = x;
                            int pz = z;
                            for (int y = from; y <= to; y++) {
                                grid[y][z][x] = c;
                            }
                            Furniture.of(c).ifPresent(kind -> {
                                kinds.add(kind);
                                cells.add(new Marker(px, from, pz));
                            });
                            if (c == SEAL) {
                                for (int y = from; y <= to; y++) {
                                    seals.add(new Marker(px, y, pz));
                                }
                            }
                            if (c == 'X') {
                                if (marker != null) {
                                    throw new FloorTemplateFormatException("More than one Stairwell marker in " + name);
                                }
                                marker = new Marker(x, from, z);
                            }
                        }
                    }
                    i += SIZE;
                }
                default -> throw new FloorTemplateFormatException("Unknown line: " + line);
            }
        }
        if (name == null || role == null || height == null) {
            throw new FloorTemplateFormatException("Template needs name, role and height");
        }
        if (!palette.containsKey('#')) {
            throw new FloorTemplateFormatException("Template " + name + " needs a '#' palette entry");
        }
        for (char[][] layer : grid) {
            for (char[] row : layer) {
                for (char c : row) {
                    boolean furnished = Furniture.marks(c, role);
                    if (c != 0 && RESERVED.indexOf(c) < 0 && !furnished && !palette.containsKey(c)) {
                        throw new FloorTemplateFormatException("Template " + name + " uses '" + c + "' with no palette entry");
                    }
                }
            }
        }
        if (role == Role.STAIRWELL_ROOM && marker == null) {
            throw new FloorTemplateFormatException("Stairwell room " + name + " has no X marker");
        }
        if (role != Role.STAIRWELL_ROOM && marker != null) {
            throw new FloorTemplateFormatException("Only stairwell rooms may have an X marker: " + name);
        }
        if (role != Role.STAIRWELL_ROOM && !seals.isEmpty()) {
            throw new FloorTemplateFormatException("Only stairwell rooms may have a seal: " + name);
        }
        if (track != null && role != Role.ROOM && role != Role.CORRIDOR || turns && role == Role.STAIRWELL_ROOM) {
            throw new FloorTemplateFormatException("Only rooms and corridors have a track, and stairwell rooms do not turn: " + name);
        }
        for (Marker heater : heaters) {
            if (role != Role.ROOM && role != Role.CORRIDOR || heater.x() < 0 || heater.x() >= SIZE || heater.z() < 0 || heater.z() >= SIZE) {
                throw new FloorTemplateFormatException("A heater stands inside a room or corridor: " + name);
            }
        }
        Map<Furniture, List<Marker>> furniture = new EnumMap<>(Furniture.class);
        for (char reserved : palette.keySet()) {
            if (Furniture.marks(reserved, role)) {
                throw new FloorTemplateFormatException("Marker character '" + reserved + "' cannot be a palette entry in " + name);
            }
        }
        for (int k = 0; k < kinds.size(); k++) {
            if (kinds.get(k).requiredIn(role) > 0) {
                furniture.computeIfAbsent(kinds.get(k), f -> new ArrayList<>()).add(cells.get(k));
            }
        }
        for (Furniture kind : Furniture.values()) {
            int required = kind.requiredIn(role);
            int found = furniture.getOrDefault(kind, List.of()).size();
            if (found != required) {
                throw new FloorTemplateFormatException(name + " needs " + required + " " + kind + " marker(s), found " + found);
            }
        }
        return new FloorTemplate(name, role, height, Map.copyOf(palette), grid, marker, List.copyOf(seals), Map.copyOf(furniture),
                new Headers(walls, turns, track, List.copyOf(heaters)));
    }

    private static String[] need(String[] parts, int count, String line) {
        if (parts.length != count) {
            throw new FloorTemplateFormatException("Bad line: " + line);
        }
        return parts;
    }

    private static Role parseRole(String s) {
        return switch (s) {
            case "room" -> Role.ROOM;
            case "corridor" -> Role.CORRIDOR;
            case "village" -> Role.VILLAGE;
            case "stairwell_room" -> Role.STAIRWELL_ROOM;
            case "safe_room" -> Role.SAFE_ROOM;
            default -> throw new FloorTemplateFormatException("Unknown role: " + s);
        };
    }
}
