package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.handbook.HandbookPage;
import dev.crawlmode.engine.handbook.HandbookPart;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HandbookInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final List<HandbookPage> PAGES =
            List.of(new HandbookPage("A", List.of(List.of(new HandbookPart.Words("b")))));

    private final CrawlEngine engine = new CrawlEngine(new FakeClock(), new CrawlConfig(72_000), HostLineSource.SILENT,
            new EliminationConfig(EliminationConfig.Mode.PERMANENT, true)).withHandbook(PAGES);

    private List<Effect> arrive(UUID crawler) {
        return engine.handle(new Event.CrawlerArrived(crawler));
    }

    private void startTheCrawl() {
        engine.handle(new Event.CrawlerJoined(ANA));
        engine.handle(new Event.ApocalypseCommanded());
    }

    @Test
    void arrivingOnTheFirstFloorGivesTheHandbookOnce() {
        startTheCrawl();

        assertEquals(List.of(new Effect.GiveHandbook(ANA)), arrive(ANA));
        assertEquals(List.of(), arrive(ANA));
    }

    @Test
    void travellingBeforeTheCrawlGivesNone() {
        engine.handle(new Event.CrawlerJoined(ANA));

        assertEquals(List.of(), arrive(ANA));
    }

    @Test
    void aLateArrivalGetsOneToo() {
        startTheCrawl();
        engine.handle(new Event.CrawlerJoined(BEN));

        assertEquals(List.of(new Effect.GiveHandbook(BEN)), arrive(BEN));
    }

    @Test
    void aFreshCrawlGivesANewOne() {
        startTheCrawl();
        arrive(ANA);
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.FreshCrawlChosen(ANA));
        engine.handle(new Event.ApocalypseCommanded());

        assertEquals(List.of(new Effect.GiveHandbook(ANA)), arrive(ANA));
    }

    @Test
    void openingItShowsThePagesOfThisCrawl() {
        assertEquals(List.of(new Effect.ShowHandbook(ANA, PAGES)), engine.handle(new Event.HandbookOpened(ANA)));
    }
}
