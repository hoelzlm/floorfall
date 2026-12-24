package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.SpellGameTests.arena;
import static dev.crawlmode.gametest.SpellGameTests.assertHurt;
import static dev.crawlmode.gametest.SpellGameTests.cast;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.tide.Tide;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

final class ArcadeWaterGameTests {
    private static final int LONG = 6000;
    private static final int TIME_TO_FLOW = 40;
    private static final int LOADED_AROUND = 4;
    private static final int SHORE = 14;

    private ArcadeWaterGameTests() {}

    private static void swim(FloorArena arena) {
        for (int x = 0; x <= SHORE; x++) {
            for (int z = 0; z <= SHORE; z++) {
                boolean rim = x == 0 || z == 0 || x == SHORE || z == SHORE;
                arena.set(x, 1, z, rim ? Blocks.GLASS : Blocks.WATER);
            }
        }
    }

    private static BlockPos at(Cell cell, int x, int y, int z) {
        return new BlockPos(cell.pos().originX() + x, FloorLayout.FLOOR_Y + y, cell.pos().originZ() + z);
    }

    private static void stirEveryDrop(ServerLevel level, Cell cell) {
        eachBlock(cell, (at, x, y, z) -> {
            BlockState there = level.getBlockState(at);
            if (!there.getFluidState().isEmpty() && !cell.template().isTide(x, y, z)) {
                level.scheduleTick(at, Fluids.WATER, 1);
            }
        });
    }

    private interface Look {
        void at(BlockPos at, int x, int y, int z);
    }

    private static void eachBlock(Cell cell, Look look) {
        FloorTemplate template = cell.template();
        for (int y = -template.depth(); y < template.height(); y++) {
            for (int z = 0; z < FloorTemplate.SIZE; z++) {
                for (int x = 0; x < FloorTemplate.SIZE; x++) {
                    look.at(at(cell, x, y, z), x, y, z);
                }
            }
        }
    }

    private static List<String> spills(ServerLevel level, Cell cell) {
        List<String> found = new ArrayList<>();
        eachBlock(cell, (at, x, y, z) -> {
            boolean planned = cell.template().isWet(x, y, z);
            boolean wet = level.getBlockState(at).is(Blocks.WATER);
            if (wet && !planned) {
                found.add(cell.template().name() + " " + x + " " + y + " " + z);
            }
        });
        return found;
    }

    private static Map<String, Cell> oneOfEach(GameTestHelper helper) {
        Map<String, Cell> cells = new LinkedHashMap<>();
        Crawls.layout(helper.getLevel().getServer(), FloorSpec.forFloor(5).orElseThrow()).cells()
                .forEach(cell -> cells.merge(cell.template().name(), cell, (one, other) -> other.open().size() > one.open().size() ? other : one));
        return cells;
    }

    private static void stand(ServerPlayer crawler, Cell cell) {
        BlockPos middle = at(cell, 8, 9, 8);
        crawler.teleportTo(middle.getX(), middle.getY(), middle.getZ());
        MockCrawlers.arrive(crawler);
        crawler.level().getChunkSource().move(crawler);
        ChunkPos.rangeClosed(ChunkPos.containing(middle), LOADED_AROUND).forEach(chunk -> crawler.level().getChunk(chunk.x(), chunk.z()));
    }

    private static void waitUntilBuilt(GameTestHelper helper, GameTestSequence visit, ServerPlayer crawler, Cell cell) {
        visit.thenExecute(() -> stand(crawler, cell))
                .thenWaitUntil(() -> {
                    helper.assertFalse(crawler.level().getBlockState(at(cell, 0, 0, 0)).isAir(), cell.template().name() + " is not built");
                    helper.assertTrue(crawler.level().isPositionEntityTicking(at(cell, 0, 0, 0)), cell.template().name() + " at " + cell.pos() + " sleeps, crawler at " + crawler.position());
                });
    }

    private static GameTestSequence arrive(GameTestHelper helper, ServerPlayer crawler) {
        crawler.getAbilities().invulnerable = true;
        crawler.getAbilities().flying = true;
        Crawls.apocalypse(helper.getLevel().getServer());
        return helper.startSequence()
                .thenExecute(() -> Crawls.visitFloor(crawler, 5))
                .thenWaitUntil(() -> helper.assertTrue(crawler.level().dimension().identifier().getPath().equals("floor_5"), "not there yet"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void noWaterEverFlowsOutOfItsBasin(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        GameTestSequence visit = arrive(helper, crawler);
        for (Cell cell : oneOfEach(helper).values()) {
            waitUntilBuilt(helper, visit, crawler, cell);
            visit.thenExecute(() -> stirEveryDrop(crawler.level(), cell))
                    .thenIdle(TIME_TO_FLOW)
                    .thenExecute(() -> helper.assertValueEqual(spills(crawler.level(), cell), List.of(), "water where none belongs"));
        }
        visit.thenSucceed();
    }

    private static void assertTide(GameTestHelper helper, ServerLevel level, Cell hall, boolean high) {
        for (FloorTemplate.Marker mark : hall.template().tide()) {
            BlockState there = level.getBlockState(at(hall, mark.x(), mark.y(), mark.z()));
            helper.assertTrue(high ? there.getFluidState().isSource() : there.isAir(), "at " + mark + " is " + there);
        }
        helper.assertValueEqual(spills(level, hall), List.of(), "water where none belongs");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theTideFillsItsHallAndLeavesItDryAgain(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        GameTestSequence visit = arrive(helper, crawler);
        Cell hall = oneOfEach(helper).values().stream().filter(cell -> !cell.template().tide().isEmpty()).findFirst().orElseThrow();
        waitUntilBuilt(helper, visit, crawler, hall);
        visit.thenWaitUntil(() -> helper.assertTrue(height(crawler) == 0, "the water is in"))
                .thenWaitUntil(() -> helper.assertTrue(height(crawler) == Tide.HIGHEST, "the water is out"))
                .thenIdle(2)
                .thenExecute(() -> assertTide(helper, crawler.level(), hall, true))
                .thenIdle(TIME_TO_FLOW)
                .thenExecute(() -> assertTide(helper, crawler.level(), hall, true))
                .thenWaitUntil(() -> helper.assertTrue(height(crawler) == 0, "the water is in"))
                .thenIdle(TIME_TO_FLOW)
                .thenExecute(() -> assertTide(helper, crawler.level(), hall, false))
                .thenSucceed();
    }

    private static int height(ServerPlayer crawler) {
        return Tide.height(crawler.level().getGameTime());
    }

    private static void worksInWater(GameTestHelper helper, String spell, float pitch) {
        FloorArena arena = arena(helper, spell);
        swim(arena);
        arena.look(arena.crawler(), -90, pitch);
        Mob monster = arena.dummy(6.5, 6.5);
        cast(helper, arena).thenWaitUntil(() -> assertHurt(helper, monster)).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aBoltHitsAMonsterInTheWater(GameTestHelper helper) {
        worksInWater(helper, "spite_bolt", 10);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aNovaHurtsMonstersInTheWater(GameTestHelper helper) {
        worksInWater(helper, "cold_reception", 0);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aVortexOpensOverWater(GameTestHelper helper) {
        FloorArena arena = arena(helper, "drain_plug");
        swim(arena);
        Mob aimedAt = arena.monster(6.5, 6.5);
        Mob apart = arena.monster(6.5, 10.5);
        cast(helper, arena).thenWaitUntil(() -> helper.assertTrue(SpellGameTests.distance(aimedAt, apart) < 2, "the monsters are still apart"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aLooseCeilingFallsIntoWater(GameTestHelper helper) {
        worksInWater(helper, "loose_ceiling", 15);
    }
}
