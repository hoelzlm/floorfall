package dev.crawlmode.adapter;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.npc.CrawlNpc;
import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class PetGameTests {
    private static final int NEAR = 16;

    private PetGameTests() {}

    private static ServerPlayer withPet(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        crawler.setItemInHand(InteractionHand.MAIN_HAND, NpcTypes.PET_EGG.toStack());
        crawler.gameMode.useItem(crawler, crawler.level(), crawler.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(crawler.getMainHandItem().isEmpty(), "the egg was not used up");
        return crawler;
    }

    private static List<CrawlPet> petsOf(ServerPlayer crawler) {
        MinecraftServer server = crawler.level().getServer();
        return StreamSupport.stream(server.getAllLevels().spliterator(), false)
                .flatMap(level -> StreamSupport.stream(level.getAllEntities().spliterator(), false))
                .filter(CrawlPet.class::isInstance).map(CrawlPet.class::cast)
                .filter(pet -> pet.getOwnerReference().getUUID().equals(crawler.getUUID())).toList();
    }

    private static CrawlPet onlyPet(GameTestHelper helper, ServerPlayer crawler) {
        List<CrawlPet> pets = petsOf(crawler);
        helper.assertValueEqual(pets.size(), 1, "pets of the Crawler");
        return pets.getFirst();
    }

    private static void assertBesideCrawler(GameTestHelper helper, ServerPlayer crawler) {
        CrawlPet pet = onlyPet(helper, crawler);
        helper.assertTrue(pet.level() == crawler.level(), "the pet is in " + pet.level().dimension() + ", the Crawler in "
                + crawler.level().dimension());
        helper.assertTrue(pet.distanceTo(crawler) < NEAR, "the pet is " + pet.distanceTo(crawler) + " blocks away");
    }

    private static void openSafeRoomDoor(ServerPlayer crawler) {
        DoorPos door = SafeRoomAdapter.plannedDoors().get(1).getFirst();
        click(crawler, new BlockPos(door.x(), door.y(), door.z()));
    }

    private static void click(ServerPlayer crawler, BlockPos at) {
        crawler.gameMode.useItemOn(crawler, crawler.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    private static boolean inSafeRoom(ServerPlayer crawler) {
        return crawler.level().dimension().identifier().getPath().startsWith("safe_room_");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void thePetFollowsIntoTheSafeRoomAndDownAStairwell(GameTestHelper helper) {
        ServerPlayer crawler = withPet(helper);
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel firstFloor = crawler.level();
        helper.startSequence()
                .thenWaitUntil(() -> assertBesideCrawler(helper, crawler))
                .thenExecute(() -> openSafeRoomDoor(crawler))
                .thenWaitUntil(() -> helper.assertTrue(inSafeRoom(crawler), "not in the Safe Room"))
                .thenWaitUntil(() -> assertBesideCrawler(helper, crawler))
                .thenExecute(() -> {
                    BlockPos exit = crawler.blockPosition().south(3);
                    click(crawler, exit);
                    helper.assertTrue(crawler.level() == firstFloor, "still in the Safe Room");
                })
                .thenWaitUntil(() -> assertBesideCrawler(helper, crawler))
                .thenExecute(() -> Crawls.skipTimer(server, 10))
                .thenIdle(2)
                .thenExecute(() -> Crawls.useStairwell(crawler))
                .thenExecute(() -> helper.assertTrue(crawler.level() == server.getLevel(Floors.key(2)), "not on Floor 2"))
                .thenWaitUntil(() -> assertBesideCrawler(helper, crawler))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theSafeRoomKeepsItsNpcsAndItsCrawlerThroughARejoin(GameTestHelper helper) {
        ServerPlayer crawler = withPet(helper);
        ServerPlayer companion = MockCrawlers.join(helper);
        AtomicReference<ServerPlayer> rejoined = new AtomicReference<>();
        openSafeRoomDoor(crawler);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inSafeRoom(crawler), "not in the Safe Room"))
                .thenWaitUntil(() -> assertRoomNpcs(helper, crawler))
                .thenExecute(() -> rejoined.set(MockCrawlers.rejoin(helper, crawler)))
                .thenWaitUntil(() -> {
                    helper.assertTrue(inSafeRoom(rejoined.get()), "back in " + rejoined.get().level().dimension());
                    assertRoomNpcs(helper, rejoined.get());
                    assertBesideCrawler(helper, rejoined.get());
                })
                .thenExecute(() -> {
                    ServerPlayer back = rejoined.get();
                    back.die(back.damageSources().genericKill());
                    helper.assertTrue(back.isSpectator(), "the Crawler is not eliminated");
                    helper.assertFalse(inSafeRoom(back), "still in the Safe Room");
                    helper.assertTrue(petsOf(back).isEmpty(), "the pet of an eliminated Crawler is still there");
                    helper.assertFalse(companion.isSpectator(), "the other Crawler plays on");
                })
                .thenWaitUntil(() -> helper.assertTrue(StreamSupport.stream(helper.getLevel().getServer().getAllLevels().spliterator(), false)
                        .noneMatch(level -> level.dimension().identifier().getPath().equals("safe_room_" + crawler.getUUID())),
                        "the Safe Room of an eliminated Crawler is still there"))
                .thenSucceed();
    }

    private static void assertRoomNpcs(GameTestHelper helper, ServerPlayer crawler) {
        List<String> ids = crawler.level().getEntitiesOfClass(CrawlNpc.class, crawler.getBoundingBox().inflate(NEAR)).stream()
                .map(npc -> npc.traits().id()).sorted().toList();
        List<String> expected = Stream.of(NpcTypes.NPCS.guide(), NpcTypes.NPCS.safeRoomTrader())
                .map(npc -> npc.id()).sorted().toList();
        helper.assertValueEqual(ids, expected, "NPCs in the Safe Room");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBeatenPetRestsInsteadOfDying(GameTestHelper helper) {
        ServerPlayer crawler = withPet(helper);
        helper.startSequence().thenWaitUntil(() -> assertBesideCrawler(helper, crawler)).thenExecute(() -> {
            CrawlPet pet = onlyPet(helper, crawler);
            pet.hurtServer(crawler.level(), pet.damageSources().generic(), Float.MAX_VALUE);
            helper.assertTrue(pet.isAlive() && pet.isResting(), "the pet does not rest");
            float health = pet.getHealth();
            pet.hurtServer(crawler.level(), pet.damageSources().generic(), Float.MAX_VALUE);
            helper.assertTrue(pet.isAlive() && pet.getHealth() == health, "a resting pet was hurt");
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void thePetFightsWhatItsCrawlerFights(GameTestHelper helper) {
        ServerPlayer crawler = withPet(helper);
        LivingEntity monster = EntityTypes.HUSK.create(crawler.level(), EntitySpawnReason.EVENT);
        monster.snapTo(crawler.position().add(3, 0, 0));
        monster.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        monster.setHealth(200);
        crawler.level().addFreshEntity(monster);
        crawler.setPermanentlyInvulnerable(true);
        helper.startSequence().thenIdle(5).thenWaitUntil(() -> assertBesideCrawler(helper, crawler))
                .thenExecute(() -> crawler.attack(monster))
                .thenWaitUntil(() -> helper.assertTrue(monster.getLastHurtByMob() instanceof CrawlPet, "the pet has not hit yet"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void weaponsNeverCountAPetOrAnNpcAsAMonster(GameTestHelper helper) {
        ServerPlayer crawler = withPet(helper);
        NpcTypes.all().values().forEach(type -> helper.assertFalse(
                Monsters.isMonster(type.get().create(helper.getLevel(), EntitySpawnReason.EVENT)), type.getId() + " counts as a monster"));
        helper.startSequence().thenWaitUntil(() -> assertBesideCrawler(helper, crawler)).thenExecute(() -> {
            CrawlPet pet = onlyPet(helper, crawler);
            helper.assertFalse(Monsters.isMonster(pet), "the pet counts as a monster");
            pet.hurtServer(crawler.level(), pet.damageSources().playerAttack(crawler), 10F);
            helper.assertValueEqual(pet.getHealth(), pet.getMaxHealth(), "health after a hit by its Crawler");
        }).thenSucceed();
    }
}
