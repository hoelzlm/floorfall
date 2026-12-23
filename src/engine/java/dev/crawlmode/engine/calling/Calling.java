package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.progression.Stat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Calling(String id, String name, int colour, Deed deed, int typicalCount, String because,
        Map<Stat, Integer> stats, Gift gift, Passive passive, String text) {
    static final String COUNT_PLACEHOLDER = "{count}";

    public Calling {
        stats = Collections.unmodifiableMap(new LinkedHashMap<>(stats));
    }

    double fit(Footage footage) {
        return (double) footage.count(deed) / typicalCount;
    }

    String reason(Footage footage) {
        return because.replace(COUNT_PLACEHOLDER, CountWords.of(footage.count(deed)));
    }
}
