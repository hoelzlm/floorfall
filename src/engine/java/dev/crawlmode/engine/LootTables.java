package dev.crawlmode.engine;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

public final class LootTables {
    private static final String RESOURCE = "/data/crawlmode/loot/tables.txt";
    public static final Set<String> STAIRWELL_AIDS =
            Set.of("seekers_draught", "echo_chime", "revealing_lantern", "fragment_map");

    private record Entry(LootItem item, int weight, int fromFloor) {}

    private static final class Table {
        int rolls;
        int fromFloor = 1;
        final List<Entry> entries = new ArrayList<>();

        List<Entry> on(int floor) {
            return entries.stream().filter(entry -> entry.fromFloor() <= floor).toList();
        }
    }

    private final Map<LootTier, Table> tables;

    private LootTables(Map<LootTier, Table> tables) {
        this.tables = tables;
    }

    public static List<DataFile> files() {
        return Stream.concat(Stream.of(DataFile.read(RESOURCE)), FloorFile.LOOT.ofEveryFloor().stream()).toList();
    }

    public static LootTables shipped() {
        return load(DataFile.read(RESOURCE), FloorFile.LOOT::of);
    }

    public static LootTables load(Reader reader) {
        return load(DataFile.of("tables.txt", reader), spec -> new DataFile(FloorFile.LOOT.name(), ""));
    }

    static LootTables load(DataFile common, Function<FloorSpec, DataFile> ofFloor) {
        Map<LootTier, Table> tables = new EnumMap<>(LootTier.class);
        for (LootTier tier : LootTier.values()) {
            tables.put(tier, new Table());
        }
        common.forEachLine(line -> parseLine(line, 1, tables));
        int previous = 0;
        int earliest = 1;
        for (LootTier tier : LootTier.values()) {
            Table table = tables.get(tier);
            if (table.rolls < 1) {
                throw new DataFormatException(tier.key() + ": missing 'rolls'");
            }
            if (table.entries.isEmpty()) {
                throw new DataFormatException(tier.key() + ": no entries");
            }
            if (table.rolls < previous) {
                throw new DataFormatException(tier.key() + ": rolls must not drop below the tier before it");
            }
            previous = table.rolls;
            if (table.fromFloor < earliest) {
                throw new DataFormatException(tier.key() + ": must not come on an earlier Floor than the tier before it");
            }
            earliest = table.fromFloor;
        }
        for (FloorSpec spec : FloorSpec.ALL) {
            ofFloor.apply(spec).forEachLine(line -> parseLine(line, spec.floor(), tables));
        }
        return new LootTables(tables);
    }

    private static void parseLine(String line, int floor, Map<LootTier, Table> tables) {
        String[] parts = line.split("\\s+");
        LootTier tier = null;
        for (LootTier t : LootTier.values()) {
            if (t.key().equals(parts[0])) {
                tier = t;
            }
        }
        if (tier == null) {
            throw new DataFormatException("unknown tier '" + parts[0] + "'");
        }
        if (parts.length < 3) {
            throw new DataFormatException("expected '<tier> <kind> <id> ...'");
        }
        Table table = tables.get(tier);
        if (parts[1].equals("rolls")) {
            if (floor > 1) {
                throw new DataFormatException("a Floor adds entries, it does not change 'rolls'");
            }
            table.rolls = positive(parts[2], "rolls");
            return;
        }
        if (parts[1].equals("from-floor")) {
            if (floor > 1) {
                throw new DataFormatException("a Floor adds entries, it does not change 'from-floor'");
            }
            table.fromFloor = positive(parts[2], "from-floor");
            return;
        }
        LootItem.Kind kind = switch (parts[1]) {
            case "gear" -> LootItem.Kind.GEAR;
            case "food" -> LootItem.Kind.FOOD;
            case "aid" -> LootItem.Kind.AID;
            default -> throw new DataFormatException("unknown kind '" + parts[1] + "'");
        };
        String id = parts[2];
        if (kind == LootItem.Kind.AID && !STAIRWELL_AIDS.contains(id)) {
            throw new DataFormatException("unknown Stairwell Aid '" + id + "'");
        }
        int weight = 0;
        int count = 1;
        Map<String, Integer> enchants = new LinkedHashMap<>();
        for (int i = 3; i < parts.length; i++) {
            String[] kv = parts[i].split("=", 2);
            if (kv.length != 2) {
                throw new DataFormatException("bad option '" + parts[i] + "'");
            }
            switch (kv[0]) {
                case "weight" -> weight = positive(kv[1], "weight");
                case "count" -> count = positive(kv[1], "count");
                case "enchant" -> {
                    int colon = kv[1].lastIndexOf(':');
                    if (colon <= 0) {
                        throw new DataFormatException("enchant must be 'id:level'");
                    }
                    enchants.put(kv[1].substring(0, colon), positive(kv[1].substring(colon + 1), "enchant level"));
                }
                default -> throw new DataFormatException("unknown option '" + kv[0] + "'");
            }
        }
        if (weight < 1) {
            throw new DataFormatException("missing 'weight'");
        }
        table.entries.add(new Entry(new LootItem(kind, id, count, Map.copyOf(enchants)), weight, floor));
    }

    private static int positive(String text, String what) {
        try {
            int n = Integer.parseInt(text);
            if (n >= 1) {
                return n;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new DataFormatException(what + " must be a whole number of at least 1");
    }

    public int rolls(LootTier tier) {
        return tables.get(tier).rolls;
    }

    public int fromFloor(LootTier tier) {
        return tables.get(tier).fromFloor;
    }

    LootTier mostOn(int floor, LootTier wanted) {
        LootTier most = LootTier.COPPER;
        for (LootTier tier : LootTier.values()) {
            if (tier.compareTo(wanted) <= 0 && fromFloor(tier) <= floor) {
                most = tier;
            }
        }
        return most;
    }

    public List<LootItem> entries(LootTier tier) {
        return tables.get(tier).entries.stream().map(Entry::item).toList();
    }

    public List<LootItem> open(LootTier tier, int floor, IntUnaryOperator pick) {
        Table table = tables.get(tier);
        List<Entry> entries = table.on(floor);
        int total = entries.stream().mapToInt(Entry::weight).sum();
        List<LootItem> result = new ArrayList<>();
        for (int roll = 0; roll < table.rolls; roll++) {
            int at = pick.applyAsInt(total);
            for (Entry entry : entries) {
                if (at < entry.weight()) {
                    result.add(entry.item());
                    break;
                }
                at -= entry.weight();
            }
        }
        return result;
    }
}
