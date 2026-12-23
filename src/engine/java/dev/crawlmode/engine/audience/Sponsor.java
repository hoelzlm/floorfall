package dev.crawlmode.engine.audience;

import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.LootItem;
import java.util.Set;

public record Sponsor(String id, String brand, int colour, Set<Moment> loves, LootItem extra) {
    public Sponsor {
        loves = Set.copyOf(loves);
    }

    public String topic() {
        return HostLine.ASIDE_TOPICS + "sponsor." + id;
    }
}
