package dev.crawlmode.adapter;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.stairwell.Motion;
import dev.crawlmode.engine.stairwell.OpeningShow;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import dev.crawlmode.scenery.Scenery;
import dev.crawlmode.scenery.SignalLamp;
import dev.crawlmode.stairwell.StairwellGate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class StairwellGameTests {
    private static final int LONG = 6000;
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;
    private static final double JUMP = 0.42;
    private static final double RUN = 0.28;
    private static final double SNEAK = 0.065;
    private static final double ROOM = 16;

    private StairwellGameTests() {}

    private record Well(Cell cell) {
        static Well first(MinecraftServer server) {
            FloorLayout layout = Crawls.layout(server, FloorSpec.forFloor(1).orElseThrow());
            return new Well(layout.cell(layout.stairwells().getFirst().cell()).orElseThrow());
        }

        BlockPos at(FloorTemplate.Marker marker) {
            return new BlockPos(cell.pos().originX() + marker.x(), FloorLayout.FLOOR_Y + marker.y(), cell.pos().originZ() + marker.z());
        }

        List<BlockPos> gate() {
            return cell.template().sealMarkers().stream().map(this::at).toList();
        }

        Vec3 head(double aside) {
            Side front = cell.template().front();
            double middle = FloorTemplate.SIZE / 2.0;
            return new Vec3(cell.pos().originX() + middle + 6 * front.dx - aside * front.dz, FloorLayout.FLOOR_Y + 1,
                    cell.pos().originZ() + middle + 6 * front.dz + aside * front.dx);
        }

        Vec3 down() {
            Side front = cell.template().front();
            return new Vec3(-front.dx, 0, -front.dz);
        }

        List<StairwellGate> gates(ServerLevel level) {
            return level.getEntitiesOfClass(StairwellGate.class, new AABB(at(cell.template().stairwellMarker().orElseThrow())).inflate(ROOM));
        }
    }

    private static final class Walker {
        private final ServerPlayer crawler;
        private final Vec3 step;
        private final boolean jumps;
        private double fall;

        private Walker(ServerPlayer crawler, Vec3 step, boolean jumps) {
            this.crawler = crawler;
            this.step = step;
            this.jumps = jumps;
        }

        void walk() {
            fall = jumps && crawler.onGround() ? JUMP : (fall - GRAVITY) * DRAG;
            crawler.move(MoverType.PLAYER, step.add(0, fall, 0));
            if (crawler.onGround() && fall < 0) {
                fall = 0;
            }
        }
    }

    private static ServerPlayer join(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setPermanentlyInvulnerable(true);
        return crawler;
    }

    private static boolean isBuilt(ServerLevel level, Well well) {
        return !level.getBlockState(well.at(new FloorTemplate.Marker(0, 0, 0))).isAir();
    }

    private static boolean isShut(ServerLevel level, Well well) {
        return well.gate().stream().allMatch(at -> level.getBlockState(at).is(Blocks.BARRIER));
    }

    private static boolean isFree(ServerLevel level, Well well) {
        return well.gate().stream().allMatch(at -> level.getBlockState(at).isAir());
    }

    private static boolean lampsShow(ServerLevel level, Well well, boolean open) {
        return well.cell().template().openings().stream().map(opening -> level.getBlockState(well.at(opening.at())))
                .filter(state -> state.is(Scenery.SIGNAL_LAMP.get())).allMatch(state -> state.getValue(SignalLamp.OPEN) == open);
    }

    private static void click(ServerPlayer crawler, BlockPos at) {
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aRunnerASneakerAndAJumperGoDownTogetherWithAPetAndAMonsterBehindThem(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<ServerPlayer> crawlers = List.of(join(helper), join(helper), join(helper));
        Crawls.apocalypse(server);
        Well well = Well.first(server);
        ServerPlayer runner = crawlers.getFirst();
        ServerLevel floor = runner.level();
        runner.setItemInHand(InteractionHand.MAIN_HAND, NpcTypes.PET_EGG.toStack());
        runner.gameMode.useItem(runner, floor, runner.getMainHandItem(), InteractionHand.MAIN_HAND);
        for (int i = 0; i < crawlers.size(); i++) {
            Vec3 head = well.head(i - 1);
            crawlers.get(i).teleportTo(head.x, head.y, head.z);
        }
        crawlers.get(1).setPose(Pose.CROUCHING);
        List<Walker> walkers = List.of(new Walker(runner, well.down().scale(RUN), false), new Walker(crawlers.get(1), well.down().scale(SNEAK), false),
                new Walker(crawlers.get(2), well.down().scale(RUN), true));
        AtomicReference<Zombie> chaser = new AtomicReference<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isBuilt(floor, well), "the Stairwell room is not built"))
                .thenExecute(() -> Crawls.skipTimer(server, 9))
                .thenWaitUntil(() -> helper.assertTrue(isFree(floor, well), "the gate is still in the way"))
                .thenExecute(() -> {
                    Vec3 behind = well.head(0).add(well.down().scale(-1.2));
                    chaser.set(EntityTypes.ZOMBIE.spawn(floor, BlockPos.containing(behind), EntitySpawnReason.EVENT));
                    chaser.get().setTarget(runner);
                })
                .thenWaitUntil(() -> {
                    walkers.stream().filter(walker -> walker.crawler.level() == floor).forEach(Walker::walk);
                    for (Walker walker : walkers) {
                        helper.assertTrue(walker.crawler.level().dimension().equals(Floors.key(2)), "still on the stairs at " + walker.crawler.position()
                                + ", from " + well.head(0));
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(StreamSupport.stream(runner.level().getAllEntities().spliterator(), false)
                        .anyMatch(entity -> entity instanceof CrawlPet pet && pet.distanceTo(runner) < ROOM), "the pet stayed behind"))
                .thenExecute(() -> helper.assertTrue(chaser.get().level() == floor, "a monster took the Stairwell"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theGateStopsEveryoneUntilTheDescentWindowAndThenOpensBeforeTheirEyes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = join(helper);
        Crawls.apocalypse(server);
        ServerLevel floor = crawler.level();
        Well well = Well.first(server);
        Vec3 head = well.head(0);
        crawler.teleportTo(head.x, head.y, head.z);
        Walker walker = new Walker(crawler, well.down().scale(RUN), false);
        AtomicReference<Integer> steps = new AtomicReference<>(0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isBuilt(floor, well) && !well.gates(floor).isEmpty(), "no gate yet"))
                .thenWaitUntil(() -> {
                    walker.walk();
                    helper.assertTrue(steps.updateAndGet(taken -> taken + 1) > 120, "still walking");
                })
                .thenExecute(() -> {
                    helper.assertTrue(crawler.level() == floor, "a sealed Stairwell let a Crawler through");
                    helper.assertTrue(crawler.getY() < FloorLayout.FLOOR_Y - 3, "never came down to the gate: " + crawler.position());
                    helper.assertTrue(isShut(floor, well) && lampsShow(floor, well, false), "the Stairwell does not look sealed");
                    helper.assertValueEqual(well.gates(floor).size(), 1, "gates");
                    helper.assertFalse(well.gates(floor).getFirst().isOpen(), "the gate is open too early");
                    helper.assertTrue(well.gates(floor).getFirst().seconds() > 60, "no time on the board");
                    Crawls.skipTimer(server, 9);
                })
                .thenIdle(Motion.TICKS / 4)
                .thenExecute(() -> {
                    helper.assertTrue(well.gates(floor).getFirst().isOpen(), "the gate does not move");
                    helper.assertFalse(isFree(floor, well), "the gate was gone at once");
                })
                .thenIdle(OpeningShow.LASTS)
                .thenExecute(() -> helper.assertTrue(isFree(floor, well) && lampsShow(floor, well, true), "the Stairwell does not look open"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoComesLateOrBackAfterARestartFindsAnOpenGate(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = join(helper);
        Crawls.apocalypse(server);
        Well well = Well.first(server);
        AtomicReference<ServerPlayer> now = new AtomicReference<>(crawler);
        Runnable goThere = () -> {
            Vec3 head = well.head(0);
            now.get().setPermanentlyInvulnerable(true);
            now.get().teleportTo(head.x, head.y, head.z);
        };
        Runnable standsOpen = () -> {
            ServerLevel floor = now.get().level();
            helper.assertTrue(isBuilt(floor, well) && !well.gates(floor).isEmpty(), "no gate yet");
            helper.assertTrue(isFree(floor, well) && lampsShow(floor, well, true), "the Stairwell is not open");
            helper.assertTrue(well.gates(floor).getFirst().openFor(0) > OpeningShow.LASTS, "the gate opens again for a late Crawler");
        };
        helper.startSequence()
                .thenExecute(() -> Crawls.skipTimer(server, 9))
                .thenIdle(5)
                .thenExecute(goThere)
                .thenWaitUntil(standsOpen)
                .thenExecute(() -> {
                    now.set(null);
                    Restart.cleanly(server, () -> now.set(MockCrawlers.comeBackWhereTheyLeft(helper, crawler)));
                })
                .thenWaitUntil(() -> helper.assertTrue(now.get() != null, "not back yet"))
                .thenExecute(goThere)
                .thenWaitUntil(standsOpen)
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void nobodyDigsOrBlastsAStairwellOrASafeRoomFrontAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = join(helper);
        Crawls.apocalypse(server);
        ServerLevel floor = crawler.level();
        Well well = Well.first(server);
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        BlockPos lower = new BlockPos(door.x(), door.y(), door.z());
        List<BlockPos> front = List.of(lower, lower.above(), lower.above(2), new BlockPos(door.sideX(1), door.y() + 1, door.sideZ(1)),
                new BlockPos(door.frontX(), door.y(), door.frontZ()), new BlockPos(door.frontX(), door.y() + 3, door.frontZ()));
        helper.startSequence()
                .thenExecute(() -> crawler.teleportTo(door.frontX() + 0.5, door.y(), door.frontZ() + 0.5))
                .thenWaitUntil(() -> helper.assertTrue(floor.getBlockState(lower).getBlock() instanceof DoorBlock, "no door at " + door))
                .thenExecute(() -> assertUnbreakable(helper, crawler, front))
                .thenExecute(() -> {
                    Vec3 head = well.head(0);
                    crawler.teleportTo(head.x, head.y, head.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(isBuilt(floor, well), "no Stairwell yet"))
                .thenExecute(() -> assertUnbreakable(helper, crawler, well.gate()))
                .thenSucceed();
    }

    private static void assertUnbreakable(GameTestHelper helper, ServerPlayer crawler, List<BlockPos> blocks) {
        ServerLevel level = crawler.level();
        var before = blocks.stream().map(level::getBlockState).toList();
        helper.assertTrue(before.stream().noneMatch(state -> state.isAir()), "nothing built at " + blocks);
        blocks.forEach(crawler.gameMode::destroyBlock);
        Vec3 middle = Vec3.atCenterOf(blocks.getFirst());
        level.explode(null, middle.x, middle.y, middle.z, 6, Level.ExplosionInteraction.TNT);
        helper.assertValueEqual(blocks.stream().map(level::getBlockState).toList(), before, "blocks after digging and a blast");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theDoorOpensBeforeACrawlerStepsThroughBothWays(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = join(helper);
        Crawls.apocalypse(server);
        ServerLevel floor = crawler.level();
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        BlockPos lower = new BlockPos(door.x(), door.y(), door.z());
        helper.startSequence()
                .thenExecute(() -> crawler.teleportTo(door.frontX() + 0.5, door.y(), door.frontZ() + 0.5))
                .thenWaitUntil(() -> helper.assertTrue(floor.getBlockState(lower).getBlock() instanceof DoorBlock, "no door yet"))
                .thenExecute(() -> {
                    click(crawler, lower);
                    click(crawler, lower);
                    helper.assertTrue(crawler.level() == floor, "a hard cut in the middle of a step");
                    helper.assertTrue(floor.getBlockState(lower).getValue(DoorBlock.OPEN), "the door stays shut");
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.level() != floor, "not in the Safe Room"))
                .thenWaitUntil(() -> helper.assertFalse(floor.getBlockState(lower).getValue(DoorBlock.OPEN), "the door stays open"))
                .thenExecute(() -> {
                    BlockPos exit = crawler.blockPosition().relative(crawler.getDirection().getOpposite(), 2);
                    helper.assertTrue(crawler.level().getBlockState(exit).getBlock() instanceof DoorBlock, "the way back is not behind the Crawler");
                    ServerLevel room = crawler.level();
                    click(crawler, exit);
                    helper.assertTrue(crawler.level() == room && room.getBlockState(exit).getValue(DoorBlock.OPEN), "the exit does not open first");
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.level() == floor, "not back on the Floor"))
                .thenExecute(() -> helper.assertValueEqual(crawler.blockPosition(), new BlockPos(door.frontX(), door.y(), door.frontZ()), "where the Crawler comes out"))
                .thenSucceed();
    }
}
