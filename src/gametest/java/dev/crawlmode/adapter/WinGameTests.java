package dev.crawlmode.adapter;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.feat.Credits;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.CreditsPayload;
import dev.crawlmode.network.HostLinePayload;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;

final class WinGameTests {
    private static final Credits CREDITS = new Credits(2, 1, 57, Optional.of("Jester"), 412, 9, 6, 250_000, 4, 900);

    private WinGameTests() {}

    private static ItemStack cup(ServerPlayer winner) {
        return winner.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.has(DataComponents.LORE)).findFirst()
                .orElse(ItemStack.EMPTY);
    }

    @CrawlGameTest
    static void aWinnerGetsCreditsAnEngravedCupAndFireworks(GameTestHelper helper) {
        ServerPlayer winner = MockCrawlers.join(helper);
        WinAdapter.showWinScreen(helper.getLevel().getServer(), new Effect.ShowWinScreen(winner.getUUID(), CREDITS));

        helper.assertValueEqual(MockCrawlers.received(winner, CreditsPayload.class), List.of(new CreditsPayload(CREDITS)), "credits");
        helper.assertValueEqual(cup(winner).get(DataComponents.LORE).lines().size(), 3, "engraved lines");
        helper.succeedWhen(() -> helper.assertFalse(helper.getLevel().getEntitiesOfClass(FireworkRocketEntity.class,
                winner.getBoundingBox().inflate(20)).isEmpty(), "no fireworks"));
    }

    @CrawlGameTest
    static void theOthersHearWhoWon(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer winner = MockCrawlers.join(helper);
        ServerPlayer other = MockCrawlers.join(helper);
        WinAdapter.tell(server, new Effect.TellOfAWin(winner.getUUID(), List.of(other.getUUID()), new HostLine("win.others", "{crawler} is out!")));

        helper.assertValueEqual(MockCrawlers.received(other, HostLinePayload.class).getLast().text(), winner.getScoreboardName() + " is out!", "line");
        helper.assertTrue(MockCrawlers.received(winner, HostLinePayload.class).stream().noneMatch(line -> line.text().contains("is out!")),
                "the winner hears it too");
        helper.succeed();
    }
}
