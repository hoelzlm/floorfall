package dev.crawlmode.adapter;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class EndedCrawlGameTests {
    private static final int LONG = 6000;

    private EndedCrawlGameTests() {}

    private static void end(MinecraftServer server) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "crawl end");
    }

    private static void openSafeRoomDoor(ServerPlayer crawler) {
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        BlockPos at = new BlockPos(door.x(), door.y(), door.z());
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void endingACrawlBringsEverybodyToTheOverworldAndTheNextOneStarts(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer fallen = MockCrawlers.join(helper);
        ServerPlayer resting = MockCrawlers.join(helper);
        ServerPlayer walking = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        Crawls.die(fallen);
        openSafeRoomDoor(resting);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(resting.level().dimension().identifier().getPath().startsWith("safe_room_"),
                        "not in the Safe Room"))
                .thenExecute(() -> {
                    end(server);
                    helper.assertValueEqual(walking.level().dimension(), Floors.key(1), "dimension after asking once");
                    end(server);
                    for (ServerPlayer crawler : new ServerPlayer[] {fallen, resting, walking}) {
                        helper.assertValueEqual(crawler.level().dimension(), server.overworld().dimension(), "dimension after the end");
                        helper.assertValueEqual(crawler.gameMode.getGameModeForPlayer(), GameType.SURVIVAL, "game mode");
                    }
                })
                .thenIdle(5)
                .thenExecute(() -> Crawls.apocalypse(server))
                .thenIdle(5)
                .thenExecute(() -> {
                    for (ServerPlayer crawler : new ServerPlayer[] {fallen, resting, walking}) {
                        helper.assertValueEqual(crawler.level().dimension(), Floors.key(1), "dimension in the next Crawl");
                    }
                })
                .thenSucceed();
    }
}
