package dev.crawlmode.engine.handbook;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.aids.StairwellAids;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.SafeRoomDoorPlanner;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.settings.CrawlSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Handbook {
    public static final String RESOURCE = "/data/crawlmode/handbook/pages.txt";
    private static final String PAGE = "page";
    private static final String FLOOR_PAGES = "floor-pages";
    private static final String KEY = "key ";
    private static final String NAME = "name ";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]+)}");
    private static final Set<String> CONDITIONS = Set.of("permanent", "respawn", "alone", "together");
    private static final Set<String> FACTS = Set.of("floors", "floor-minutes", "window-minutes", "doors", "lantern-range",
            "max-level", "points-per-level", "max-rank", "elimination", "difficulty");

    private record Draft(String title, Set<String> conditions, List<String> paragraphs) {}

    private final List<Draft> drafts = new ArrayList<>();

    private Handbook() {}

    public static Handbook shipped() {
        return load(DataFile.read(RESOURCE), FloorFile.HANDBOOK::of);
    }

    public static Handbook load(DataFile file, Function<FloorSpec, DataFile> ofFloor) {
        Handbook handbook = new Handbook();
        file.forEachLine(line -> {
            if (line.equals(FLOOR_PAGES)) {
                FloorSpec.ALL.forEach(spec -> ofFloor.apply(spec).forEachLine(handbook::read));
            } else {
                handbook.read(line);
            }
        });
        if (handbook.drafts.isEmpty()) {
            throw new DataFormatException(file.path() + ": needs at least one page");
        }
        for (Draft draft : handbook.drafts) {
            if (draft.paragraphs().isEmpty()) {
                throw new DataFormatException(file.path() + ": the page '" + draft.title() + "' is empty");
            }
        }
        return handbook;
    }

    private void read(String line) {
        String[] fields = line.split("\\s*\\|\\s*", -1);
        if (fields[0].equals(PAGE)) {
            if (fields.length < 2 || fields.length > 3 || fields[1].isEmpty()) {
                throw new DataFormatException("expected 'page | title' or 'page | title | condition ...'");
            }
            Set<String> conditions = fields.length == 3
                    ? new LinkedHashSet<>(Arrays.asList(fields[2].split("\\s+"))) : Set.of();
            conditions.stream().filter(condition -> !CONDITIONS.contains(condition)).findFirst().ifPresent(unknown -> {
                throw new DataFormatException("unknown condition '" + unknown + "'");
            });
            drafts.add(new Draft(fields[1], conditions, new ArrayList<>()));
            return;
        }
        if (drafts.isEmpty()) {
            throw new DataFormatException("text before the first 'page | title' line");
        }
        Matcher placeholders = PLACEHOLDER.matcher(line);
        while (placeholders.find()) {
            String inside = placeholders.group(1);
            if (!inside.startsWith(KEY) && !inside.startsWith(NAME) && !FACTS.contains(inside)) {
                throw new DataFormatException("unknown placeholder '{" + inside + "}'");
            }
        }
        drafts.getLast().paragraphs().add(line);
    }

    public List<HandbookPage> write(CrawlSettings settings, boolean singlePlayer, ProgressionRules progression, SpellRules spells) {
        Set<String> holding = Set.of(settings.elimination() == EliminationConfig.Mode.PERMANENT ? "permanent" : "respawn",
                singlePlayer ? "alone" : "together");
        Map<String, String> facts = Map.ofEntries(
                Map.entry("floors", String.valueOf(FloorSpec.last().floor())),
                Map.entry("floor-minutes", CrawlSettings.number(settings.floorTimerMinutes())),
                Map.entry("window-minutes", String.valueOf(CrawlConfig.DESCENT_WINDOW_MINUTES)),
                Map.entry("doors", String.valueOf(FloorSpec.ALL.stream()
                        .mapToInt(spec -> SafeRoomDoorPlanner.doorsFor(spec.areas())).min().orElseThrow())),
                Map.entry("lantern-range", String.valueOf(StairwellAids.LANTERN_RANGE)),
                Map.entry("max-level", String.valueOf(progression.maxLevel())),
                Map.entry("points-per-level", String.valueOf(progression.pointsPerLevel())),
                Map.entry("max-rank", String.valueOf(spells.maxRank())),
                Map.entry("elimination", settings.elimination() == EliminationConfig.Mode.PERMANENT ? "final" : "not final"),
                Map.entry("difficulty", settings.difficulty().describe()));
        return drafts.stream().filter(draft -> holding.containsAll(draft.conditions()))
                .map(draft -> new HandbookPage(draft.title(),
                        draft.paragraphs().stream().map(paragraph -> parts(paragraph, facts)).toList()))
                .toList();
    }

    private static List<HandbookPart> parts(String paragraph, Map<String, String> facts) {
        List<HandbookPart> parts = new ArrayList<>();
        StringBuilder words = new StringBuilder();
        Matcher placeholders = PLACEHOLDER.matcher(paragraph);
        int from = 0;
        while (placeholders.find()) {
            words.append(paragraph, from, placeholders.start());
            from = placeholders.end();
            String inside = placeholders.group(1);
            if (facts.containsKey(inside)) {
                words.append(facts.get(inside));
                continue;
            }
            flush(words, parts);
            parts.add(inside.startsWith(KEY) ? new HandbookPart.Key(inside.substring(KEY.length()).strip())
                    : new HandbookPart.Name(inside.substring(NAME.length()).strip()));
        }
        words.append(paragraph.substring(from));
        flush(words, parts);
        return List.copyOf(parts);
    }

    private static void flush(StringBuilder words, List<HandbookPart> parts) {
        if (!words.isEmpty()) {
            parts.add(new HandbookPart.Words(words.toString()));
            words.setLength(0);
        }
    }
}
