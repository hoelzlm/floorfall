package dev.crawlmode.adapter;

import dev.crawlmode.ending.Hollow;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.ending.Endings;
import dev.crawlmode.engine.ending.Scene;
import dev.crawlmode.engine.ending.Show;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.EndingPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class EndingGameTests {
    private static final int LONG = 6000;
    private static final int AROUND = 12;
    private static final int A_MINUTE = (int) Endings.CRUMBLING_TICKS;
    private static final int GRACE = 5;
    private static final int LAMPS_AND_DOORS = 200;

    private EndingGameTests() {}

    private record Surroundings(ServerLevel level, BlockPos middle, Map<BlockPos, BlockState> blocks, Map<Entity, Vec3> things) {
        static Surroundings of(ServerPlayer crawler) {
            Map<BlockPos, BlockState> blocks = new HashMap<>();
            BlockPos middle = crawler.blockPosition();
            for (BlockPos at : area(middle)) {
                blocks.put(at.immutable(), crawler.level().getBlockState(at));
            }
            return new Surroundings(crawler.level(), middle, blocks, thingsIn(crawler.level(), middle));
        }

        private static Iterable<BlockPos> area(BlockPos middle) {
            return BlockPos.betweenClosed(middle.offset(-AROUND, -AROUND / 2, -AROUND), middle.offset(AROUND, AROUND / 2, AROUND));
        }

        private static Map<Entity, Vec3> thingsIn(ServerLevel level, BlockPos middle) {
            return level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(AROUND), thing -> thing instanceof ArmorStand || thing instanceof ItemEntity)
                    .stream().collect(Collectors.toMap(thing -> thing, Entity::position));
        }

        void assertUntouched(GameTestHelper helper) {
            blocks.forEach((at, state) -> helper.assertTrue(level.getBlockState(at) == state,
                    at + " was " + state + " and is " + level.getBlockState(at)));
            helper.assertValueEqual(thingsIn(level, middle), things, "the things that lie and stand around");
        }
    }

    private static List<Show> shows(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, EndingPayload.class).stream().map(EndingPayload::show).toList();
    }

    private static Set<Scene> scenes(ServerPlayer crawler) {
        return shows(crawler).stream().map(Show::scene).collect(Collectors.toSet());
    }

    private static boolean isInTheOverworld(ServerPlayer crawler) {
        return crawler.level().dimension() == Level.OVERWORLD;
    }

    private static void assertUnhurt(GameTestHelper helper, ServerPlayer crawler) {
        helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health");
    }

    private static void openSafeRoomDoor(ServerPlayer crawler) {
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        BlockPos at = new BlockPos(door.x(), door.y(), door.z());
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theUpheavalLeavesTheOverworldAsItWas(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        BlockPos chest = new BlockPos(4, 1, 4);
        helper.setBlock(chest, Blocks.CHEST);
        helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(3, new ItemStack(Items.DIAMOND, 7));
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.SAND);
        helper.setBlock(new BlockPos(6, 1, 4), Blocks.TORCH);
        AtomicReference<Surroundings> before = new AtomicReference<>();
        helper.startSequence()
                .thenIdle(GRACE)
                .thenExecute(() -> before.set(Surroundings.of(crawler)))
                .thenExecute(() -> Crawls.callTheApocalypse(helper.getLevel().getServer()))
                .thenExecuteFor((int) Endings.SHORT_UPHEAVAL_TICKS, () -> before.get().assertUntouched(helper))
                .thenWaitUntil(() -> helper.assertFalse(isInTheOverworld(crawler), "still in the overworld"))
                .thenExecute(() -> before.get().assertUntouched(helper))
                .thenExecute(() -> helper.assertValueEqual(helper.getBlockEntity(chest, ChestBlockEntity.class).getItem(3).getCount(), 7, "diamonds"))
                .thenExecute(() -> helper.assertTrue(scenes(crawler).contains(Scene.UPHEAVAL), "saw " + scenes(crawler)))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theDungeonPullsNobodyInBeforeTheUpheavalIsOver(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        List<Long> tookOff = new ArrayList<>();
        helper.startSequence()
                .thenExecute(() -> Crawls.callTheApocalypse(helper.getLevel().getServer()))
                .thenExecute(() -> tookOff.add(helper.getTick()))
                .thenExecuteFor((int) Endings.SHORT_UPHEAVAL_TICKS - GRACE, () -> {
                    helper.assertTrue(isInTheOverworld(crawler), "pulled in after " + (helper.getTick() - tookOff.getFirst()) + " ticks");
                    assertUnhurt(helper, crawler);
                })
                .thenWaitUntil(() -> helper.assertFalse(isInTheOverworld(crawler), "still in the overworld"))
                .thenExecute(() -> helper.assertTrue(helper.getTick() - tookOff.getFirst() <= Endings.SHORT_UPHEAVAL_TICKS + GRACE,
                        "pulled in only after " + (helper.getTick() - tookOff.getFirst()) + " ticks"))
                .thenExecute(() -> assertUnhurt(helper, crawler))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whoeverJoinsInTheMiddleOfTheUpheavalSeesTheRestOfIt(GameTestHelper helper) {
        MockCrawlers.join(helper);
        AtomicReference<ServerPlayer> late = new AtomicReference<>();
        helper.startSequence()
                .thenExecute(() -> Crawls.callTheApocalypse(helper.getLevel().getServer()))
                .thenIdle(60)
                .thenExecute(() -> late.set(MockCrawlers.join(helper)))
                .thenIdle(GRACE)
                .thenExecute(() -> {
                    Show first = shows(late.get()).getFirst();
                    helper.assertValueEqual(first.scene(), Scene.UPHEAVAL, "scene");
                    helper.assertTrue(Math.abs(first.ticksLeft() - (Endings.SHORT_UPHEAVAL_TICKS - 60)) <= GRACE, first.ticksLeft() + " ticks left");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theFloorStandsAndHoldsEverybodyUntilTheTimerIsUp(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        crawler.setPermanentlyInvulnerable(true);
        AtomicReference<Surroundings> before = new AtomicReference<>();
        List<Long> began = new ArrayList<>();
        helper.startSequence()
                .thenIdle(GRACE)
                .thenExecute(() -> {
                    Crawls.skipTimer(server, 1);
                    began.add(helper.getTick());
                })
                .thenIdle(LAMPS_AND_DOORS)
                .thenExecute(() -> before.set(Surroundings.of(crawler)))
                .thenExecuteFor(A_MINUTE - LAMPS_AND_DOORS - GRACE, () -> {
                    helper.assertFalse(crawler.isSpectator(), "out after " + (helper.getTick() - began.getFirst()) + " ticks");
                    helper.assertTrue(crawler.getY() > FloorLayout.FLOOR_Y, "fell to " + crawler.getY());
                    if (helper.getTick() % 20 == 0) {
                        before.get().assertUntouched(helper);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.isSpectator(), "still in the Crawl"))
                .thenExecute(() -> helper.assertTrue(helper.getTick() - began.getFirst() <= A_MINUTE + GRACE, "out too late"))
                .thenExecute(() -> before.get().assertUntouched(helper))
                .thenExecute(() -> helper.assertTrue(scenes(crawler).containsAll(Set.of(Scene.CRUMBLING, Scene.FALL)), "saw " + scenes(crawler)))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aStairwellStillTakesACrawlerDownInTheLastSecondAndNothingShakesBelow(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerPlayer other = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        crawler.setPermanentlyInvulnerable(true);
        other.setPermanentlyInvulnerable(true);
        helper.startSequence()
                .thenExecute(() -> Crawls.skipTimer(server, 1))
                .thenIdle(A_MINUTE - 15)
                .thenExecute(() -> Crawls.useStairwell(crawler))
                .thenExecute(() -> helper.assertTrue(crawler.level() == server.getLevel(Floors.key(2)), "not on Floor 2"))
                .thenWaitUntil(() -> helper.assertTrue(other.isSpectator(), "the Floor still stands"))
                .thenIdle(GRACE)
                .thenExecute(() -> {
                    helper.assertFalse(crawler.isSpectator(), "out although they went down");
                    helper.assertValueEqual(shows(crawler).getLast(), Show.QUIET, "the last thing shown");
                    helper.assertFalse(scenes(crawler).contains(Scene.FALL), "saw the Floor fall from below");
                    helper.assertTrue(scenes(other).contains(Scene.FALL), "did not see the Floor fall");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aSafeRoomHearsNoMoreThanADistantRumble(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        crawler.setPermanentlyInvulnerable(true);
        AtomicReference<Surroundings> before = new AtomicReference<>();
        helper.startSequence()
                .thenExecute(() -> openSafeRoomDoor(crawler))
                .thenWaitUntil(() -> helper.assertTrue(crawler.level().dimension().identifier().getPath().startsWith("safe_room_"), "not in the Safe Room"))
                .thenExecute(() -> Crawls.skipTimer(server, 1))
                .thenIdle(LAMPS_AND_DOORS)
                .thenExecute(() -> before.set(Surroundings.of(crawler)))
                .thenIdle(A_MINUTE - LAMPS_AND_DOORS - 2 * GRACE)
                .thenExecute(() -> before.get().assertUntouched(helper))
                .thenIdle(4 * GRACE)
                .thenExecute(() -> {
                    helper.assertTrue(scenes(crawler).contains(Scene.FAR_RUMBLE), "heard nothing");
                    helper.assertFalse(scenes(crawler).contains(Scene.CRUMBLING) || scenes(crawler).contains(Scene.FALL), "saw " + scenes(crawler));
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void everyCrawlerSeesOnlyTheirOwnFloorCrumble(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer above = MockCrawlers.join(helper);
        ServerPlayer below = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        above.setPermanentlyInvulnerable(true);
        below.setPermanentlyInvulnerable(true);
        AtomicReference<ServerPlayer> returned = new AtomicReference<>();
        helper.startSequence()
                .thenExecute(() -> Crawls.visitFloor(below, 2))
                .thenIdle(GRACE)
                .thenExecute(() -> Crawls.skipTimer(server, 1))
                .thenIdle(200)
                .thenExecute(() -> {
                    helper.assertTrue(shows(above).stream().filter(show -> show.scene() == Scene.CRUMBLING).allMatch(show -> show.floor() == 1),
                            "above saw " + shows(above));
                    helper.assertTrue(shows(below).stream().filter(show -> show.scene() == Scene.CRUMBLING).allMatch(show -> show.floor() == 2),
                            "below saw " + shows(below));
                    helper.assertTrue(scenes(above).contains(Scene.CRUMBLING), "above saw nothing");
                    returned.set(MockCrawlers.rejoin(helper, above));
                })
                .thenIdle(GRACE)
                .thenExecute(() -> {
                    Show first = shows(returned.get()).getFirst();
                    helper.assertValueEqual(first.scene(), Scene.CRUMBLING, "scene after coming back");
                    helper.assertTrue(first.ticksLeft() < A_MINUTE - 190, first.ticksLeft() + " ticks left");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void aHollowBearsExactlyWhatTheBlockBeforeItBore(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        CollisionContext standing = CollisionContext.of(crawler);
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        AtomicReference<BlockState> before = new AtomicReference<>();
        Hollow.recall(asked -> asked.equals(at) ? before.get() : Blocks.AIR.defaultBlockState());
        Set<String> wrong = new TreeSet<>();
        for (Block block : BuiltInRegistries.BLOCK.stream().filter(any -> !(any instanceof Hollow)).toList()) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                before.set(state);
                VoxelShape borne = Hollow.inPlaceOf(state, helper.getLevel(), at, 1).getCollisionShape(helper.getLevel(), at, standing);
                if (Shapes.joinIsNotEmpty(borne, state.getCollisionShape(helper.getLevel(), at, standing), BooleanOp.NOT_SAME)) {
                    wrong.add(BuiltInRegistries.BLOCK.getKey(block).toString());
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " blocks bear something else: " + wrong.stream().limit(8).toList());
        helper.succeed();
    }
}
