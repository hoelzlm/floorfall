package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.HostLinePayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

final class HostGameTests {
    private HostGameTests() {}

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void everyLineOfOneMomentReachesTheClient(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        ItemStack box = new ItemStack(
                BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "radiant_loot_box")));
        crawler.setItemInHand(InteractionHand.MAIN_HAND, box);
        crawler.gameMode.useItem(crawler, crawler.level(), box, InteractionHand.MAIN_HAND);
        helper.succeedWhen(() -> {
            var lines = MockCrawlers.received(crawler, HostLinePayload.class);
            helper.assertTrue(lines.stream().anyMatch(line -> line.text().contains("The box simply... pops")), "no line about the lost box");
            helper.assertTrue(lines.stream().anyMatch(line -> line.text().contains("A sympathy box")), "no line about the Achievement");
        });
    }
}
