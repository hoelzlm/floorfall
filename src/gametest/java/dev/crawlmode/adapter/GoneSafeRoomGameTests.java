package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.MockCrawlers;
import java.io.IOException;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

public final class GoneSafeRoomGameTests {
    private GoneSafeRoomGameTests() {}

    @CrawlGameTest(ownCrawl = true)
    static void whoLeftInASafeRoomThatIsGoneComesBackAtTheSpawn(GameTestHelper helper) throws ReflectiveOperationException {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerLevel room = DynamicLevels.create(server, DynamicLevels.keyOf(CrawlMode.MOD_ID, "safe_room_" + crawler.getUUID()),
                server.getLevel(Floors.key(1)), 0L);
        crawler.teleport(new TeleportTransition(room, new Vec3(4.5, 65, 0.5), Vec3.ZERO, 0f, 0f, TeleportTransition.DO_NOTHING));
        ServerPlayer back = MockCrawlers.rejoin(helper, crawler);
        server.schedule(new TickTask(server.getTickCount(), () -> remove(server, room)));
        BlockPos spawn = server.overworld().getRespawnData().pos();
        helper.assertValueEqual(back.level().dimension(), server.overworld().dimension(), "dimension after coming back");
        helper.assertTrue(back.position().closerThan(Vec3.atBottomCenterOf(spawn), 1), "came back at " + back.position());
        helper.succeed();
    }

    private static void remove(MinecraftServer server, ServerLevel room) {
        try {
            DynamicLevels.remove(server, room);
        } catch (ReflectiveOperationException | IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
