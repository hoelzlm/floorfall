package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record FloorSpec(int floor, String name, int areas, int minStairwells, int maxStairwells, int fromLevel, int toLevel,
        double experienceFactor, int coinsFactor, double audienceFactor, LootTier leastBox, boolean borrowed, boolean house,
        double bossExperienceFactor, double eliteExperienceFactor) {
    public static final long SEED_STRIDE = 0x9E3779B97F4A7C15L;
    static final String FOLDER = "/data/crawlmode/floors/";
    private static final String BORROWED = "borrowed";
    private static final String HOUSE = "house";
    private static final String BOSS_EXPERIENCE = "boss-experience";
    private static final String ELITE_EXPERIENCE = "elite-experience";
    private static final Map<String, Integer> FIELDS = Map.of("name", 1, "areas", 1, "stairwells", 2, "levels", 2,
            "experience", 1, "coins", 1, "audience", 1, "least-box", 1);
    private static final Map<String, Integer> OPTIONAL = Map.of(BOSS_EXPERIENCE, 1, ELITE_EXPERIENCE, 1);
    private static final Map<String, Integer> KNOWN = Stream.concat(FIELDS.entrySet().stream(), OPTIONAL.entrySet().stream())
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

    public static final List<FloorSpec> ALL = loadAll(DataFile.read(FOLDER + "floors.txt"));

    private static List<FloorSpec> loadAll(DataFile index) {
        int[] count = new int[1];
        index.forEachLine(line -> count[0] = fieldsOf(line, Map.of("floors", 1)).whole(0));
        if (count[0] < 1) {
            throw new DataFormatException(index.path() + ": missing 'floors'");
        }
        return IntStream.rangeClosed(1, count[0]).mapToObj(floor -> load(floor, DataFile.read(FOLDER + floor + "/floor.txt"))).toList();
    }

    static FloorSpec load(int floor, DataFile file) {
        Map<String, Fields> given = new HashMap<>();
        Set<String> marks = new HashSet<>();
        file.forEachLine(line -> {
            if (line.equals(BORROWED) || line.equals(HOUSE)) {
                marks.add(line);
                return;
            }
            Fields fields = fieldsOf(line, KNOWN);
            if (given.putIfAbsent(fields.key(), fields) != null) {
                throw new DataFormatException("'" + fields.key() + "' is already set");
            }
        });
        FIELDS.keySet().stream().filter(key -> !given.containsKey(key)).sorted().findFirst().ifPresent(key -> {
            throw new DataFormatException(file.path() + ": missing '" + key + "'");
        });
        Fields stairwells = given.get("stairwells");
        Fields levels = given.get("levels");
        return new FloorSpec(floor, given.get("name").text(0), given.get("areas").whole(0), stairwells.whole(0), stairwells.whole(1),
                levels.whole(0), levels.whole(1), given.get("experience").number(0), given.get("coins").whole(0),
                given.get("audience").number(0), given.get("least-box").tier(0), marks.contains(BORROWED), marks.contains(HOUSE),
                optional(given, BOSS_EXPERIENCE), optional(given, ELITE_EXPERIENCE));
    }

    private static double optional(Map<String, Fields> given, String key) {
        return given.containsKey(key) ? given.get(key).number(0) : 1;
    }

    private record Fields(String key, List<String> values) {
        String text(int index) {
            return values.get(index);
        }

        int whole(int index) {
            return (int) number(index);
        }

        double number(int index) {
            return Double.parseDouble(text(index));
        }

        LootTier tier(int index) {
            return tierOf(text(index)).orElseThrow();
        }
    }

    private static Optional<LootTier> tierOf(String key) {
        return Stream.of(LootTier.values()).filter(tier -> tier.key().equals(key)).findFirst();
    }

    private static Fields fieldsOf(String line, Map<String, Integer> known) {
        List<String> parts = List.of(line.split("\\s*\\|\\s*", -1));
        String key = parts.getFirst();
        List<String> values = parts.subList(1, parts.size());
        if (!known.containsKey(key)) {
            throw new DataFormatException("unknown key '" + key + "'");
        }
        if (values.size() != known.get(key)) {
            throw new DataFormatException("expected " + known.get(key) + " after '" + key + "'");
        }
        switch (key) {
            case "name" -> require(!values.getFirst().isEmpty(), "a Floor needs a name");
            case "least-box" -> require(tierOf(values.getFirst()).isPresent(), "unknown tier '" + values.getFirst() + "'");
            case "experience", BOSS_EXPERIENCE, ELITE_EXPERIENCE, "audience" -> require(values.getFirst().matches("\\d{1,6}(\\.\\d{1,4})?") && Double.parseDouble(values.getFirst()) > 0,
                    "not a number above 0: '" + values.getFirst() + "'");
            default -> {
                for (String value : values) {
                    require(value.matches("[1-9]\\d{0,5}"), "not a whole number of at least 1: '" + value + "'");
                }
                require(values.size() < 2 || Integer.parseInt(values.get(0)) <= Integer.parseInt(values.get(1)),
                        "the first number must not be above the second");
            }
        }
        return new Fields(key, values);
    }

    private static void require(boolean holds, String otherwise) {
        if (!holds) {
            throw new DataFormatException(otherwise);
        }
    }

    public FloorSpec(int floor, String name, int areas, int minStairwells, int maxStairwells, int fromLevel, int toLevel,
            double experienceFactor, int coinsFactor, double audienceFactor, LootTier leastBox, boolean borrowed, boolean house) {
        this(floor, name, areas, minStairwells, maxStairwells, fromLevel, toLevel, experienceFactor, coinsFactor, audienceFactor,
                leastBox, borrowed, house, 1, 1);
    }

    public static Optional<FloorSpec> forFloor(int floor) {
        return ALL.stream().filter(s -> s.floor == floor).findFirst();
    }

    public static FloorSpec nearest(int floor) {
        return ALL.get(Math.clamp(floor, 1, ALL.size()) - 1);
    }

    public static FloorSpec last() {
        return ALL.getLast();
    }

    public long seedFor(long worldSeed) {
        return worldSeed + (floor - 1) * SEED_STRIDE;
    }
}
