package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.progression.Stat;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class CallingRules {
    public static final String RESOURCE = "/data/crawlmode/calling/callings.txt";
    static final int OFFERS = 3;
    private static final String CALLING = "calling";
    private static final String IMPROVEMENT = "improvement";
    private static final int CALLING_FIELDS = 10;
    private static final int IMPROVEMENT_FIELDS = 6;
    private static final int IMPROVEMENTS = 2;
    private static final Map<String, Integer> GENERAL_FIELDS =
            Map.of("floor", 2, "grows", 2, "seconds", 2, "close-call", 3, "ranged", 2, "newcomers", 2, "late", 2, "luck", 2);
    private static final Pattern STAT = Pattern.compile("([a-z]+)\\+([1-9]\\d?)");
    private static final Pattern ITEM = Pattern.compile("([a-z0-9_.-]+:[a-z0-9_./-]+)(?:\\*([1-9]\\d?))?");
    private static final Pattern SPELL = Pattern.compile("spell=([a-z0-9_]+)");

    private record Written(Calling calling, String passive) {}

    private final Map<String, Written> written = new LinkedHashMap<>();
    private final Map<String, List<Improvement>> improvements = new HashMap<>();
    private final Set<String> ids = new HashSet<>();
    private final Map<String, Calling> callings = new LinkedHashMap<>();
    private final Map<String, String[]> general = new HashMap<>();

    private CallingRules() {}

    public static CallingRules shipped() {
        return load(new StringReader(DataFile.read(RESOURCE).text()));
    }

    public static CallingRules load(Reader reader) {
        CallingRules rules = new CallingRules();
        DataFile.of("callings.txt", reader).forEachLine(line -> rules.read(line.split("\\s*\\|\\s*", -1)));
        rules.requireComplete();
        return rules;
    }

    private void read(String[] fields) {
        if (fields[0].equals(CALLING)) {
            requireFields(fields, CALLING_FIELDS);
            Calling calling = calling(fields);
            written.put(calling.id(), new Written(calling, fields[8]));
            return;
        }
        if (fields[0].equals(IMPROVEMENT)) {
            requireFields(fields, IMPROVEMENT_FIELDS);
            improvements.computeIfAbsent(fields[1], id -> new ArrayList<>()).add(improvement(fields));
            return;
        }
        if (!GENERAL_FIELDS.containsKey(fields[0])) {
            throw new DataFormatException("unknown entry '" + fields[0] + "'");
        }
        requireFields(fields, GENERAL_FIELDS.get(fields[0]));
        if (general.putIfAbsent(fields[0], fields) != null) {
            throw new DataFormatException("'" + fields[0] + "' is already set");
        }
        switch (fields[0]) {
            case "floor", "grows", "seconds" -> atLeastOne(fields[1]);
            case "close-call" -> {
                share(fields[1]);
                atLeastOne(fields[2]);
            }
            default -> requireText(fields[1]);
        }
    }

    private void requireComplete() {
        for (String needed : GENERAL_FIELDS.keySet()) {
            if (!general.containsKey(needed)) {
                throw new DataFormatException("missing '" + needed + "'");
            }
        }
        if (growsOn() <= floor()) {
            throw new DataFormatException("grows must be a later floor than floor");
        }
        written.forEach((id, entry) -> callings.put(id, grown(entry.calling())));
        List<String> newcomers = newcomers();
        newcomers.stream().filter(id -> !callings.containsKey(id)).findFirst().ifPresent(id -> {
            throw new DataFormatException("newcomers: unknown calling '" + id + "'");
        });
        if (newcomers.stream().distinct().count() < OFFERS) {
            throw new DataFormatException("newcomers must name at least three callings");
        }
    }

    private Calling grown(Calling calling) {
        List<Improvement> choice = improvements.getOrDefault(calling.id(), List.of());
        if (choice.size() != IMPROVEMENTS) {
            throw new DataFormatException(calling.id() + " needs exactly two improvements");
        }
        return new Calling(calling.id(), calling.name(), calling.colour(), calling.deed(), calling.typicalCount(), calling.because(),
                calling.stats(), calling.gift(), calling.passive(), calling.text(), choice);
    }

    private Improvement improvement(String[] fields) {
        Written calling = written.get(fields[1]);
        if (calling == null) {
            throw new DataFormatException("improvement of an unknown calling '" + fields[1] + "', write the calling first");
        }
        requireNewId(fields[2]);
        requireText(fields[3]);
        requireText(fields[5]);
        Passive passive = PassiveLine.parse(calling.passive(), fields[4]);
        if (passive.equals(calling.calling().passive())) {
            throw new DataFormatException("improvement '" + fields[2] + "' changes nothing");
        }
        return new Improvement(fields[2], fields[3], passive, fields[5]);
    }

    private void requireNewId(String id) {
        if (!id.matches("[a-z0-9_]+")) {
            throw new DataFormatException("bad id '" + id + "'");
        }
        if (!ids.add(id)) {
            throw new DataFormatException("duplicate id '" + id + "'");
        }
    }

    private Calling calling(String[] fields) {
        requireNewId(fields[1]);
        requireText(fields[2]);
        requireText(fields[9]);
        if (!fields[3].matches("[0-9a-f]{6}")) {
            throw new DataFormatException("colour must be six hex digits, not '" + fields[3] + "'");
        }
        String[] footage = fields[4].split("=", 2);
        Deed deed = Deed.fromKey(footage[0])
                .orElseThrow(() -> new DataFormatException("unknown deed '" + footage[0] + "'"));
        int typicalCount = atLeastOne(footage.length == 2 ? footage[1] : "");
        if (!fields[5].contains(Calling.COUNT_PLACEHOLDER)) {
            throw new DataFormatException("the reason must say " + Calling.COUNT_PLACEHOLDER);
        }
        return new Calling(fields[1], fields[2], Integer.parseInt(fields[3], 16), deed, typicalCount, fields[5],
                stats(fields[6]), gift(fields[7]), PassiveLine.parse(fields[8]), fields[9], List.of());
    }

    private static Map<Stat, Integer> stats(String text) {
        Map<Stat, Integer> stats = new LinkedHashMap<>();
        for (String part : text.split("\\s+")) {
            Matcher change = STAT.matcher(part);
            Stat stat = change.matches() ? Stat.fromKey(change.group(1)).orElse(null) : null;
            if (stat == null || stats.put(stat, Integer.parseInt(change.group(2))) != null) {
                throw new DataFormatException("bad Stat change '" + part + "', write for example vigor+5");
            }
        }
        return stats;
    }

    private static Gift gift(String text) {
        Matcher spell = SPELL.matcher(text);
        if (spell.matches()) {
            return new Gift.Spell(spell.group(1));
        }
        List<LootItem> items = new ArrayList<>();
        for (String part : text.split("\\s+")) {
            Matcher item = ITEM.matcher(part);
            if (!item.matches()) {
                throw new DataFormatException("bad gift '" + part + "', write minecraft:bow, minecraft:arrow*64 or spell=id");
            }
            items.add(new LootItem(LootItem.Kind.GEAR, item.group(1),
                    item.group(2) == null ? 1 : Integer.parseInt(item.group(2)), Map.of()));
        }
        return new Gift.Items(items);
    }

    private static void requireFields(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new DataFormatException("expected " + expected + " fields");
        }
    }

    private static void requireText(String text) {
        if (text.isEmpty()) {
            throw new DataFormatException("a text is missing");
        }
    }

    private static int atLeastOne(String text) {
        if (!text.matches("[1-9]\\d{0,5}")) {
            throw new DataFormatException("must be a whole number of at least 1, not '" + text + "'");
        }
        return Integer.parseInt(text);
    }

    private static double share(String text) {
        if (!text.matches("0\\.\\d+")) {
            throw new DataFormatException("must be a share between 0 and 1, not '" + text + "'");
        }
        return Double.parseDouble(text);
    }

    public List<Calling> all() {
        return List.copyOf(callings.values());
    }

    public Optional<Calling> find(String id) {
        return Optional.ofNullable(callings.get(id));
    }

    public List<LootItem> giftItems() {
        return callings.values().stream().map(Calling::gift)
                .flatMap(gift -> gift instanceof Gift.Items given ? given.items().stream() : Stream.empty()).toList();
    }

    void requireSpells(SpellRules spells) {
        callings.values().forEach(calling -> {
            if (calling.gift() instanceof Gift.Spell spell && spells.find(spell.id()).isEmpty()) {
                throw new DataFormatException(calling.id() + ": unknown spell '" + spell.id() + "'");
            }
        });
    }

    int floor() {
        return atLeastOne(general.get("floor")[1]);
    }

    int growsOn() {
        return atLeastOne(general.get("grows")[1]);
    }

    int ticksToChoose() {
        return Clock.ticks(atLeastOne(general.get("seconds")[1]));
    }

    double closeCallShare() {
        return share(general.get("close-call")[1]);
    }

    int closeCallTicks() {
        return Clock.ticks(atLeastOne(general.get("close-call")[2]));
    }

    boolean isRanged(String weapon) {
        return Set.of(general.get("ranged")[1].split("\\s+")).contains(weapon);
    }

    private List<String> newcomers() {
        return List.of(general.get("newcomers")[1].split("\\s+"));
    }

    List<CallingOffer> offersFor(Footage footage, IntUnaryOperator pick) {
        List<Calling> earned = callings.values().stream().filter(calling -> calling.fit(footage) >= 1)
                .sorted(Comparator.comparingDouble((Calling calling) -> calling.fit(footage)).reversed())
                .limit(OFFERS).toList();
        List<CallingOffer> offers = new ArrayList<>();
        earned.forEach(calling -> offers.add(new CallingOffer(calling.id(), calling.reason(footage))));
        List<String> rest = new ArrayList<>(newcomers().stream().distinct()
                .filter(id -> earned.stream().noneMatch(calling -> calling.id().equals(id))).toList());
        String excuse = general.get(footage.isBlank() ? "late" : "luck")[1];
        while (offers.size() < OFFERS) {
            offers.add(new CallingOffer(rest.remove(pick.applyAsInt(rest.size())), excuse));
        }
        return List.copyOf(offers);
    }
}
