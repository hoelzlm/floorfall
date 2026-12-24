package dev.crawlmode.engine.npc;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Tips implements Saved<Tips.Snapshot> {
    public static final String RESOURCE = "/data/crawlmode/npc/tips.txt";
    private static final String ALWAYS = "always";
    private static final String FLOOR_TIPS = "floors";
    private static final String FIRST_TALK = "first-talk";
    private static final long SOON = 15 * CrawlConfig.TICKS_PER_MINUTE;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^}]*)}");
    private static final Map<String, Predicate<Situation>> CONDITIONS = conditions();
    private static final Map<String, Function<Situation, Object>> NUMBERS = Map.of(
            "floor", Situation::floor,
            "points", Situation::unspentPoints,
            "coins", situation -> situation.belongings().coins(),
            "boxes", situation -> situation.belongings().lootBoxes(),
            "minutes-left", situation -> minutes(situation.ticksLeft()),
            "minutes-until-window", situation -> minutes(situation.ticksUntilWindow()));

    private record Tip(OptionalInt floor, Set<String> conditions, String text) {
        boolean fits(Situation situation, boolean firstTalk) {
            return (floor.isEmpty() || floor.getAsInt() == situation.floor()) && conditions.stream().allMatch(condition ->
                    condition.equals(FIRST_TALK) ? firstTalk : CONDITIONS.get(condition).test(situation));
        }
    }

    public record Snapshot(Map<UUID, Set<String>> told) {
        public Snapshot {
            told = Map.copyOf(told);
        }
    }

    private final List<Tip> tips = new ArrayList<>();
    private final Map<UUID, Set<Tip>> told = new HashMap<>();

    private Tips() {}

    private static Map<String, Predicate<Situation>> conditions() {
        Map<String, Predicate<Situation>> known = new LinkedHashMap<>();
        known.put(ALWAYS, situation -> true);
        known.put(FIRST_TALK, situation -> true);
        known.put("stat-points", situation -> situation.unspentPoints() > 0);
        known.put("loot-box", situation -> situation.belongings().lootBoxes() > 0);
        known.put("pet-egg", situation -> situation.belongings().petEggs() > 0);
        known.put("coins", situation -> situation.belongings().coins() > 0);
        known.put("no-coins", situation -> situation.belongings().coins() == 0);
        known.put("no-pet", situation -> situation.companion() == Situation.Companion.NONE);
        known.put("pet", situation -> situation.companion() != Situation.Companion.NONE);
        known.put("pet-resting", situation -> situation.companion() == Situation.Companion.RESTING);
        known.put("window-open", situation -> situation.ticksUntilWindow() <= 0);
        known.put("window-closed", situation -> situation.ticksUntilWindow() > 0);
        known.put("window-soon", situation -> situation.ticksUntilWindow() > 0 && situation.ticksUntilWindow() <= SOON);
        return known;
    }

    private static String minutes(long ticks) {
        long minutes = Math.ceilDiv(Math.max(0, ticks), CrawlConfig.TICKS_PER_MINUTE);
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }

    public static Tips shipped() {
        return load(DataFile.read(RESOURCE), FloorFile.TIPS::of);
    }

    public static Tips load(DataFile file, Function<FloorSpec, DataFile> ofFloor) {
        Tips tips = new Tips();
        file.forEachLine(line -> {
            if (line.equals(FLOOR_TIPS)) {
                FloorSpec.ALL.forEach(spec -> ofFloor.apply(spec)
                        .forEachLine(tip -> tips.tips.add(parse(OptionalInt.of(spec.floor()), tip))));
            } else {
                tips.tips.add(parse(OptionalInt.empty(), line));
            }
        });
        if (tips.tips.stream().noneMatch(tip -> tip.floor().isEmpty() && tip.conditions().equals(Set.of(ALWAYS)))) {
            throw new DataFormatException(file.path() + ": the guide needs at least one tip for '" + ALWAYS + "'");
        }
        return tips;
    }

    private static Tip parse(OptionalInt floor, String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length != 2 || parts[1].isBlank()) {
            throw new DataFormatException("expected 'condition ... | text'");
        }
        Set<String> conditions = Set.copyOf(List.of(parts[0].strip().split("\\s+")));
        for (String condition : conditions) {
            if (!CONDITIONS.containsKey(condition)) {
                throw new DataFormatException("unknown condition '" + condition + "'");
            }
        }
        Matcher placeholder = PLACEHOLDER.matcher(parts[1]);
        while (placeholder.find()) {
            if (!NUMBERS.containsKey(placeholder.group(1))) {
                throw new DataFormatException("unknown placeholder '" + placeholder.group() + "'");
            }
        }
        return new Tip(floor, conditions, parts[1].strip());
    }

    String next(UUID crawler, Situation situation) {
        Set<Tip> heard = told.computeIfAbsent(crawler, id -> new HashSet<>());
        List<Tip> fitting = tips.stream().filter(tip -> tip.fits(situation, heard.isEmpty())).toList();
        if (heard.containsAll(fitting)) {
            fitting.forEach(heard::remove);
        }
        Tip tip = fitting.stream().filter(candidate -> !heard.contains(candidate)).findFirst().orElseThrow();
        heard.add(tip);
        return PLACEHOLDER.matcher(tip.text()).replaceAll(match -> NUMBERS.get(match.group(1)).apply(situation).toString());
    }

    void forget(UUID crawler) {
        told.remove(crawler);
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, Set<String>> texts = new HashMap<>();
        told.forEach((crawler, heard) -> texts.put(crawler, heard.stream().map(Tip::text).collect(Collectors.toSet())));
        return new Snapshot(texts);
    }

    @Override
    public void restore(Snapshot snapshot) {
        told.clear();
        snapshot.told().forEach((crawler, texts) -> told.put(crawler,
                tips.stream().filter(tip -> texts.contains(tip.text())).collect(Collectors.toCollection(HashSet::new))));
    }
}
