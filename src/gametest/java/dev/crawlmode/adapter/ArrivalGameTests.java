package dev.crawlmode.adapter;

import com.mojang.logging.LogUtils;
import dev.crawlmode.engine.faction.Fallen;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

final class ArrivalGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PARTIES = 5;
    private static final double APART = 112;
    private static final int LONG = 2400;

    private ArrivalGameTests() {}

    private static void command(ServerPlayer crawler, String command) {
        crawler.level().getServer().getCommands().performPrefixedCommand(crawler.createCommandSourceStack(), command);
    }

    private static List<List<ServerPlayer>> parties(GameTestHelper helper) {
        List<List<ServerPlayer>> pairs = IntStream.range(0, PARTIES)
                .mapToObj(party -> List.of(MockCrawlers.join(helper), MockCrawlers.join(helper))).toList();
        for (List<ServerPlayer> pair : pairs) {
            command(pair.getFirst(), "party create Act " + pairs.indexOf(pair));
            command(pair.getFirst(), "party invite " + pair.getLast().getGameProfile().name());
            command(pair.getLast(), "party accept");
        }
        return pairs;
    }

    private static CellPos cellOf(Entity entity) {
        return CellPos.containing(entity.getBlockX(), entity.getBlockZ());
    }

    private static boolean isBuilt(ServerPlayer crawler, CellPos cell) {
        return !crawler.level().getBlockState(new BlockPos(cell.originX(), FloorLayout.FLOOR_Y, cell.originZ())).isAir();
    }

    private static void assertApart(GameTestHelper helper, List<List<ServerPlayer>> parties) {
        List<Vec3> places = parties.stream().map(pair -> pair.getFirst().position()).toList();
        for (List<ServerPlayer> pair : parties) {
            helper.assertTrue(pair.getFirst().distanceTo(pair.getLast()) < 1, "mates arrive together");
        }
        helper.assertValueEqual((int) parties.stream().map(pair -> cellOf(pair.getFirst())).distinct().count(), PARTIES, "rooms with a Party");
        for (int one = 0; one < 3; one++) {
            for (int other = 0; other < one; other++) {
                helper.assertTrue(places.get(one).distanceTo(places.get(other)) >= APART, "the first three stand in different sections");
            }
        }
    }

    private static void assertReady(GameTestHelper helper, List<List<ServerPlayer>> parties) {
        FloorLayout layout = TemplateFloorAdapter.layoutFor(parties.getFirst().getFirst().level()).orElseThrow();
        for (List<ServerPlayer> pair : parties) {
            ServerPlayer crawler = pair.getFirst();
            CellPos middle = cellOf(crawler);
            layout.cells().stream().filter(cell -> Math.abs(cell.pos().x() - middle.x()) <= 1 && Math.abs(cell.pos().z() - middle.z()) <= 1)
                    .forEach(cell -> helper.assertTrue(isBuilt(crawler, cell.pos()), "not built: " + cell.pos()));
            helper.assertTrue(StreamSupport.stream(crawler.level().getAllEntities().spliterator(), false)
                    .filter(entity -> entity.entityTags().stream().anyMatch(tag -> tag.startsWith(Fallen.TAG)))
                    .noneMatch(monster -> cellOf(monster).equals(middle)), "a monster stands where a Party arrives");
        }
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void tenCrawlersInFivePartiesArriveApartOnOneFloorAndTheNext(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<List<ServerPlayer>> parties = parties(helper);
        long before = System.nanoTime();
        Crawls.apocalypse(server);
        LOGGER.info("[Arrivals] ten Crawlers in five Parties on Floor 1: {} ms", (System.nanoTime() - before) / 1_000_000);
        assertApart(helper, parties);
        assertReady(helper, parties);
        Crawls.skipTimer(server, 5);
        long second = System.nanoTime();
        parties.reversed().stream().flatMap(List::stream).forEach(Crawls::useStairwell);
        LOGGER.info("[Arrivals] ten Crawlers in five Parties on Floor 2: {} ms", (System.nanoTime() - second) / 1_000_000);
        assertApart(helper, parties);
        assertReady(helper, parties);
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aLatecomerArrivesInARoomWithoutMonsters(GameTestHelper helper) {
        ServerPlayer first = MockCrawlers.join(helper);
        first.setPermanentlyInvulnerable(true);
        Crawls.apocalypse(helper.getLevel().getServer());
        Vec3 secondPlace = TemplateFloorAdapter.arrivalOn(first.level(), 1);
        first.teleportTo(secondPlace.x, secondPlace.y, secondPlace.z);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isBuilt(first, cellOf(first)), "the room of the second slot"))
                .thenExecute(() -> {
                    ServerPlayer late = MockCrawlers.join(helper);
                    Crawls.visitFloor(late, 1);
                    helper.assertTrue(late.position().distanceTo(secondPlace) < 1, "the latecomer has the second slot");
                    assertReady(helper, List.of(List.of(late, late)));
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aPartyKeepsItsArrivalOverARestart(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer first = MockCrawlers.join(helper);
        ServerPlayer second = MockCrawlers.join(helper);
        command(second, "party create Night Shift");
        Crawls.apocalypse(server);
        List<Vec3> before = Stream.of(first, second).map(Entity::position).toList();
        helper.assertTrue(before.getFirst().distanceTo(before.getLast()) >= APART, "two sections");
        AtomicReference<List<ServerPlayer>> back = new AtomicReference<>();
        Restart.cleanly(server, () -> back.set(Stream.of(second, first)
                .map(crawler -> MockCrawlers.comeBackWhereTheyLeft(helper, crawler)).toList()));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(back.get() != null, "the server is not back"))
                .thenExecute(() -> {
                    helper.assertTrue(back.get().getFirst().position().distanceTo(before.getLast()) < 1, "the Party is back in its section");
                    helper.assertTrue(back.get().getLast().position().distanceTo(before.getFirst()) < 1, "whoever is alone is back in theirs");
                })
                .thenSucceed();
    }
}
