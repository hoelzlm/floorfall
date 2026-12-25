package dev.crawlmode.adapter;

import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class SavePointGameTests {
    private static final int LONG = 2000;
    private static final int SETTLED = 40;
    private static final int WRITTEN = 12;

    private SavePointGameTests() {}

    private static int onDisk(ServerPlayer crawler, Item item) {
        return crawler.level().getServer().getPlayerList().loadPlayerData(crawler.nameAndId()).orElseThrow().getListOrEmpty("Inventory")
                .compoundStream()
                .filter(slot -> slot.getStringOr("id", "").equals(item.builtInRegistryHolder().key().identifier().toString()))
                .mapToInt(slot -> slot.getIntOr("count", 0))
                .sum();
    }

    private static Consumer<PlayerEvent.SaveToFile> inTheTickAfterTheSaveOf(ServerPlayer first, Runnable then) {
        boolean[] done = new boolean[1];
        MinecraftServer server = first.level().getServer();
        UUID awaited = first.getUUID();
        Consumer<PlayerEvent.SaveToFile> listener = event -> {
            if (!done[0] && event.getEntity().getUUID().equals(awaited)) {
                done[0] = true;
                server.schedule(new TickTask(server.getTickCount(), then));
            }
        };
        NeoForge.EVENT_BUS.addListener(PlayerEvent.SaveToFile.class, listener);
        return listener;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoRespawnsWhileASavePointRunsIsWrittenAlive(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer first = MockCrawlers.join(helper);
        MockCrawlers.join(helper);
        ServerPlayer dying = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        ServerPlayer[] respawned = new ServerPlayer[1];
        Consumer<?>[] listener = new Consumer<?>[1];
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    Crawls.callOff(server);
                    dying.getInventory().clearContent();
                    Crawls.die(dying);
                    listener[0] = inTheTickAfterTheSaveOf(first, () -> {
                        respawned[0] = MockCrawlers.respawn(dying);
                        respawned[0].getInventory().add(new ItemStack(Items.DIAMOND));
                    });
                })
                .thenIdle(WRITTEN)
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.unregister(listener[0]);
                    helper.assertTrue(respawned[0] != null, "nobody was written");
                    helper.assertValueEqual(onDisk(respawned[0], Items.DIAMOND), 1, "diamonds in the file");
                })
                .thenSucceed();
    }
}
