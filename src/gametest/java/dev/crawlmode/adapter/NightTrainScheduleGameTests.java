package dev.crawlmode.adapter;

import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.train.TrainLine;
import dev.crawlmode.engine.train.TrainLines;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.train.Trains;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;

final class NightTrainScheduleGameTests {
    private static final int FLOOR = 4;
    private static final int LONGEST_WAIT = 2 * 1600 + 200;

    private NightTrainScheduleGameTests() {}

    private static boolean isShut(TrainLine line) {
        int middle = FloorTemplate.SIZE / 2;
        return line.cells().stream().anyMatch(cell -> BossAdapter.isClosedGateBlock(FLOOR, cell.originX() + middle,
                FloorLayout.FLOOR_Y + 1, cell.originZ() + middle));
    }

    private static void waitAt(GameTestHelper helper, ServerLevel level, TrainLine line) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setGameMode(GameType.CREATIVE);
        crawler.teleportTo(level, line.at(line.length() / 2).x(), FloorLayout.FLOOR_Y + 1, line.at(line.length() / 2).z(), Set.of(), 0, 0, false);
        MockCrawlers.arrive(crawler);
    }

    @CrawlGameTest(maxTicks = LONGEST_WAIT, ownCrawl = true)
    static void trainsRunOnFreeLinesAndNoneAgainstAClosedGate(GameTestHelper helper) {
        Crawls.apocalypse(helper.getLevel().getServer());
        ServerLevel level = helper.getLevel().getServer().getLevel(Floors.key(FLOOR));
        FloorLayout layout = TemplateFloorAdapter.layoutFor(level).orElseThrow();
        List<TrainLine> lines = TrainLines.through(layout.cells(), BossAdapter.bossCells(FLOOR));
        List<TrainLine> shut = lines.stream().filter(NightTrainScheduleGameTests::isShut).toList();
        TrainLine free = lines.stream().filter(line -> !isShut(line)).findFirst().orElseThrow();
        shut.forEach(line -> waitAt(helper, level, line));
        waitAt(helper, level, free);
        helper.onEachTick(() -> level.getEntities(Trains.NIGHT_TRAIN.get(), train -> true).stream().map(Entity::position)
                .forEach(at -> helper.assertTrue(shut.stream().noneMatch(line -> line.isOnTrack(at.x, at.z)), "a train ran into a closed gate")));
        helper.succeedWhen(() -> helper.assertTrue(level.getEntities(Trains.NIGHT_TRAIN.get(), train -> true).stream()
                .anyMatch(train -> free.isOnTrack(train.getX(), train.getZ())), "no train on the free line yet"));
    }
}
