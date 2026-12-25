package dev.crawlmode.adapter;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.unboxing.Unboxings;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.lootbox.LootBoxShow;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class UnboxingGameTests {
    private static final int LONGEST = 6000;
    private static final int NEAR = 16;
    private static final int PRIZES = LootTables.shipped().rolls(LootTier.JACKPOT);
    private static final int WHOLE_SHOW = Unboxings.TICKS_TO_FIRST_PRIZE + PRIZES * Unboxings.TICKS_BETWEEN_PRIZES;

    private UnboxingGameTests() {}

    private static ServerPlayer crawler(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        return crawler;
    }

    private static void click(ServerPlayer crawler, BlockPos at) {
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    private static boolean inSafeRoom(ServerPlayer crawler) {
        return crawler.level().dimension().identifier().getPath().startsWith("safe_room_");
    }

    private static GameTestSequence openingInTheSafeRoom(GameTestHelper helper, ServerPlayer crawler, Runnable packing) {
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        click(crawler, new BlockPos(door.x(), door.y(), door.z()));
        return helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inSafeRoom(crawler), "not in the Safe Room"))
                .thenExecute(() -> {
                    crawler.getInventory().clearContent();
                    packing.run();
                    holdBoxes(crawler, 2);
                    use(crawler);
                    helper.assertTrue(LootBoxShow.of(crawler).isPresent(), "no Loot Box to be seen");
                    helper.assertValueEqual(prizes(crawler), 0, "prizes before the lid opens");
                });
    }

    private static void use(ServerPlayer crawler) {
        crawler.gameMode.useItem(crawler, crawler.level(), crawler.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static void holdBoxes(ServerPlayer crawler, int count) {
        crawler.setItemInHand(InteractionHand.MAIN_HAND, LootBoxAdapter.stack(LootTier.JACKPOT).copyWithCount(count));
    }

    private static int prizes(ServerPlayer crawler) {
        Inventory inventory = crawler.getInventory();
        int carried = IntStream.range(0, inventory.getContainerSize()).mapToObj(inventory::getItem)
                .filter(UnboxingGameTests::isPrize).mapToInt(ItemStack::getCount).sum();
        return carried + lying(crawler);
    }

    private static int lying(ServerPlayer crawler) {
        return crawler.level().getEntitiesOfClass(ItemEntity.class, crawler.getBoundingBox().inflate(NEAR)).stream()
                .map(ItemEntity::getItem).filter(UnboxingGameTests::isPrize).mapToInt(ItemStack::getCount).sum();
    }

    private static boolean isPrize(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Items.STICK) && !stack.is(LootBoxAdapter.stack(LootTier.JACKPOT).getItem());
    }

    private static void endsEarly(GameTestHelper helper, Consumer<AtomicReference<ServerPlayer>> interruption) {
        endsEarly(helper, interruption, now -> true);
    }

    private static void endsEarly(GameTestHelper helper, Consumer<AtomicReference<ServerPlayer>> interruption, Predicate<ServerPlayer> isOver) {
        ServerPlayer crawler = crawler(helper);
        AtomicReference<ServerPlayer> now = new AtomicReference<>(crawler);
        AtomicReference<Integer> given = new AtomicReference<>();
        openingInTheSafeRoom(helper, crawler, () -> {})
                .thenWaitUntil(() -> helper.assertTrue(prizes(crawler) > 0, "no prize yet"))
                .thenExecute(() -> interruption.accept(now))
                .thenWaitUntil(() -> helper.assertTrue(isOver.test(now.get()), "not interrupted yet"))
                .thenExecute(() -> {
                    given.set(prizes(now.get()));
                    helper.assertTrue(given.get() >= PRIZES, "only " + given.get() + " of at least " + PRIZES + " prizes");
                })
                .thenIdle(WHOLE_SHOW)
                .thenExecute(() -> helper.assertValueEqual(prizes(now.get()), given.get(), "prizes after a whole show"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void leavingTheSafeRoomInTheMiddleOfAnOpeningKeepsEveryPrize(GameTestHelper helper) {
        endsEarly(helper, now -> click(now.get(), now.get().blockPosition().south(2)), crawler -> crawler.level().dimension().equals(Floors.key(1)));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void loggingOutInTheMiddleOfAnOpeningKeepsEveryPrize(GameTestHelper helper) {
        endsEarly(helper, now -> now.set(MockCrawlers.rejoin(helper, now.get())));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void aServerThatStopsInTheMiddleOfAnOpeningHandsOutEveryPrizeFirst(GameTestHelper helper) {
        endsEarly(helper, now -> {
            CrawlAdapter.everyoneLeaves();
            now.set(MockCrawlers.rejoin(helper, now.get()));
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void aSecondClickInTheMiddleOfAnOpeningKeepsEveryPrizeAndTheOtherBox(GameTestHelper helper) {
        endsEarly(helper, now -> {
            use(now.get());
            helper.assertValueEqual(now.get().getInventory().countItem(LootBoxAdapter.stack(LootTier.JACKPOT).getItem()), 1,
                    "Loot Boxes left");
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void dyingInTheMiddleOfAnOpeningKeepsEveryPrize(GameTestHelper helper) {
        endsEarly(helper, now -> {
            now.get().die(now.get().damageSources().genericKill());
            helper.assertFalse(inSafeRoom(now.get()), "still in the Safe Room");
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONGEST)
    static void prizesForAFullInventoryLieAtTheCrawlersFeet(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        openingInTheSafeRoom(helper, crawler, () -> fill(crawler))
                .thenExecute(() -> fill(crawler))
                .thenIdle(WHOLE_SHOW)
                .thenWaitUntil(() -> helper.assertTrue(lying(crawler) >= PRIZES, "only " + lying(crawler) + " prizes on the ground"))
                .thenWaitUntil(() -> helper.assertTrue(LootBoxShow.of(crawler).isEmpty(), "the Loot Box is still there"))
                .thenSucceed();
    }

    private static void fill(ServerPlayer crawler) {
        Inventory inventory = crawler.getInventory();
        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
            inventory.setItem(slot, new ItemStack(Items.STICK, Items.STICK.getDefaultMaxStackSize()));
        }
    }

    @CrawlGameTest
    static void aBoxThatBurstsGivesNothingAndGoesAway(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        holdBoxes(crawler, 1);
        use(crawler);
        List<LootBoxShow> bursting = crawler.level().getEntitiesOfClass(LootBoxShow.class, crawler.getBoundingBox().inflate(3));
        helper.assertTrue(bursting.stream().anyMatch(LootBoxShow::isLost), "no bursting Loot Box");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bursting.stream().allMatch(LootBoxShow::isRemoved), "still there"))
                .thenExecute(() -> helper.assertValueEqual(crawler.getInventory().isEmpty(), true, "nothing carried"))
                .thenSucceed();
    }
}
