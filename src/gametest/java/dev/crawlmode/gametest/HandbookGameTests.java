package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.HostLinePayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;

final class HandbookGameTests {
    private HandbookGameTests() {}

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, id));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCrawlerArrivesWithOneHandbook(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        helper.assertValueEqual(crawler.getInventory().countItem(item("handbook")), 0, "Handbooks before the Crawl");
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.succeedWhen(() -> helper.assertValueEqual(crawler.getInventory().countItem(item("handbook")), 1, "Handbooks"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theNextCrawlAddsNoSecondHandbook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerPlayer lostIt = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(handbooks(crawler) + handbooks(lostIt), 2, "Handbooks in the first Crawl"))
                .thenExecute(() -> {
                    Crawls.callOff(server);
                    lostIt.getInventory().clearContent();
                    Crawls.apocalypse(server);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(handbooks(lostIt), 1, "Handbooks of who had none"))
                .thenIdle(20)
                .thenExecute(() -> helper.assertValueEqual(handbooks(crawler), 1, "Handbooks of who had one"))
                .thenSucceed();
    }

    private static int handbooks(ServerPlayer crawler) {
        return crawler.getInventory().countItem(item("handbook"));
    }

    @CrawlGameTest
    static void usingItWritesThePages(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack book = new ItemStack(item("handbook"));
        crawler.setItemInHand(InteractionHand.MAIN_HAND, book);
        crawler.gameMode.useItem(crawler, crawler.level(), book, InteractionHand.MAIN_HAND);
        WrittenBookContent content = crawler.getMainHandItem().get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && content.getPages(false).size() > 10, "the Handbook is empty");
        helper.assertTrue(content.getPages(false).getFirst().getString().contains("How to Win"), "no list of contents");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void learningASpellIsAnAchievement(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        ItemStack tome = new ItemStack(item("spite_bolt_tome"));
        crawler.setItemInHand(InteractionHand.MAIN_HAND, tome);
        crawler.gameMode.useItem(crawler, crawler.level(), tome, InteractionHand.MAIN_HAND);
        helper.assertFalse(crawler.getMainHandItem().is(item("copper_loot_box")), "a held button would waste the Loot Box");
        helper.succeedWhen(() -> helper.assertTrue(MockCrawlers.received(crawler, HostLinePayload.class).stream()
                .anyMatch(line -> line.text().contains("break physics")), "the Host kept quiet"));
    }
}
