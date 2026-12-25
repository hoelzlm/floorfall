package dev.crawlmode.adapter;

import dev.crawlmode.arms.TrinketSlot;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.ModId;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.faction.Fallen;
import dev.crawlmode.engine.save.SaveFormat;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.HostLinePayload;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

final class RestartGameTests {
    private static final int LONG = 6000;
    private static final int ROOM_SIZE = 16;
    private static final List<String> LOST = List.of("beyond saving", "off the air");
    private static final String NOT_IN_THE_SAFE_ROOM = "not in the Safe Room";

    private RestartGameTests() {}

    private static void openSafeRoomDoor(ServerPlayer crawler) {
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        BlockPos at = new BlockPos(door.x(), door.y(), door.z());
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    private static boolean inSafeRoom(ServerPlayer crawler) {
        return crawler.level().dimension().identifier().getPath().equals("safe_room_" + crawler.getUUID());
    }

    private static <T extends Container> List<T> containers(ServerPlayer crawler, Class<T> type) {
        BlockPos centre = crawler.blockPosition();
        return BlockPos.betweenClosedStream(centre.offset(-ROOM_SIZE, -ROOM_SIZE / 2, -ROOM_SIZE), centre.offset(ROOM_SIZE, ROOM_SIZE / 2, ROOM_SIZE))
                .map(crawler.level()::getBlockEntity).filter(type::isInstance).map(type::cast).toList();
    }

    private static int count(Container container, Item item) {
        return container.countItem(item);
    }

    private static int diamonds(ServerPlayer crawler) {
        return count(crawler.getInventory(), Items.DIAMOND)
                + containers(crawler, ChestBlockEntity.class).stream().mapToInt(chest -> count(chest, Items.DIAMOND)).sum();
    }

    private static int inThePantry(ServerPlayer crawler) {
        return containers(crawler, BarrelBlockEntity.class).stream()
                .mapToInt(barrel -> IntStream.range(0, barrel.getContainerSize()).map(slot -> barrel.getItem(slot).getCount()).sum()).sum();
    }

    private static List<Mob> planned(ServerPlayer crawler) {
        return StreamSupport.stream(crawler.level().getAllEntities().spliterator(), false)
                .filter(Mob.class::isInstance).map(Mob.class::cast)
                .filter(mob -> mob.entityTags().stream().anyMatch(tag -> tag.startsWith(Fallen.TAG))).toList();
    }

    private static String plannedTag(Mob mob) {
        return mob.entityTags().stream().filter(tag -> tag.startsWith(Fallen.TAG)).findFirst().orElseThrow();
    }

    private static GameTestSequence inTheSafeRoom(GameTestHelper helper, ServerPlayer crawler) {
        openSafeRoomDoor(crawler);
        return helper.startSequence().thenWaitUntil(() -> helper.assertTrue(inSafeRoom(crawler), NOT_IN_THE_SAFE_ROOM));
    }

    private static SaveFormat.Reading reading(byte[] save) {
        String text = new String(save, StandardCharsets.UTF_8);
        return SaveFormat.read(text, text.lines().toList().get(1));
    }

    private static ItemStack trinket() {
        return ItemStacks.of(ModId.of(Arsenal.shipped().trinkets().getFirst().id()), 1).orElseThrow();
    }

    private static AABB around(Vec3 at) {
        return AABB.ofSize(at, 3, 3, 3);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void anAutosaveWritesEachSafeRoomAndTheCrawlOnce(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer first = MockCrawlers.join(helper);
        ServerPlayer second = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        inTheSafeRoom(helper, first)
                .thenExecute(() -> openSafeRoomDoor(second))
                .thenWaitUntil(() -> helper.assertTrue(inSafeRoom(second), NOT_IN_THE_SAFE_ROOM))
                .thenIdle(2)
                .thenExecute(() -> {
                    Map<ResourceKey<Level>, Integer> writes = new HashMap<>();
                    Consumer<LevelEvent.Save> count = event -> writes.merge(((Level) event.getLevel()).dimension(), 1, Integer::sum);
                    NeoForge.EVENT_BUS.addListener(LevelEvent.Save.class, count);
                    try {
                        server.saveEverything(true, false, false);
                    } finally {
                        NeoForge.EVENT_BUS.unregister(count);
                    }
                    helper.assertValueEqual(writes.getOrDefault(first.level().dimension(), 0), 1, "writes of the first Safe Room");
                    helper.assertValueEqual(writes.getOrDefault(second.level().dimension(), 0), 1, "writes of the second Safe Room");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aCrawlGoesOnAfterARestart(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer resting = MockCrawlers.join(helper);
        ServerPlayer fighting = MockCrawlers.join(helper);
        ServerPlayer fallen = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        Vec3 arrival = fighting.position();
        Crawls.die(fallen);
        Crawls.skipTimer(server, 10);
        fighting.setPermanentlyInvulnerable(true);
        AtomicReference<String> killed = new AtomicReference<>();
        AtomicReference<Vec3> place = new AtomicReference<>();
        AtomicReference<Integer> pantry = new AtomicReference<>();
        AtomicReference<SaveFormat.Reading> before = new AtomicReference<>();
        AtomicReference<List<ServerPlayer>> back = new AtomicReference<>();
        inTheSafeRoom(helper, resting)
                .thenExecute(() -> {
                    containers(resting, ChestBlockEntity.class).getFirst().setItem(3, new ItemStack(Items.DIAMOND, 5));
                    containers(resting, BarrelBlockEntity.class).getFirst().removeItem(0, Item.DEFAULT_MAX_STACK_SIZE);
                    pantry.set(inThePantry(resting));
                    Crawls.walkIntoFactionArea(fighting, 1);
                })
                .thenWaitUntil(() -> helper.assertFalse(planned(fighting).isEmpty(), "no monsters yet"))
                .thenExecute(() -> {
                    Mob victim = planned(fighting).getFirst();
                    killed.set(plannedTag(victim));
                    place.set(fighting.position());
                    victim.hurtServer(fighting.level(), fighting.damageSources().playerAttack(fighting), Float.MAX_VALUE);
                    helper.assertTrue(victim.isDeadOrDying(), "the monster still lives");
                    fighting.setItemInHand(InteractionHand.MAIN_HAND, trinket());
                    fighting.gameMode.useItem(fighting, fighting.level(), fighting.getMainHandItem(), InteractionHand.MAIN_HAND);
                    helper.assertTrue(TrinketSlot.worn(fighting).is(trinket().getItem()), "the Trinket is not worn");
                    Restart.cleanly(server, disk -> before.set(reading(disk.crawl(server))), () -> {
                        CrawlAdapter.everyoneLeaves();
                        helper.assertTrue(before.get() instanceof SaveFormat.Reading.Whole, "no whole save: " + before.get());
                        helper.assertValueEqual(reading(Restart.Disk.of(server).crawl(server)), before.get(), "the saved Crawl");
                        back.set(List.of(resting, fighting, fallen).stream()
                                .map(crawler -> MockCrawlers.comeBackWhereTheyLeft(helper, crawler)).toList());
                    });
                })
                .thenWaitUntil(() -> helper.assertTrue(back.get() != null && inSafeRoom(back.get().get(0)), NOT_IN_THE_SAFE_ROOM))
                .thenExecute(() -> {
                    helper.assertValueEqual(diamonds(back.get().get(0)), 5, "diamonds");
                    helper.assertValueEqual(inThePantry(back.get().get(0)), pantry.get(), "food in the pantry");
                    ServerPlayer fighter = back.get().get(1);
                    helper.assertValueEqual(fighter.level().dimension(), Floors.key(1), "Floor");
                    helper.assertTrue(TrinketSlot.worn(fighter).is(trinket().getItem()), "the Trinket is gone");
                    helper.assertTrue(fighter.getCooldowns().isOnCooldown(trinket()), "a restart ended a cooldown");
                    helper.assertTrue(around(arrival).contains(fighter.position()), "back at " + fighter.position() + ", not at " + arrival);
                    helper.assertTrue(back.get().get(2).isSpectator(), "a restart brought an eliminated Crawler back");
                    fighter.setPermanentlyInvulnerable(true);
                    fighter.teleportTo(place.get().x, place.get().y, place.get().z);
                })
                .thenWaitUntil(() -> helper.assertFalse(planned(back.get().get(1)).isEmpty(), "no monsters came back"))
                .thenIdle(40)
                .thenExecute(() -> {
                    ServerPlayer fighter = back.get().get(1);
                    helper.assertTrue(planned(fighter).stream().noneMatch(mob -> plannedTag(mob).equals(killed.get())),
                            "a dead monster came back");
                    Crawls.useStairwell(fighter);
                    helper.assertValueEqual(fighter.level().dimension(), Floors.key(2), "Floor after the open Stairwell");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aCrashNeverDoublesWhatWasPutIntoAChest(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        AtomicReference<ServerPlayer> back = new AtomicReference<>();
        inTheSafeRoom(helper, crawler)
                .thenExecute(() -> crawler.getInventory().add(new ItemStack(Items.DIAMOND)))
                .thenExecute(CrawlAdapter::everyoneLeaves)
                .thenIdle(5)
                .thenExecute(() -> {
                    crawler.getInventory().clearContent();
                    containers(crawler, ChestBlockEntity.class).getFirst().setItem(0, new ItemStack(Items.DIAMOND));
                    server.saveAllChunks(true, true, false);
                    Restart.afterACrash(server, Restart.Disk.of(server), () -> back.set(MockCrawlers.comeBackWhereTheyLeft(helper, crawler)));
                })
                .thenWaitUntil(() -> helper.assertTrue(back.get() != null && inSafeRoom(back.get()), NOT_IN_THE_SAFE_ROOM))
                .thenExecute(() -> helper.assertValueEqual(diamonds(back.get()), 1, "diamonds"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aDamagedSaveEndsTheCrawlAndTheServerStarts(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        AtomicReference<ServerPlayer> back = new AtomicReference<>();
        inTheSafeRoom(helper, crawler)
                .thenExecute(() -> Restart.cleanly(server, disk -> {
                    byte[] save = disk.crawl(server);
                    save[save.length / 2] ^= 1;
                }, () -> back.set(MockCrawlers.comeBackWhereTheyLeft(helper, crawler))))
                .thenWaitUntil(() -> helper.assertTrue(back.get() != null, "not back yet"))
                .thenExecute(() -> {
                    ServerPlayer again = back.get();
                    helper.assertValueEqual(again.level().dimension(), server.overworld().dimension(), "dimension");
                    helper.assertTrue(MockCrawlers.received(again, HostLinePayload.class).stream()
                            .anyMatch(line -> LOST.stream().anyMatch(line.text()::contains)), "the Host does not say that the Crawl is lost");
                    helper.assertTrue(Files.exists(SaveAdapter.fileOf(server).resolveSibling("crawl.save-unusable")), "the damaged save is gone");
                    Crawls.apocalypse(server);
                    helper.assertValueEqual(again.level().dimension(), Floors.key(1), "dimension in the new Crawl");
                })
                .thenSucceed();
    }
}
