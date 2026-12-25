package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.DataFileHostLineSource;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.faction.Factions;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BossHostLinesTest {
    private static final UUID ONE = UUID.randomUUID();
    private static final Bosses BOSSES = Bosses.shipped(Factions.shipped());

    @Test
    void theHostHasSomethingNewToSayAtEveryPhaseOfEveryBoss() {
        CrawlEngine engine = new CrawlEngine(() -> 0, CrawlConfig.DEFAULT, DataFileHostLineSource.shipped(size -> 0));
        engine.handle(new Event.CrawlerJoined(ONE));
        engine.handle(new Event.ApocalypseCommanded());

        for (BossDef boss : BOSSES.all()) {
            List<String> heard = new ArrayList<>();
            for (int phase = 1; phase < boss.phases().size(); phase++) {
                engine.handle(new Event.BossStaged(boss.factionId(), BossMoment.PHASE, phase, Set.of(ONE))).stream()
                        .map(effect -> ((Effect.HostSays) effect).line().text()).forEach(heard::add);
            }
            assertEquals(boss.phases().size() - 1, Set.copyOf(heard).size(), boss.factionId() + " " + heard);
        }
    }
}
