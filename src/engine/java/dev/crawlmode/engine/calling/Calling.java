package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.progression.Stat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Calling(String id, String name, int colour, Deed deed, int typicalCount, String because,
        Map<Stat, Integer> stats, Gift gift, Passive passive, String text, List<Improvement> improvements) {
    static final String COUNT_PLACEHOLDER = "{count}";

    public Calling {
        stats = Collections.unmodifiableMap(new LinkedHashMap<>(stats));
        improvements = List.copyOf(improvements);
    }

    public Optional<Improvement> improvement(String id) {
        return improvements.stream().filter(improvement -> improvement.id().equals(id)).findFirst();
    }

    double fit(Footage footage) {
        return (double) footage.count(deed) / typicalCount;
    }

    String reason(Footage footage) {
        return because.replace(COUNT_PLACEHOLDER, CountWords.of(footage.count(deed)));
    }
}
