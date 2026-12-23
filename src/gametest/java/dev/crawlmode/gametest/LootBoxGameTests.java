package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

final class LootBoxGameTests {
    private LootBoxGameTests() {}

    @CrawlGameTest
    static void boxUsedOutsideASafeRoomIsConsumed(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack box = new ItemStack(
                BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "radiant_loot_box")), 2);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, box);
        crawler.gameMode.useItem(crawler, crawler.level(), box, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(crawler.getMainHandItem().getCount(), 1, "Loot Boxes left");
        helper.succeed();
    }
}
