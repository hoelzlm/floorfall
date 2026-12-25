package dev.crawlmode.adapter;

import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;

final class RespawnGameTests {
    private static final int LONG = 2000;
    private static final int REMOVED = 25;

    private RespawnGameTests() {}

    private static void assertRespawnsOnTheFirstFloor(GameTestHelper helper, ServerPlayer dead) {
        PlayerList players = helper.getLevel().getServer().getPlayerList();
        dead.connection.handleClientCommand(
                new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        ServerPlayer respawned = players.getPlayer(dead.getUUID());
        boolean alive = respawned.isAlive();
        ResourceKey<Level> dimension = respawned.level().dimension();
        players.remove(respawned);
        helper.assertTrue(respawned != dead && alive, "still dead");
        helper.assertValueEqual(dimension, Floors.key(1), "dimension after the death screen");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoIsOnTheDeathScreenAtTheApocalypseRespawnsOnTheirFloor(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MockCrawlers.join(helper);
        ServerPlayer dead = MockCrawlers.join(helper);
        Crawls.die(dead);
        helper.startSequence()
                .thenIdle(REMOVED)
                .thenExecute(() -> Crawls.apocalypse(server))
                .thenIdle(REMOVED)
                .thenExecute(() -> assertRespawnsOnTheFirstFloor(helper, dead))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoQuitOnTheDeathScreenRespawnsOnTheirFloorToo(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MockCrawlers.join(helper);
        ServerPlayer dead = MockCrawlers.join(helper);
        Crawls.die(dead);
        ServerPlayer[] back = new ServerPlayer[1];
        helper.startSequence()
                .thenIdle(REMOVED)
                .thenExecute(() -> server.getPlayerList().remove(dead))
                .thenIdle(2)
                .thenExecute(() -> Crawls.apocalypse(server))
                .thenExecute(() -> back[0] = MockCrawlers.comeBackWhereTheyLeft(helper, dead))
                .thenIdle(REMOVED)
                .thenExecute(() -> assertRespawnsOnTheFirstFloor(helper, back[0]))
                .thenSucceed();
    }
}
