package dev.crawlmode.gametest;

import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.network.ChooseOfferPayload;
import dev.crawlmode.network.MapDotsPayload;
import dev.crawlmode.network.ShopPayload;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

final class NpcGameTests {
    private static final BlockPos SPOT = new BlockPos(5, 1, 4);
    private static final int REACH = 40;

    private NpcGameTests() {}

    private static CrawlNpc npcBeside(ServerPlayer crawler, String id) {
        CrawlNpc npc = NpcTypes.all().get(id).get().create(crawler.level(), EntitySpawnReason.EVENT);
        npc.snapTo(crawler.position().add(2, 0, 0));
        crawler.level().addFreshEntity(npc);
        return npc;
    }

    private static int coins(ServerPlayer crawler) {
        return crawler.getInventory().countItem(NpcTypes.COIN.get());
    }

    private static ShopPayload shop(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, ShopPayload.class).getLast();
    }

    private static List<CrawlNpc> npcsNear(ServerPlayer crawler) {
        return crawler.level().getEntitiesOfClass(CrawlNpc.class, crawler.getBoundingBox().inflate(REACH));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aPurchaseTakesTheCoinsAndHandsOverTheGoods(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        CrawlNpc trader = npcBeside(crawler, NpcTypes.NPCS.safeRoomTrader().id());
        crawler.getInventory().clearContent();
        crawler.getInventory().add(NpcTypes.COIN.toStack(50));
        crawler.interactOn(trader, InteractionHand.MAIN_HAND, Vec3.ZERO);
        ShopPayload.Line offer = shop(crawler).lines().getFirst();
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new ChooseOfferPayload(0)));
        helper.assertValueEqual(coins(crawler), 50 - offer.price(), "coins after the purchase");
        helper.assertValueEqual(crawler.getInventory().countItem(offer.goods().getItem()), offer.goods().getCount(), "goods bought");
        helper.assertValueEqual(shop(crawler).lines().getFirst().left(), offer.left() - 1, "stock left");
        helper.succeed();
    }

    @CrawlGameTest
    static void nothingACrawlerDoesHurtsAnNpc(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        CrawlNpc guide = npcBeside(crawler, NpcTypes.NPCS.guide().id());
        float health = guide.getHealth();
        crawler.attack(guide);
        guide.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), 100F);
        guide.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 100F);
        helper.assertTrue(guide.isAlive() && guide.getHealth() == health, "the guide was hurt");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void onlyMonstersWithARankDropCoins(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        LivingEntity hatched = helper.spawn(EntityTypes.ZOMBIE, SPOT);
        kill(helper, crawler, hatched);
        helper.assertValueEqual(coinsOnTheGround(helper), 0, "coins of a monster without a Rank");
        LivingEntity shaman = helper.spawn(EntityTypes.ZOMBIE, SPOT);
        shaman.addTag("crawlmode_rank:shaman");
        kill(helper, crawler, shaman);
        helper.assertTrue(coinsOnTheGround(helper) >= 4, "a Shaman dropped " + coinsOnTheGround(helper) + " coins");
        helper.succeed();
    }

    private static void kill(GameTestHelper helper, ServerPlayer crawler, LivingEntity monster) {
        monster.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), Float.MAX_VALUE);
    }

    private static int coinsOnTheGround(GameTestHelper helper) {
        return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(NpcTypes.COIN.get())).mapToInt(stack -> stack.getCount()).sum();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aVillageTraderStandsWhereCrawlersArriveAndIsOnTheirMap(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        var descent = helper.startSequence();
        for (int floor = 1; floor < FloorSpec.ALL.getLast().floor(); floor++) {
            int from = floor;
            descent.thenExecute(() -> Crawls.skipTimer(server, 10)).thenIdle(5)
                    .thenExecute(() -> {
                        Crawls.useStairwell(crawler);
                        helper.assertTrue(crawler.level().dimension().identifier().getPath().equals("floor_" + (from + 1)),
                                "still in " + crawler.level().dimension());
                        Crawls.skipTimer(server, 0);
                    }).thenIdle(5);
        }
        descent.thenWaitUntil(() -> {
            List<String> ids = npcsNear(crawler).stream().map(npc -> npc.traits().id()).toList();
            helper.assertTrue(NpcTypes.NPCS.villageTraders().stream().anyMatch(trader -> ids.contains(trader.id())), "met only " + ids);
            helper.assertTrue(MockCrawlers.received(crawler, MapDotsPayload.class).getLast().dots().stream()
                    .anyMatch(dot -> dot.kind() == DotKind.NPC), "no white dot");
        }).thenSucceed();
    }
}
