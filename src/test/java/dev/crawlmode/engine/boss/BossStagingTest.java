package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.map.MapCell;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BossStagingTest {
    private static final UUID ONE = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();
    private static final HostLineSource HOST = topic -> Optional.of(new HostLine(topic,
            topic.equals("boss.stairwell") ? "Go {direction}!" : "said"));

    private static CrawlEngine crawl() {
        CrawlEngine engine = new CrawlEngine(() -> 0, CrawlConfig.DEFAULT, HOST);
        engine.handle(new Event.CrawlerJoined(ONE));
        engine.handle(new Event.CrawlerJoined(OTHER));
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    @Test
    void theHostSpeaksToTheCrawlersWhoSeeTheFight() {
        assertEquals(List.of(new Effect.HostSays(ONE, new HostLine("boss.entrance.sour_llamas", "said"))),
                crawl().handle(new Event.BossStaged("sour_llamas", BossMoment.ENTRANCE, Set.of(ONE))));
    }

    @Test
    void aRevealedStairwellIsADirectionAndAPaintedAreaButNoPlace() {
        CrawlEngine engine = crawl();
        Stairwell well = new Stairwell(new CellPos(12, 0), 200, 61, 8);

        List<Effect> effects = engine.handle(new Event.StairwellRevealed(well,
                Map.of(ONE, new MapCell(0, 8), OTHER, new MapCell(200, 300)), 7));

        assertTrue(effects.contains(new Effect.HostSays(ONE, new HostLine("boss.stairwell", "Go east!"))), effects.toString());
        assertTrue(effects.contains(new Effect.HostSays(OTHER, new HostLine("boss.stairwell", "Go north!"))), effects.toString());
        for (UUID crawler : List.of(ONE, OTHER)) {
            assertEquals(1, engine.paintedAreas(crawler).size());
            assertTrue(engine.paintedAreas(crawler).getFirst().contains(200, 8));
        }
        assertFalse(effects.toString().contains("200 61"));
    }
}
