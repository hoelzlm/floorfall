package dev.crawlmode.adapter;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.SafeRoomChoicePayload;
import dev.crawlmode.network.SafeRoomOfferPayload;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class VisitGameTests {
    private static final int LONG = 6000;
    private static final int ROOM_REACH = 16;

    private VisitGameTests() {}

    private record Pair(ServerPlayer host, ServerPlayer visitor, DoorPos door) {}

    private static Pair mates(GameTestHelper helper) {
        ServerPlayer host = MockCrawlers.join(helper);
        ServerPlayer visitor = MockCrawlers.join(helper);
        command(host, "party create Act " + host.getGameProfile().name().substring(5));
        command(host, "party invite " + visitor.getGameProfile().name());
        command(visitor, "party accept");
        Crawls.apocalypse(host.level().getServer());
        return new Pair(host, visitor, SafeRoomAdapter.plannedDoors().get(1).getFirst());
    }

    private static void command(ServerPlayer crawler, String command) {
        crawler.level().getServer().getCommands().performPrefixedCommand(crawler.createCommandSourceStack(), command);
    }

    private static void click(ServerPlayer crawler, BlockPos at) {
        crawler.gameMode.useItemOn(crawler, crawler.level(), crawler.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static boolean inRoomOf(ServerPlayer crawler, ServerPlayer owner) {
        return crawler.level().dimension().identifier().getPath().equals("safe_room_" + owner.getUUID());
    }

    private static BlockPos front(DoorPos door) {
        return new BlockPos(door.frontX(), door.y(), door.frontZ());
    }

    private static boolean atTheDoor(ServerPlayer crawler, DoorPos door) {
        return crawler.level().dimension().equals(Floors.key(door.floor()))
                && crawler.blockPosition().closerThan(front(door), 3);
    }

    private static BlockPos find(ServerPlayer crawler, Predicate<BlockPos> wanted) {
        BlockPos centre = crawler.blockPosition();
        return BlockPos.betweenClosedStream(centre.offset(-ROOM_REACH, -2, -ROOM_REACH), centre.offset(ROOM_REACH, 4, ROOM_REACH))
                .filter(wanted).findFirst().orElseThrow().immutable();
    }

    private static void useDoor(ServerPlayer crawler, DoorPos door) {
        click(crawler, new BlockPos(door.x(), door.y(), door.z()));
    }

    private static GameTestSequence hostAtHome(GameTestHelper helper, Pair pair) {
        useDoor(pair.host, pair.door);
        return helper.startSequence().thenWaitUntil(() -> helper.assertTrue(inRoomOf(pair.host, pair.host), "the host is not home"));
    }

    private static GameTestSequence visiting(GameTestHelper helper, Pair pair) {
        return hostAtHome(helper, pair)
                .thenExecute(() -> {
                    BlockPos at = front(pair.door);
                    pair.visitor.teleportTo(pair.host.level().getServer().getLevel(Floors.key(1)), at.getX() + 0.5, at.getY(),
                            at.getZ() + 0.5, Set.of(), 0, 0, true);
                    MockCrawlers.arrive(pair.visitor);
                    useDoor(pair.visitor, pair.door);
                })
                .thenWaitUntil(() -> helper.assertTrue(MockCrawlers.received(pair.visitor, SafeRoomOfferPayload.class).stream()
                        .anyMatch(offer -> offer.hosts().stream().anyMatch(host -> host.crawler().equals(pair.host.getUUID()))),
                        "no choice was offered"))
                .thenExecute(() -> {
                    helper.assertTrue(pair.visitor.level().dimension().equals(Floors.key(1)), "went in before choosing");
                    pair.visitor.connection.handleCustomPayload(
                            new ServerboundCustomPayloadPacket(new SafeRoomChoicePayload(
                                    new BlockPos(pair.door.x(), pair.door.y(), pair.door.z()), pair.host.getUUID())));
                })
                .thenWaitUntil(() -> helper.assertTrue(inRoomOf(pair.visitor, pair.host), "the visitor is not in the host's room"))
                .thenIdle(5);
    }

    private static void assertShownOut(GameTestHelper helper, Pair pair) {
        helper.assertTrue(atTheDoor(pair.visitor, pair.door), "the visitor is at " + pair.visitor.position() + " in "
                + pair.visitor.level().dimension().identifier());
        helper.assertTrue(pair.visitor.isAlive() && !pair.visitor.isSpectator(), "the visitor is not playing");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aVisitorUsesTheRoomButNotWhatIsTheOwners(GameTestHelper helper) {
        Pair pair = mates(helper);
        visiting(helper, pair)
                .thenExecute(() -> {
                    ServerPlayer visitor = pair.visitor;
                    BlockPos chest = find(visitor, at -> visitor.level().getBlockEntity(at) instanceof ChestBlockEntity);
                    BlockPos barrel = find(visitor, at -> visitor.level().getBlockEntity(at) instanceof BarrelBlockEntity);
                    helper.assertValueEqual(refusals(visitor), 0L, "refusals before the first click");
                    click(visitor, chest);
                    click(visitor, barrel);
                    helper.assertTrue(visitor.containerMenu == visitor.inventoryMenu, "the visitor opened the owner's storage");
                    helper.assertFalse(visitor.gameMode.destroyBlock(chest), "the visitor broke a chest");
                    visitor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 3));
                    BlockPos floor = visitor.blockPosition().below().north();
                    click(visitor, floor);
                    helper.assertFalse(visitor.level().getBlockState(floor.above()).is(Blocks.STONE), "the visitor built");
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    ServerPlayer visitor = pair.visitor;
                    helper.assertValueEqual(refusals(visitor), 2L, "refusals after a click on a chest and on a barrel");
                    BlockPos buffet = find(visitor, at -> visitor.level().getBlockState(at).is(Blocks.CAULDRON));
                    visitor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    int before = visitor.getInventory().countItem(Items.BREAD) + occupied(visitor);
                    click(visitor, buffet);
                    helper.assertTrue(visitor.getInventory().countItem(Items.BREAD) + occupied(visitor) > before, "no buffet");
                    click(visitor, find(visitor, at -> visitor.level().getBlockState(at).is(Blocks.SPRUCE_DOOR)));
                })
                .thenWaitUntil(() -> assertShownOut(helper, pair))
                .thenExecute(() -> helper.assertTrue(inRoomOf(pair.host, pair.host), "the host was moved"))
                .thenSucceed();
    }

    private static long refusals(ServerPlayer visitor) {
        return MockCrawlers.packets(visitor, ClientboundSystemChatPacket.class).stream()
                .filter(packet -> packet.overlay() && packet.content().equals(Component.translatable("message.crawlmode.safe_room.not_yours")))
                .count();
    }

    private static int occupied(ServerPlayer crawler) {
        return (int) crawler.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).count();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theOwnerWalkingOutTakesTheVisitorWithThem(GameTestHelper helper) {
        Pair pair = mates(helper);
        Item box = LootBoxAdapter.stack(LootTier.COPPER).getItem();
        visiting(helper, pair)
                .thenExecute(() -> {
                    pair.visitor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(box));
                    pair.visitor.gameMode.useItem(pair.visitor, pair.visitor.level(), pair.visitor.getMainHandItem(),
                            InteractionHand.MAIN_HAND);
                    helper.assertValueEqual(pair.visitor.getInventory().countItem(box), 0, "boxes left");
                    click(pair.host, find(pair.host, at -> pair.host.level().getBlockState(at).is(Blocks.SPRUCE_DOOR)));
                })
                .thenWaitUntil(() -> helper.assertTrue(atTheDoor(pair.host, pair.door), "the host is still inside"))
                .thenIdle(2)
                .thenExecute(() -> {
                    assertShownOut(helper, pair);
                    helper.assertTrue(occupied(pair.visitor) > 0, "the visitor got no prizes");
                    helper.assertValueEqual(pair.visitor.getInventory().countItem(box), 0, "the box came back");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theOwnerDisconnectingSendsTheVisitorOut(GameTestHelper helper) {
        Pair pair = mates(helper);
        visiting(helper, pair)
                .thenExecute(() -> pair.host.level().getServer().getPlayerList().remove(pair.host))
                .thenIdle(3)
                .thenExecute(() -> assertShownOut(helper, pair))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theOwnerFallingSendsTheVisitorOutOfTheDeletedRoom(GameTestHelper helper) {
        Pair pair = mates(helper);
        MinecraftServer server = helper.getLevel().getServer();
        visiting(helper, pair)
                .thenExecute(() -> CrawlAdapter.pass(new Event.CrawlerDied(pair.host.getUUID())))
                .thenIdle(5)
                .thenExecute(() -> {
                    assertShownOut(helper, pair);
                    helper.assertTrue(StreamSupport.stream(server.getAllLevels().spliterator(), false)
                            .noneMatch(level -> level.dimension().identifier().getPath().equals("safe_room_" + pair.host.getUUID())),
                            "the fallen owner's room is still there");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void removingTheVisitorFromThePartyShowsThemTheDoor(GameTestHelper helper) {
        Pair pair = mates(helper);
        visiting(helper, pair)
                .thenExecute(() -> command(pair.host, "party kick " + pair.visitor.getGameProfile().name()))
                .thenIdle(3)
                .thenExecute(() -> assertShownOut(helper, pair))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void aVisitorWhoLeftComesBackAtTheDoorWhenTheRoomIsGone(GameTestHelper helper) {
        Pair pair = mates(helper);
        ServerPlayer[] back = new ServerPlayer[1];
        visiting(helper, pair)
                .thenExecute(() -> {
                    pair.visitor.level().getServer().getPlayerList().remove(pair.visitor);
                    CrawlAdapter.pass(new Event.CrawlerDied(pair.host.getUUID()));
                })
                .thenIdle(5)
                .thenExecute(() -> back[0] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.visitor))
                .thenIdle(3)
                .thenExecute(() -> assertShownOut(helper, new Pair(pair.host, back[0], pair.door)))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theCollapseTakesOwnerAndVisitorWithoutStrandingThem(GameTestHelper helper) {
        Pair pair = mates(helper);
        visiting(helper, pair)
                .thenExecute(() -> Crawls.skipTimer(pair.host.level().getServer(), 0))
                .thenWaitUntil(() -> helper.assertTrue(pair.visitor.isSpectator() && pair.host.isSpectator(), "not collapsed"))
                .thenIdle(3)
                .thenExecute(() -> helper.assertFalse(pair.visitor.level().dimension().identifier().getPath().startsWith("safe_room_"),
                        "the visitor is still in a room"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void afterARestartAVisitorWhoIsFirstBackStandsAtTheDoor(GameTestHelper helper) {
        Pair pair = mates(helper);
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer[] back = new ServerPlayer[2];
        visiting(helper, pair)
                .thenExecute(() -> Restart.cleanly(server, () -> back[0] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.visitor)))
                .thenWaitUntil(() -> helper.assertTrue(back[0] != null, "not back yet"))
                .thenIdle(5)
                .thenExecute(() -> {
                    assertShownOut(helper, new Pair(pair.host, back[0], pair.door));
                    back[1] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.host);
                })
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(inRoomOf(back[1], pair.host), "the owner is not back in their room"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void afterACrashAVisitorWhoIsSecondBackIsStillInTheRoom(GameTestHelper helper) {
        Pair pair = mates(helper);
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer[] back = new ServerPlayer[2];
        visiting(helper, pair)
                .thenExecute(() -> Restart.afterACrash(server, Restart.Disk.of(server), () -> {
                    back[1] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.host);
                    back[0] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.visitor);
                }))
                .thenWaitUntil(() -> helper.assertTrue(back[0] != null, "not back yet"))
                .thenWaitUntil(() -> helper.assertTrue(inRoomOf(back[0], pair.host), "the visitor is not in the room again"))
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(inRoomOf(back[0], pair.host), "the visitor was thrown out"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void whatMovesWhileASavePointRunsIsNeitherLostNorDoubledByACrash(GameTestHelper helper) {
        Pair pair = mates(helper);
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer[] back = new ServerPlayer[2];
        boolean[] moved = new boolean[1];
        Consumer<PlayerEvent.SaveToFile> betweenTicks = event -> {
            if (!moved[0] && event.getEntity() == pair.host) {
                moved[0] = true;
                server.schedule(new TickTask(server.getTickCount(), () -> pair.host.getInventory()
                        .add(chest(pair.host).removeItemNoUpdate(0))));
            }
        };
        visiting(helper, pair)
                .thenExecute(() -> chest(pair.host).setItem(0, new ItemStack(Items.DIAMOND)))
                .thenIdle(20)
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.addListener(PlayerEvent.SaveToFile.class, betweenTicks);
                    click(pair.visitor, find(pair.visitor, at -> pair.visitor.level().getBlockState(at).is(Blocks.CAULDRON)));
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.unregister(betweenTicks);
                    helper.assertValueEqual(pair.host.getInventory().countItem(Items.DIAMOND), 1, "diamonds taken out");
                    Restart.afterACrash(server, Restart.Disk.of(server), () -> {
                        back[0] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.host);
                        back[1] = MockCrawlers.comeBackWhereTheyLeft(helper, pair.visitor);
                    });
                })
                .thenWaitUntil(() -> helper.assertTrue(back[1] != null && inRoomOf(back[0], pair.host), "not back yet"))
                .thenIdle(5)
                .thenExecute(() -> helper.assertValueEqual(
                        back[0].getInventory().countItem(Items.DIAMOND) + chest(back[0]).countItem(Items.DIAMOND), 1, "diamonds"))
                .thenSucceed();
    }

    private static ChestBlockEntity chest(ServerPlayer owner) {
        return (ChestBlockEntity) owner.level().getBlockEntity(
                find(owner, at -> owner.level().getBlockEntity(at) instanceof ChestBlockEntity));
    }
}
