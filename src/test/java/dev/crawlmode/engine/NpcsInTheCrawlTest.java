package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.npc.Belongings;
import dev.crawlmode.engine.npc.NpcService;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.npc.Tips;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.trade.Offer;
import dev.crawlmode.engine.trade.Shop;
import dev.crawlmode.engine.trade.ShopRules;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NpcsInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID MONSTER = UUID.fromString("00000000-0000-0000-0000-0000000000aa");
    private static final String BODY = " width=0.6 height=1.8 eye=1.5 voice=minecraft:entity.villager.yes\n";
    private static final Npcs NPCS = Npcs.load(new DataFile("npcs.txt", "npc host guide at=safe_room" + BODY
            + "npc shop trader at=safe_room" + BODY + "npc stall trader at=village" + BODY));
    private static final LootItem BREAD = new LootItem(LootItem.Kind.GEAR, "minecraft:bread", 3, Map.of());
    private static final LootItem SWORD = new LootItem(LootItem.Kind.GEAR, "minecraft:iron_sword", 1, Map.of());
    private static final String SHOPS = """
            discount most=50
            coins grunt least=1 most=2
            coins elite least=3 most=5
            coins shaman least=4 most=6
            coins boss least=20 most=30
            coins area-boss least=40 most=60
            """;
    private static final String FIRST_STOCK = "stock shop item=minecraft:bread count=3 price=20 left=2\n";
    private static final String STOCK = FIRST_STOCK + "stock shop item=minecraft:iron_sword price=60 left=1\n";
    private static final String VILLAGE_STOCK = STOCK + "stock stall item=minecraft:bread count=3 price=10 left=1\n";
    private static final String TIPS = "stat-points | Points: {points}.\nloot-box | Box.\nfloors\nalways | Hello.";
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);

    private final FakeClock clock = new FakeClock();

    private static DataFile tipOf(FloorSpec spec) {
        return new DataFile("floor.txt", spec.floor() == 2 ? "always | Deeper." : "");
    }

    private static ShopRules shops() {
        return ShopRules.load(new DataFile("shops.txt", SHOPS), spec -> new DataFile("stock.txt",
                spec.floor() == 1 ? FIRST_STOCK : spec.floor() == 2 ? STOCK : VILLAGE_STOCK), NPCS);
    }

    private CrawlEngine waiting(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), HostLineSource.SILENT, elimination)
                .withProgression(ProgressionRules.load(new StringReader(
                        DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withNpcs(new NpcService(NPCS, Tips.load(new DataFile("tips.txt", TIPS), NpcsInTheCrawlTest::tipOf),
                        shops()));
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        return engine;
    }

    private CrawlEngine crawl(UUID... crawlers) {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, crawlers);
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static List<Effect> talk(CrawlEngine engine, UUID crawler, String npc) {
        return engine.handle(new Event.NpcTalkedTo(crawler, npc, Belongings.NONE));
    }

    private static Shop shop(List<Effect> effects) {
        return effects.stream().filter(Effect.ShowShop.class::isInstance).map(e -> ((Effect.ShowShop) e).shop())
                .reduce((first, last) -> last).orElseThrow();
    }

    private static List<Effect> buy(CrawlEngine engine, UUID crawler, int offer, int coins) {
        return engine.handle(new Event.OfferChosen(crawler, offer, coins, Set.of("shop")));
    }

    private static boolean sold(List<Effect> effects) {
        return effects.stream().anyMatch(Effect.HandGoods.class::isInstance);
    }

    private static void descend(CrawlEngine engine, UUID crawler) {
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        engine.handle(new Event.StairwellUsed(crawler));
    }

    @Test
    void aTraderShowsPricesAndWhatIsLeft() {
        assertEquals(new Shop("shop", List.of(new Offer(BREAD, 20, 2))), shop(talk(crawl(ANA), ANA, "shop")));
    }

    @Test
    void aPurchaseTakesTheCoinsHandsOverTheGoodsAndLowersTheStock() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        assertEquals(List.of(new Effect.TakeCoins(ANA, 20), new Effect.HandGoods(ANA, BREAD),
                new Effect.ShowShop(ANA, new Shop("shop", List.of(new Offer(BREAD, 20, 1))))), buy(engine, ANA, 0, 20));
    }

    @Test
    void tooFewCoinsBuyNothing() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        assertEquals(List.of(new Effect.ShowShop(ANA, new Shop("shop", List.of(new Offer(BREAD, 20, 2))))), buy(engine, ANA, 0, 19));
    }

    @Test
    void aTradeEndsWhenItsTraderIsNotBesideTheCrawler() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        assertEquals(List.of(new Effect.CloseShop(ANA)), engine.handle(new Event.OfferChosen(ANA, 0, 100, Set.of("host"))));
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
    }

    @Test
    void aTradeEndsWithTheStayInTheSafeRoom() {
        CrawlEngine engine = crawl(ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, new DoorPos(1, 0, 64, 0, DoorFacing.NORTH)));
        talk(engine, ANA, "shop");
        assertTrue(engine.handle(new Event.SafeRoomExited(ANA)).contains(new Effect.CloseShop(ANA)));
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
    }

    @Test
    void aTradeEndsWithTheDescent() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        descend(engine, ANA);
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
    }

    @Test
    void whatIsSoldOutCannotBeBought() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        assertTrue(sold(buy(engine, ANA, 0, 100)));
        assertTrue(sold(buy(engine, ANA, 0, 80)));
        assertTrue(!sold(buy(engine, ANA, 0, 60)));
    }

    @Test
    void eachCrawlerHasTheirOwnStock() {
        CrawlEngine engine = crawl(ANA, BEN);
        talk(engine, ANA, "shop");
        buy(engine, ANA, 0, 20);
        assertEquals(2, shop(talk(engine, BEN, "shop")).offers().getFirst().left());
    }

    @Test
    void theNextFloorBringsNewStock() {
        CrawlEngine engine = crawl(ANA);
        talk(engine, ANA, "shop");
        buy(engine, ANA, 0, 20);
        descend(engine, ANA);
        assertEquals(List.of(new Offer(BREAD, 20, 2), new Offer(SWORD, 60, 1)), shop(talk(engine, ANA, "shop")).offers());
    }

    @Test
    void presenceLowersThePriceThatIsShownAndPaid() {
        CrawlEngine engine = crawl(ANA);
        for (int i = 0; i < 10; i++) {
            engine.handle(new Event.BossKilled(ANA, LootTier.RADIANT, 0, 0, List.of()));
        }
        engine.handle(new Event.StatPointsSpent(ANA, "presence", 10));
        assertEquals(18, shop(talk(engine, ANA, "shop")).offers().getFirst().price());
        assertTrue(buy(engine, ANA, 0, 18).contains(new Effect.TakeCoins(ANA, 18)));
    }

    @Test
    void nothingIsSoldWithoutATraderOrFromAPlaceThatDoesNotExist() {
        CrawlEngine engine = crawl(ANA);
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
        talk(engine, ANA, "shop");
        assertEquals(List.of(), buy(engine, ANA, 5, 100));
        assertEquals(List.of(), buy(engine, ANA, -1, 100));
        assertEquals(List.of(new Effect.CloseShop(ANA)), engine.handle(new Event.ShopLeft(ANA)));
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
    }

    @Test
    void npcsServeOnlyThoseWhoStillPlay() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, ANA, BEN);
        assertEquals(List.of(), talk(engine, ANA, "shop"));
        engine.handle(new Event.ApocalypseCommanded());
        talk(engine, ANA, "shop");
        assertTrue(engine.handle(new Event.CrawlerDied(ANA)).contains(new Effect.CloseShop(ANA)));
        assertEquals(List.of(), talk(engine, ANA, "shop"));
        assertEquals(List.of(), buy(engine, ANA, 0, 100));
        assertEquals(List.of(), talk(engine, BEN, "nobody"));
    }

    @Test
    void aFreshCrawlForgetsWhatWasBought() {
        CrawlEngine engine = waiting(SINGLE_PLAYER, ANA, BEN);
        engine.handle(new Event.ApocalypseCommanded());
        talk(engine, BEN, "shop");
        buy(engine, BEN, 0, 20);
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.FreshCrawlChosen(ANA));
        engine.handle(new Event.ApocalypseCommanded());
        assertEquals(2, shop(talk(engine, BEN, "shop")).offers().getFirst().left());
    }

    @Test
    void theGuideAnswersWithWhatFitsTheCrawler() {
        CrawlEngine engine = crawl(ANA, BEN);
        engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()));
        assertEquals(List.of(new Effect.NpcSays(ANA, "host", "Points: 3.")), talk(engine, ANA, "host"));
        assertEquals(List.of(new Effect.NpcSays(BEN, "host", "Box.")),
                engine.handle(new Event.NpcTalkedTo(BEN, "host", new Belongings(0, 1, 0))));
        descend(engine, BEN);
        engine.handle(new Event.StatPointsSpent(BEN, "presence", 3));
        assertEquals(List.of(new Effect.NpcSays(BEN, "host", "Deeper.")), talk(engine, BEN, "host"));
    }

    @Test
    void theGuideTellsAnEarlyArrivalAboutTheirOwnFloor() {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), HostLineSource.SILENT)
                .withNpcs(new NpcService(NPCS, Tips.load(new DataFile("tips.txt",
                        "window-open | {minutes-left}, go.\nalways | {minutes-left}, opens in {minutes-until-window}."), NpcsInTheCrawlTest::tipOf),
                        shops()));
        engine.handle(new Event.CrawlerJoined(ANA));
        engine.handle(new Event.CrawlerJoined(BEN));
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.FloorSkipped(OptionalInt.of(7)));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));

        assertEquals(List.of(new Effect.NpcSays(ANA, "host", "52 minutes, opens in 42 minutes.")), talk(engine, ANA, "host"));
        assertEquals(List.of(new Effect.NpcSays(BEN, "host", "7 minutes, go.")), talk(engine, BEN, "host"));
    }

    @Test
    void aTipJarMultipliesTheCoinsOfAMonsterButNotOfABoss() {
        CrawlEngine engine = crawl(ANA);
        assertEquals(List.of(new Effect.DropCoins(ANA, MONSTER, 3)),
                engine.handle(new Event.MonsterLooted(ANA, MONSTER, Rank.GRUNT.key(), 3)));
        assertEquals(List.of(new Effect.DropCoins(ANA, MONSTER, 20)),
                engine.handle(new Event.MonsterLooted(ANA, MONSTER, Bosses.RANK_KEY, 3)));
    }

    @Test
    void monstersDropCoinsByRankAndFloor() {
        CrawlEngine engine = crawl(ANA);
        assertEquals(List.of(new Effect.DropCoins(ANA, MONSTER, 1)),
                engine.handle(new Event.MonsterLooted(ANA, MONSTER, Rank.GRUNT.key())));
        assertEquals(List.of(new Effect.DropCoins(ANA, MONSTER, 20)),
                engine.handle(new Event.MonsterLooted(ANA, MONSTER, Bosses.RANK_KEY)));
        descend(engine, ANA);
        assertEquals(List.of(new Effect.DropCoins(ANA, MONSTER, 8)),
                engine.handle(new Event.MonsterLooted(ANA, MONSTER, Rank.SHAMAN.key())));
    }

    @Test
    void outsideTheCrawlMonstersDropNoCoins() {
        assertEquals(List.of(), waiting(EliminationConfig.DEFAULT, ANA)
                .handle(new Event.MonsterLooted(ANA, MONSTER, Rank.GRUNT.key())));
    }
}
