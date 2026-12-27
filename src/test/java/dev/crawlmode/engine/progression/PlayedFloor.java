package dev.crawlmode.engine.progression;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.boss.BossKind;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.floorgen.Cell;
import java.util.Comparator;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

record PlayedFloor(FactionAreas areas, Optional<Domain> beaten) {
    private static final Bosses BOSSES = Bosses.shipped(Factions.shipped());
    private static final int BOSSES_WITHOUT_DOMAINS = 2;

    static PlayedFloor of(FactionAreas areas) {
        return new PlayedFloor(areas, areas.domains().stream()
                .max(Comparator.comparingInt((Domain domain) -> domain.factions().size())
                        .thenComparing(Comparator.comparingInt((Domain domain) -> areas.domains().indexOf(domain)).reversed())));
    }

    boolean clears(Cell cell) {
        return beaten.map(domain -> areas.domainOf(cell.area()).map(domain::equals)
                .orElseGet(() -> areas.factionOf(cell.area()).map(faction -> domain.factions().contains(faction.id())).orElse(false)))
                .orElse(true);
    }

    void killBosses(Progression progression, UUID crawler, int floor) {
        if (beaten.isEmpty()) {
            for (int boss = 0; boss < BOSSES_WITHOUT_DOMAINS; boss++) {
                progression.bossKilled(crawler, LootTier.GOLD, floor);
            }
            return;
        }
        beaten.get().factions().forEach(faction -> progression.bossKilled(crawler, BOSSES.of(faction).tier(), floor));
        progression.bossKilled(crawler, BOSSES.of(beaten.get().id()).tier(), floor, BossKind.AREA);
    }

    int bossExperience(ProgressionRules rules, int floor) {
        Domain domain = beaten.orElseThrow();
        return rules.bossAward(BOSSES.of(domain.id()).tier(), floor, BossKind.AREA)
                + domain.factions().stream().mapToInt(faction -> rules.bossAward(BOSSES.of(faction).tier(), floor, BossKind.FACTION)).sum();
    }

    static Set<LootTier> factionBossTiers(int floor) {
        return Factions.shipped().forFloor(floor).stream().map(faction -> BOSSES.of(faction.id()).tier()).collect(Collectors.toSet());
    }

    void killSome(Progression progression, UUID crawler, int floor, int bosses) {
        for (int boss = 0; boss < bosses; boss++) {
            LootTier tier = beaten.isEmpty() ? LootTier.GOLD : BOSSES.of(beaten.get().factions().get(boss)).tier();
            progression.bossKilled(crawler, tier, floor);
        }
    }
}
