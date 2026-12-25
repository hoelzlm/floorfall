package dev.crawlmode.adapter;

import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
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

    private static void handOver(ServerPlayer from, ServerPlayer to) {
        ItemStack diamond = from.getInventory().removeItem(from.getInventory().findSlotMatchingItem(new ItemStack(Items.DIAMOND)), 1);
        ItemEntity thrown = from.createItemStackToDrop(diamond, false, true);
        thrown.setNoPickUpDelay();
        thrown.playerTouch(to);
    }

    private static void assertGivenOnceOnDisk(GameTestHelper helper, ServerPlayer from, ServerPlayer to) {
        helper.assertValueEqual(to.getInventory().countItem(Items.DIAMOND), 1, "diamonds handed over");
        helper.assertValueEqual(onDisk(from, Items.DIAMOND) + " and " + onDisk(to, Items.DIAMOND), "0 and 1", "diamonds in the files");
    }

    private static void handOverDuringASavePoint(GameTestHelper helper, int giver, int taker) {
        MinecraftServer server = helper.getLevel().getServer();
        List<ServerPlayer> crawlers = List.of(MockCrawlers.join(helper), MockCrawlers.join(helper), MockCrawlers.join(helper));
        ServerPlayer from = crawlers.get(giver);
        ServerPlayer to = crawlers.get(taker);
        Crawls.apocalypse(server);
        Consumer<?>[] listener = new Consumer<?>[1];
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    from.getInventory().add(new ItemStack(Items.DIAMOND));
                    listener[0] = inTheTickAfterTheSaveOf(crawlers.getFirst(), () -> handOver(from, to));
                    Crawls.skipTimer(server, 30);
                })
                .thenIdle(WRITTEN)
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.unregister(listener[0]);
                    assertGivenOnceOnDisk(helper, from, to);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whatIsHandedOnWhileASavePointRunsIsNotDoubled(GameTestHelper helper) {
        handOverDuringASavePoint(helper, 0, 2);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whatIsHandedBackWhileASavePointRunsIsNotLost(GameTestHelper helper) {
        handOverDuringASavePoint(helper, 2, 0);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whatIsHandedOnBetweenSavePointsIsSavedAtOnce(GameTestHelper helper) {
        ServerPlayer from = MockCrawlers.join(helper);
        ServerPlayer to = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    from.getInventory().add(new ItemStack(Items.DIAMOND));
                    handOver(from, to);
                })
                .thenIdle(WRITTEN)
                .thenExecute(() -> assertGivenOnceOnDisk(helper, from, to))
                .thenSucceed();
    }

    private static String crawlOnDisk(MinecraftServer server) {
        try {
            return Files.readString(SaveAdapter.fileOf(server));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whatIsWonWhileASavePointRunsIsNeverInAPocketTheCrawlDoesNotKnowOf(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer first = MockCrawlers.join(helper);
        MockCrawlers.join(helper);
        ServerPlayer winning = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        String[] before = new String[1];
        List<String> tooEarly = new ArrayList<>();
        Consumer<?>[] listeners = new Consumer<?>[2];
        helper.startSequence()
                .thenIdle(SETTLED)
                .thenExecute(() -> {
                    listeners[0] = inTheTickAfterTheSaveOf(first, () -> {
                        before[0] = crawlOnDisk(server);
                        winning.getInventory().add(new ItemStack(Items.DIAMOND));
                        Crawls.skipTimer(server, 25);
                    });
                    Consumer<PlayerEvent.SaveToFile> watch = event -> {
                        if (event.getEntity() == winning && before[0] != null && before[0].equals(crawlOnDisk(server))) {
                            tooEarly.add("the pocket was written before the Crawl");
                        }
                    };
                    listeners[1] = watch;
                    NeoForge.EVENT_BUS.addListener(PlayerEvent.SaveToFile.class, watch);
                    Crawls.skipTimer(server, 30);
                })
                .thenIdle(WRITTEN)
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.unregister(listeners[0]);
                    NeoForge.EVENT_BUS.unregister(listeners[1]);
                    helper.assertValueEqual(tooEarly, List.of(), "written too early");
                    helper.assertValueEqual(onDisk(winning, Items.DIAMOND), 1, "diamonds in the file");
                })
                .thenSucceed();
    }
}
