package dev.crawlmode.gametest;

import dev.crawlmode.adapter.ColdLairs;
import dev.crawlmode.cold.ColdBlocks;
import dev.crawlmode.cold.ConveyorBlock;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.cold.BlastFreeze;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.template.TemplateBlocks;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ColdStorageGameTests {
    private static final int LONG = 6000;
    private static final int LOADED_AROUND = 3;
    private static final String CALLING = "internet_darling";
    private static final String IMPROVEMENT = "piano_fund";
    private static final float ROOMY = 1.5F;
    private static final int SEATS = 2;

    private ColdStorageGameTests() {}

    @CrawlGameTest
    static void aConveyorCarriesWhoeverStandsOnIt(GameTestHelper helper) {
        BlockPos.betweenClosed(1, 0, 4, 7, 0, 4).forEach(at ->
                helper.setBlock(at, ColdBlocks.CONVEYOR.get().defaultBlockState().setValue(ConveyorBlock.FACING, Direction.EAST)));
        Mob passenger = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(1, 1, 4));
        helper.succeedWhen(() -> helper.assertTrue(helper.relativeVec(passenger.position()).x > 5, "carried to " + helper.relativeVec(passenger.position())));
    }

    @CrawlGameTest
    static void aSnowmanInATemplateStaysMadeOfBlocks(GameTestHelper helper) {
        BlockPos head = new BlockPos(4, 3, 4);
        BlockPos.betweenClosed(head.below(2), head.below()).forEach(at ->
                TemplateBlocks.write(helper.getLevel(), helper.absolutePos(at), Blocks.SNOW_BLOCK.defaultBlockState()));
        TemplateBlocks.write(helper.getLevel(), helper.absolutePos(head), Blocks.CARVED_PUMPKIN.defaultBlockState());
        helper.assertBlockPresent(Blocks.CARVED_PUMPKIN, head);
        helper.assertEntityNotPresent(EntityTypes.SNOW_GOLEM);
        helper.succeed();
    }

    private static Vec3 heater(Cell cell) {
        FloorTemplate.Marker heater = cell.template().heaters().getFirst();
        return new Vec3(cell.pos().originX() + heater.x() + 0.5, FloorLayout.FLOOR_Y + 1, cell.pos().originZ() + heater.z() + 0.5);
    }

    private static Vec3 spot(ServerPlayer crawler, Cell cell, boolean warm) {
        return IntStream.range(0, FloorTemplate.SIZE * FloorTemplate.SIZE)
                .mapToObj(i -> new Vec3(cell.pos().originX() + i % FloorTemplate.SIZE + 0.5, FloorLayout.FLOOR_Y + 1, cell.pos().originZ() + i / FloorTemplate.SIZE + 0.5))
                .filter(at -> BlastFreeze.isWarm(cell.pos(), cell.template().heaters(), at.x, 1, at.z) == warm)
                .filter(at -> crawler.level().noCollision(EntityDimensions.fixed(ROOMY, 2 * ROOMY).makeBoundingBox(at)))
                .max(Comparator.comparingDouble(at -> warm ? -at.distanceTo(heater(cell)) : at.distanceTo(heater(cell)))).orElseThrow();
    }

    private static void stand(ServerPlayer crawler, Vec3 at) {
        crawler.teleportTo(at.x, at.y, at.z);
        MockCrawlers.arrive(crawler);
        crawler.level().getChunkSource().move(crawler);
    }

    private static void neverFreezes(GameTestHelper helper, int seat) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        FloorLayout layout = Crawls.layout(helper.getLevel().getServer(), FloorSpec.forFloor(7).orElseThrow());
        Cell lair = layout.cells().stream()
                .filter(cell -> cell.area() == layout.areaCount() - SEATS + seat && ColdLairs.cells().contains(cell.pos()))
                .findFirst().orElseThrow();
        helper.assertFalse(lair.template().heaters().isEmpty(), lair.template().name() + " could never freeze");
        Vec3 loading = new Vec3(lair.pos().originX() + 8, FloorLayout.FLOOR_Y + 9, lair.pos().originZ() + 8);
        BlockPos corner = new BlockPos(lair.pos().originX(), FloorLayout.FLOOR_Y, lair.pos().originZ());
        helper.onEachTick(() -> {
            if (crawler.level().dimension().identifier().getPath().equals("floor_7")) {
                crawler.getAbilities().invulnerable = true;
                stand(crawler, loading);
            }
        });
        helper.startSequence().thenExecute(() -> {
            Crawls.call(crawler, CALLING);
            Crawls.call(crawler, IMPROVEMENT);
            Crawls.visitFloor(crawler, 7);
        }).thenWaitUntil(() -> {
            helper.assertTrue(crawler.level().dimension().identifier().getPath().equals("floor_7"), "not there yet");
            helper.assertFalse(crawler.level().getBlockState(corner).isAir(), "not built");
            helper.assertTrue(Awake.at(helper, crawler.level(), corner), "asleep");
            helper.assertTrue(BlastFreeze.ticksUntilNext(lair.pos(), crawler.level().getGameTime()) > BlastFreeze.NOTICE + 10, "too close to a blast");
        }).thenWaitUntil(() -> {
            int left = BlastFreeze.ticksUntilNext(lair.pos(), crawler.level().getGameTime());
            helper.assertTrue(left > 3 && left < 60, "the blast would be " + left + " ticks away");
        }).thenExecute(() -> {
            AABB room = new AABB(corner).expandTowards(FloorTemplate.SIZE - 1, 6, FloorTemplate.SIZE - 1);
            List<GroundMark> warnings = crawler.level().getEntitiesOfClass(GroundMark.class, room, mark ->
                    mark.form() == GroundMark.Form.REFUGE && Math.abs(mark.halfWidth() - BlastFreeze.WARMS_WITHIN) < 0.01);
            helper.assertValueEqual(warnings.size(), 0, "warnings in a Seat");
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theSeatOfTheWalkInNeverFreezes(GameTestHelper helper) {
        neverFreezes(helper, 0);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theSeatOfTheLoadingDockNeverFreezes(GameTestHelper helper) {
        neverFreezes(helper, 1);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theBlastFreezeSparesTheWarmAndFreezesTheRest(GameTestHelper helper) {
        ServerPlayer warm = MockCrawlers.join(helper);
        ServerPlayer cold = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Cell room = Crawls.layout(helper.getLevel().getServer(), FloorSpec.forFloor(7).orElseThrow()).cells().stream()
                .filter(cell -> cell.template().name().equals("cold_sorting_hall") && cell.area() > 0
                        && !ColdLairs.cells().contains(cell.pos())).findFirst().orElseThrow();
        CrawlCreature[] monster = {null};
        Vec3 loading = new Vec3(room.pos().originX() + 8, FloorLayout.FLOOR_Y + 9, room.pos().originZ() + 8);
        helper.startSequence().thenExecute(() -> {
            for (ServerPlayer crawler : new ServerPlayer[] {warm, cold}) {
                crawler.getAbilities().invulnerable = true;
                Crawls.call(crawler, CALLING);
                Crawls.call(crawler, IMPROVEMENT);
                Crawls.visitFloor(crawler, 7);
            }
        }).thenWaitUntil(() -> helper.assertTrue(cold.level().dimension().identifier().getPath().equals("floor_7")
                && warm.level() == cold.level(), "not there yet"))
                .thenExecute(() -> {
                    stand(warm, loading);
                    stand(cold, loading);
                    ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(loading)), LOADED_AROUND)
                            .forEach(chunk -> cold.level().getChunk(chunk.x(), chunk.z()));
                })
                .thenWaitUntil(() -> {
                    BlockPos corner = new BlockPos(room.pos().originX(), FloorLayout.FLOOR_Y, room.pos().originZ());
                    helper.assertFalse(cold.level().getBlockState(corner).isAir(), "not built");
                    helper.assertTrue(Awake.at(helper, cold.level(), corner), "asleep");
                    int left = BlastFreeze.ticksUntilNext(room.pos(), cold.level().getGameTime());
                    helper.assertTrue(left > 3 && left < 60, "the blast is " + left + " ticks away");
                })
                .thenExecute(() -> {
                    cold.level().getEntitiesOfClass(CrawlCreature.class, AABB.ofSize(loading, 40, 40, 40)).forEach(CrawlCreature::discard);
                    Vec3 at = spot(cold, room, false);
                    CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withLevel(cold.level()).withPosition(at);
                    source.getServer().getCommands().performPrefixedCommand(source, "crawl spawn cold_cuts " + Rank.ELITE.key());
                    monster[0] = cold.level().getEntitiesOfClass(CrawlCreature.class, AABB.ofSize(at, 3, 3, 3)).getFirst();
                    CreatureGameTests.onlyAbilities(monster[0]);
                })
                .thenWaitUntil(() -> {
                    for (ServerPlayer crawler : new ServerPlayer[] {warm, cold}) {
                        stand(crawler, spot(crawler, room, crawler == warm));
                        crawler.getAbilities().invulnerable = false;
                        crawler.damageCooldownTime = 0;
                    }
                    monster[0].setTarget(null);
                    helper.assertTrue(monster[0].isInIce(), "the monster is not frozen");
                })
                .thenExecute(() -> {
                    helper.assertTrue(warm.getHealth() > warm.getMaxHealth() - 0.1F, "the cold reached the heater: " + warm.getHealth());
                    helper.assertTrue(cold.getHealth() <= cold.getMaxHealth() * 0.85F, "the cold took only down to " + cold.getHealth());
                    helper.assertTrue(cold.getHealth() >= cold.getMaxHealth() * 0.7F, "the cold took down to " + cold.getHealth());
                }).thenSucceed();
    }
}
