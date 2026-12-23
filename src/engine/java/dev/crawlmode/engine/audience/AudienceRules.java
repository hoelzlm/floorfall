package dev.crawlmode.engine.audience;

import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class AudienceRules {
    private static final String MOMENT = "moment";
    private static final String ON_FLOOR = "on-floor";
    private static final Map<String, Integer> SETTINGS = Map.of("start", 1, "low-health", 1, "multi-kill", 2,
            "repeat", 2, "boredom", 2, "rising", 1, "chatter", 2, "crate", 4);
    private static final Set<String> SHARES = Set.of("low-health 1", "repeat 1", "boredom 2");
    private static final int COLOUR_DIGITS = 6;

    private final Map<String, double[]> numbers = new HashMap<>();
    private final List<Milestone> milestones = new ArrayList<>();
    private final List<Sponsor> sponsors = new ArrayList<>();

    private AudienceRules() {}

    public static AudienceRules load(Reader reader) {
        AudienceRules rules = new AudienceRules();
        try (BufferedReader in = new BufferedReader(reader)) {
            String raw;
            int number = 0;
            while ((raw = in.readLine()) != null) {
                number++;
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                try {
                    rules.parse(line.split("\\s*\\|\\s*", -1));
                } catch (AudienceFormatException e) {
                    throw new AudienceFormatException("line " + number + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        rules.requireAll();
        return rules;
    }

    private void requireAll() {
        Stream<String> required = Stream.of(SETTINGS.keySet().stream(),
                Stream.of(Moment.values()).map(moment -> entry(MOMENT, moment.key())),
                FloorSpec.ALL.stream().map(spec -> entry(ON_FLOOR, String.valueOf(spec.floor())))).flatMap(keys -> keys);
        required.filter(key -> !numbers.containsKey(key)).sorted().findFirst().ifPresent(key -> {
            throw new AudienceFormatException("missing '" + key + "'");
        });
        if (milestones.isEmpty() || sponsors.isEmpty()) {
            throw new AudienceFormatException("needs at least one milestone and one sponsor");
        }
    }

    private void parse(String[] fields) {
        String key = fields[0];
        switch (key) {
            case MOMENT -> {
                expect(fields, 3);
                momentOf(fields[1]);
                put(entry(key, fields[1]), number(fields[2]));
            }
            case ON_FLOOR -> {
                expect(fields, 3);
                if (FloorSpec.ALL.stream().noneMatch(spec -> String.valueOf(spec.floor()).equals(fields[1]))) {
                    throw new AudienceFormatException("unknown Floor '" + fields[1] + "'");
                }
                put(entry(key, fields[1]), number(fields[2]));
            }
            case "milestone" -> addMilestone(fields);
            case "sponsor" -> addSponsor(fields);
            default -> addSetting(key, fields);
        }
    }

    private void addSetting(String key, String[] fields) {
        if (!SETTINGS.containsKey(key)) {
            throw new AudienceFormatException("unknown key '" + key + "'");
        }
        expect(fields, SETTINGS.get(key) + 1);
        double[] values = new double[fields.length - 1];
        for (int i = 1; i < fields.length; i++) {
            values[i - 1] = number(fields[i]);
            if (SHARES.contains(key + " " + i) && values[i - 1] >= 1) {
                throw new AudienceFormatException("must be a share below 1, not " + fields[i]);
            }
        }
        if (key.equals("crate") && (values[0] > values[1] || values[2] > values[3])) {
            throw new AudienceFormatException("the least is more than the most");
        }
        put(key, values);
    }

    private void addMilestone(String[] fields) {
        expect(fields, 3);
        long viewers = (long) number(fields[1]);
        if (!milestones.isEmpty() && viewers <= milestones.getLast().viewers()) {
            throw new AudienceFormatException("milestones must rise");
        }
        milestones.add(new Milestone(viewers, Stream.of(LootTier.values()).filter(tier -> tier.key().equals(fields[2]))
                .findFirst().orElseThrow(() -> new AudienceFormatException("unknown tier '" + fields[2] + "'"))));
    }

    private void addSponsor(String[] fields) {
        expect(fields, 7);
        if (fields[1].isEmpty() || fields[2].isEmpty()) {
            throw new AudienceFormatException("a sponsor needs an id and a brand");
        }
        if (sponsors.stream().anyMatch(known -> known.id().equals(fields[1]))) {
            throw new AudienceFormatException("'" + fields[1] + "' is already set");
        }
        if (!fields[3].matches("[0-9A-Fa-f]{" + COLOUR_DIGITS + "}")) {
            throw new AudienceFormatException("colour must be six hex digits, not '" + fields[3] + "'");
        }
        Set<Moment> loves = EnumSet.noneOf(Moment.class);
        for (String moment : fields[4].split("\\s+")) {
            loves.add(momentOf(moment));
        }
        double count = number(fields[6]);
        if (count != Math.rint(count)) {
            throw new AudienceFormatException("count must be a whole number");
        }
        sponsors.add(new Sponsor(fields[1], fields[2], Integer.parseInt(fields[3], 16), loves,
                new LootItem(LootItem.Kind.GEAR, fields[5], (int) count, Map.of())));
    }

    private static Moment momentOf(String key) {
        return Moment.fromKey(key).orElseThrow(() -> new AudienceFormatException("unknown moment '" + key + "'"));
    }

    private static void expect(String[] fields, int count) {
        if (fields.length != count) {
            throw new AudienceFormatException("expected " + count + " fields");
        }
    }

    private static double number(String text) {
        if (!text.matches("\\d+(\\.\\d+)?") || Double.parseDouble(text) == 0) {
            throw new AudienceFormatException("not a number above 0: '" + text + "'");
        }
        return Double.parseDouble(text);
    }

    private void put(String entry, double... values) {
        if (numbers.putIfAbsent(entry, values) != null) {
            throw new AudienceFormatException("'" + entry + "' is already set");
        }
    }

    private static String entry(String key, String name) {
        return key + " " + name;
    }

    private double value(String entry, int index) {
        return numbers.get(entry)[index];
    }

    public List<Sponsor> sponsors() {
        return List.copyOf(sponsors);
    }

    public List<Milestone> milestones() {
        return List.copyOf(milestones);
    }

    double start() {
        return value("start", 0);
    }

    double worth(Moment moment, int floor) {
        int known = Math.min(floor, FloorSpec.ALL.getLast().floor());
        return value(entry(MOMENT, moment.key()), 0) * value(entry(ON_FLOOR, String.valueOf(known)), 0);
    }

    double lowHealth() {
        return value("low-health", 0);
    }

    int multiKillSize() {
        return (int) value("multi-kill", 0);
    }

    double multiKillSeconds() {
        return value("multi-kill", 1);
    }

    double repeatShare() {
        return value("repeat", 0);
    }

    double repeatForgottenSeconds() {
        return value("repeat", 1);
    }

    double boredAfterSeconds() {
        return value("boredom", 0);
    }

    double lostPerMinute() {
        return value("boredom", 1);
    }

    double risingSeconds() {
        return value("rising", 0);
    }

    double chatterGapSeconds() {
        return value("chatter", 0);
    }

    double silenceAfterOthersSeconds() {
        return value("chatter", 1);
    }

    CrateLanding crateLanding() {
        return new CrateLanding((int) value("crate", 0), (int) value("crate", 1), (int) value("crate", 2),
                (int) value("crate", 3));
    }
}
