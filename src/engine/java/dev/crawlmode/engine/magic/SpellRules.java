package dev.crawlmode.engine.magic;

import dev.crawlmode.engine.content.DataFile;
import java.io.BufferedReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpellRules {
    private static final String RESOURCE = "/data/crawlmode/magic/spells.txt";
    private static final Pattern GROWTH = Pattern.compile("(\\d+(?:\\.\\d+)?)([+-]\\d+(?:\\.\\d+)?)?");
    private static final int SPELL_FIELDS = 7;

    private final Map<String, SpellDef> spells = new LinkedHashMap<>();
    private List<Integer> castsPerRank = List.of();
    private int tomeWorth;
    private OptionalDouble bossShare = OptionalDouble.empty();

    private SpellRules() {}

    public static SpellRules shipped() {
        return load(new StringReader(DataFile.read(RESOURCE).text()));
    }

    public static SpellRules load(Reader reader) {
        SpellRules rules = new SpellRules();
        List<String> lines = new BufferedReader(reader).lines().map(String::strip).toList();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isEmpty() || lines.get(i).startsWith("#")) {
                continue;
            }
            try {
                rules.read(lines.get(i).split("\\s*\\|\\s*", -1));
            } catch (SpellFormatException e) {
                throw new SpellFormatException("line " + (i + 1) + ": " + e.getMessage());
            }
        }
        if (rules.castsPerRank.isEmpty()) {
            throw new SpellFormatException("missing 'ranks'");
        }
        if (rules.bossShare.isEmpty()) {
            throw new SpellFormatException("missing 'bosses'");
        }
        if (rules.tomeWorth == 0) {
            throw new SpellFormatException("missing 'tome'");
        }
        if (rules.spells.isEmpty()) {
            throw new SpellFormatException("needs at least one spell");
        }
        rules.spells.values().forEach(rules::requireSoundAtEveryRank);
        return rules;
    }

    private void read(String[] fields) {
        switch (fields[0]) {
            case "ranks" -> {
                List<Integer> casts = new ArrayList<>();
                for (int i = 1; i < fields.length; i++) {
                    casts.add(atLeastOne(fields[i]));
                }
                castsPerRank = List.copyOf(casts);
            }
            case "tome" -> {
                requireFields(fields, 2);
                tomeWorth = atLeastOne(fields[1]);
            }
            case "bosses" -> {
                requireFields(fields, 2);
                if (!fields[1].matches("0(\\.\\d+)?|1")) {
                    throw new SpellFormatException("bosses must be a share from 0 to 1");
                }
                bossShare = OptionalDouble.of(Double.parseDouble(fields[1]));
            }
            case "spell" -> {
                requireFields(fields, SPELL_FIELDS);
                SpellDef spell = spell(fields);
                if (spells.putIfAbsent(spell.id(), spell) != null) {
                    throw new SpellFormatException("duplicate spell '" + spell.id() + "'");
                }
            }
            default -> throw new SpellFormatException("unknown entry '" + fields[0] + "'");
        }
    }

    private SpellDef spell(String[] fields) {
        if (!fields[1].matches("[a-z0-9_]+")) {
            throw new SpellFormatException("bad spell id '" + fields[1] + "'");
        }
        if (fields[2].isEmpty() || fields[6].isEmpty()) {
            throw new SpellFormatException("a spell needs a name and a text");
        }
        double share = bossShare.orElseThrow(() -> new SpellFormatException("needs a 'bosses' line above the first spell"));
        SpellShape shape = SpellShape.fromKey(fields[3])
                .orElseThrow(() -> new SpellFormatException("unknown shape '" + fields[3] + "'"));
        if (!fields[4].matches("[0-9a-f]{6}")) {
            throw new SpellFormatException("colour must be six hex digits, not '" + fields[4] + "'");
        }
        return new SpellDef(fields[1], fields[2], shape, Integer.parseInt(fields[4], 16), measures(shape, fields[5]),
                share, fields[6]);
    }

    private static Map<Measure, SpellDef.Growth> measures(SpellShape shape, String text) {
        Map<Measure, SpellDef.Growth> measures = new EnumMap<>(Measure.class);
        for (String option : text.split("\\s+")) {
            String[] parts = option.split("=", 2);
            Measure measure = Measure.fromKey(parts[0]).filter(shape.measures()::contains)
                    .orElseThrow(() -> new SpellFormatException("this shape has no '" + parts[0] + "'"));
            Matcher growth = GROWTH.matcher(parts.length == 2 ? parts[1] : "");
            if (!growth.matches()) {
                throw new SpellFormatException(parts[0] + " must be a number, or a number and its growth per rank such as 5+1.5");
            }
            measures.put(measure, new SpellDef.Growth(Double.parseDouble(growth.group(1)),
                    growth.group(2) == null ? 0 : Double.parseDouble(growth.group(2))));
        }
        for (Measure needed : shape.measures()) {
            if (!measures.containsKey(needed)) {
                throw new SpellFormatException("missing '" + needed.key() + "'");
            }
        }
        return measures;
    }

    private void requireSoundAtEveryRank(SpellDef spell) {
        spell.measures().forEach((measure, growth) -> {
            if (growth.at(1) <= 0 || growth.at(maxRank()) <= 0) {
                throw new SpellFormatException(spell.id() + ": " + measure.key() + " must stay above 0 at every rank");
            }
        });
    }

    private static void requireFields(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new SpellFormatException("expected " + expected + " fields");
        }
    }

    private static int atLeastOne(String text) {
        if (!text.matches("[1-9]\\d{0,5}")) {
            throw new SpellFormatException("must be a whole number of at least 1, not '" + text + "'");
        }
        return Integer.parseInt(text);
    }

    public List<SpellDef> spells() {
        return List.copyOf(spells.values());
    }

    public Optional<SpellDef> find(String id) {
        return Optional.ofNullable(spells.get(id));
    }

    public int maxRank() {
        return castsPerRank.size() + 1;
    }

    int castsToLeave(int rank) {
        return rank >= maxRank() ? 0 : castsPerRank.get(rank - 1);
    }

    int tomeWorth() {
        return tomeWorth;
    }
}
