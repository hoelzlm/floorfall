package dev.crawlmode.engine.ranking;

import java.util.List;

public record Ranks(List<Rank> parties, List<Rank> crawlers) {
    public static final Ranks NONE = new Ranks(List.of(), List.of());

    public Ranks {
        parties = List.copyOf(parties);
        crawlers = List.copyOf(crawlers);
    }
}
