package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.BossKind;
import dev.crawlmode.engine.boss.SeatState;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.progression.Progression;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.ranking.Standing;
import dev.crawlmode.engine.trade.ShopRules;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AreaBossRewardTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private static ProgressionRules rules() {
        return ProgressionRules.load(new StringReader(DataFile.read("/data/crawlmode/progression/progression.txt").text()));
    }

    private static CrawlEngine crawl() {
        CrawlEngine engine = new CrawlEngine(new FakeClock(), new CrawlConfig(72_000),
                topic -> Optional.of(new HostLine(topic, topic + " {boss} {count} [{bosses}]")))
                .withAchievements(Achievements.shipped());
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static List<String> said(List<Effect> effects) {
        return effects.stream().filter(Effect.HostSays.class::isInstance).map(effect -> ((Effect.HostSays) effect).line().text())
                .toList();
    }

    @Test
    void anAreaBossIsWorthTwiceTheExperience() {
        Progression twoFactionBosses = new Progression(rules());
        twoFactionBosses.begin(CARL);
        twoFactionBosses.bossKilled(CARL, LootTier.GOLD, 1);
        twoFactionBosses.bossKilled(CARL, LootTier.GOLD, 1);
        Progression oneAreaBoss = new Progression(rules());
        oneAreaBoss.begin(CARL);
        oneAreaBoss.bossKilled(CARL, LootTier.GOLD, 1, BossKind.AREA);

        assertEquals(twoFactionBosses.sheet(CARL), oneAreaBoss.sheet(CARL));
    }

    @Test
    void anAreaBossPaysTwiceTheCoins() {
        ShopRules shops = ShopRules.shipped(Npcs.shipped());
        String area = BossKind.AREA.payKey();
        String faction = BossKind.FACTION.payKey();

        assertEquals(2 * shops.coins(faction, 1, bound -> 0), shops.coins(area, 1, bound -> 0));
        assertEquals(2 * shops.coins(faction, 1, bound -> bound - 1), shops.coins(area, 1, bound -> bound - 1));
    }

    @Test
    void anAreaBossCountsAsOneBossAndRanksHigher() {
        assertEquals(Standing.NONE.withBoss().bosses(), Standing.NONE.withAreaBoss().bosses());
        assertTrue(Standing.NONE.withAreaBoss().points() > Standing.NONE.withBoss().points());
    }

    @Test
    void killingAnAreaBossIsAnAchievementOfItsOwn() {
        List<String> said = said(crawl().handle(
                new Event.BossKilled(CARL, LootTier.GOLD, 0, 0, List.of(), Set.of(), BossKind.AREA)));

        assertTrue(said.stream().anyMatch(line -> line.startsWith("An AREA Boss!")), said.toString());
    }

    @Test
    void theHostCountsTheVassalsDownAndOpensTheWay() {
        CrawlEngine engine = crawl();
        engine.handle(new Event.FloorChosen(CARL, 1));

        assertEquals(List.of("boss.seat-left The Foreman 1 [Warlord]"),
                said(engine.handle(new Event.VassalFell(1, new SeatState("The Foreman", List.of("Warlord"))))));
        assertEquals(List.of("boss.seat-open The Foreman 0 []"),
                said(engine.handle(new Event.VassalFell(1, new SeatState("The Foreman", List.of())))));
        assertEquals(List.of(), engine.handle(new Event.VassalFell(2, new SeatState("The Foreman", List.of()))));
    }

    @Test
    void theHostNamesWhoStillHoldsASeatShut() {
        assertEquals(List.of("boss.seat-shut The Foreman 2 [Warlord, Colossus]"), said(crawl()
                .handle(new Event.SeatGateApproached(CARL, new SeatState("The Foreman", List.of("Warlord", "Colossus"))))));
    }
}
