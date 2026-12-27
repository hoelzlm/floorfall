package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.List;
import java.util.Set;

public record Domain(String id, String name, List<String> factions) {
    public static final String KEYWORD = "domain";
    private static final int FEWEST_FACTIONS = 2;
    private static final int MOST_FACTIONS = 3;

    public Domain {
        factions = List.copyOf(factions);
        if (factions.size() < FEWEST_FACTIONS || factions.size() > MOST_FACTIONS || Set.copyOf(factions).size() != factions.size()) {
            throw new DataFormatException(id + ": a Domain has " + FEWEST_FACTIONS + " or " + MOST_FACTIONS + " Factions, each once");
        }
    }

    public static Domain parse(OptionLine line) {
        if (line.tokens().size() < 2) {
            throw new DataFormatException("expected 'domain <id> name=\"...\" factions=<f1>,<f2>[,<f3>]'");
        }
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(Set.of("name", "factions"));
        return new Domain(line.tokens().get(1), options.text("name"), List.of(options.text("factions").split(",", -1)));
    }
}
