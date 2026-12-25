package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CallingGameTests.assertHurt;
import static dev.crawlmode.gametest.CallingGameTests.awake;
import static dev.crawlmode.gametest.CallingGameTests.called;
import static dev.crawlmode.gametest.CallingGameTests.grown;
import static dev.crawlmode.gametest.CallingGameTests.lost;
import static dev.crawlmode.gametest.CallingGameTests.strike;
import static dev.crawlmode.gametest.CallingGameTests.sturdy;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Arms;
import dev.crawlmode.magic.Hexes;
import dev.crawlmode.npc.NpcTypes;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class KillCallingGameTests {
    private static final float DEADLY = 1000;
    private static final String UNDEAD = "crawlmode_faction:one";
    private static final String OTHERS = "crawlmode_faction:two";

    private KillCallingGameTests() {}

    private static Mob worker(FloorArena arena, double x, double z) {
        Mob worker = sturdy(arena.monster(x, z));
        worker.setHealth(20);
        return worker;
    }


    private static void hire(ServerPlayer crawler, Mob worker) {
        worker.damageCooldownTime = 0;
        crawler.setShiftKeyDown(true);
        strike(crawler, worker, 1);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void coinsHireABadlyHurtMonsterButNoBossAndNoHealthyOne(GameTestHelper helper) {
        FloorArena arena = called(helper, "questionable_employer");
        ServerPlayer crawler = arena.crawler();
        crawler.getInventory().clearContent();
        crawler.getInventory().add(new ItemStack(NpcTypes.COIN.get(), 7));
        Mob worker = worker(arena, 4.5, 6.5);
        Mob healthy = sturdy(arena.dummy(4.5, 8.5));
        Mob boss = arena.boss(4.5, 4.5);
        boss.setHealth(2);
        Mob rival = sturdy(arena.dummy(8.5, 6.5));
        awake(helper, arena)
                .thenExecute(() -> {
                    hire(crawler, healthy);
                    hire(crawler, boss);
                    helper.assertFalse(Hexes.isTurned(healthy) || Hexes.isTurned(boss), "hired the wrong one");
                    hire(crawler, worker);
                    helper.assertTrue(Hexes.isTurned(worker), "not hired");
                    helper.assertValueEqual(worker.getHealth(), 20F, "health after signing");
                    helper.assertValueEqual(crawler.getInventory().countItem(NpcTypes.COIN.get()), 4, "coins left");
                })
                .thenWaitUntil(() -> helper.assertTrue(worker.getTarget() == rival || worker.getTarget() == healthy, "it does not work"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aThirdEmployeeReplacesTheFirst(GameTestHelper helper) {
        FloorArena arena = called(helper, "questionable_employer");
        ServerPlayer crawler = arena.crawler();
        crawler.getInventory().add(new ItemStack(NpcTypes.COIN.get(), 60));
        List<Mob> workers = List.of(worker(arena, 4.5, 4.5), worker(arena, 4.5, 6.5), worker(arena, 4.5, 8.5));
        awake(helper, arena)
                .thenExecute(() -> hire(crawler, workers.get(0))).thenIdle(2)
                .thenExecute(() -> hire(crawler, workers.get(1))).thenIdle(2)
                .thenExecute(() -> hire(crawler, workers.get(2)))
                .thenExecute(() -> helper.assertValueEqual(workers.stream().map(Hexes::isTurned).toList(), List.of(false, true, true), "staff"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aRightHandMonsterStartsInPerfectHealthAndInternsAreFree(GameTestHelper helper) {
        FloorArena arena = grown(helper, "questionable_employer", "right_hand_monster");
        arena.crawler().getInventory().add(new ItemStack(NpcTypes.COIN.get(), 60));
        Mob worker = worker(arena, 4.5, 6.5);
        hire(arena.crawler(), worker);
        helper.assertTrue(Hexes.isTurned(worker), "not hired");
        helper.assertValueEqual(worker.getHealth(), worker.getMaxHealth(), "health of the right hand");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void internsWorkForNothing(GameTestHelper helper) {
        FloorArena arena = grown(helper, "questionable_employer", "unpaid_internship");
        arena.crawler().getInventory().clearContent();
        Mob worker = worker(arena, 4.5, 6.5);
        hire(arena.crawler(), worker);
        helper.assertTrue(Hexes.isTurned(worker), "not hired");
        helper.succeed();
    }

    private static Mob of(Mob monster, String faction) {
        monster.addTag(faction);
        return monster;
    }

    private static boolean notices(Mob monster, ServerPlayer crawler) {
        monster.setTarget(null);
        monster.setTarget(crawler);
        return monster.getTarget() == crawler;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCostumeFoolsTheFactionOfTheDeadUntilTheNextHit(GameTestHelper helper) {
        FloorArena arena = called(helper, "failed_method_actor");
        ServerPlayer crawler = arena.crawler();
        Mob friend = of(sturdy(arena.dummy(6.5, 6.5)), UNDEAD);
        Mob stranger = of(sturdy(arena.dummy(6.5, 8.5)), OTHERS);
        Mob boss = of(arena.boss(6.5, 4.5), UNDEAD);
        friend.setTarget(crawler);
        strike(crawler, of(arena.dummy(4.5, 6.5), UNDEAD), DEADLY);
        helper.assertTrue(friend.getTarget() == null, "the friend remembers");
        helper.assertFalse(notices(friend, crawler), "the costume fools nobody");
        helper.assertTrue(notices(stranger, crawler), "the costume fools another Faction");
        helper.assertTrue(notices(boss, crawler), "the costume fools a Boss");
        strike(crawler, stranger, 1);
        helper.assertTrue(notices(friend, crawler), "the show goes on after a hit");
        strike(crawler, of(arena.dummy(4.5, 6.5), UNDEAD), DEADLY);
        helper.assertTrue(notices(friend, crawler), "a new costume without a rest");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anEnsembleCastFoolsEveryFaction(GameTestHelper helper) {
        FloorArena arena = grown(helper, "failed_method_actor", "ensemble_cast");
        Mob stranger = of(arena.dummy(6.5, 8.5), OTHERS);
        strike(arena.crawler(), of(arena.dummy(4.5, 6.5), UNDEAD), DEADLY);
        helper.assertFalse(notices(stranger, arena.crawler()), "another Faction notices");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void whoStaysInCharacterIsOnlyNoticedByTheOneTheyHit(GameTestHelper helper) {
        FloorArena arena = grown(helper, "failed_method_actor", "staying_in_character");
        ServerPlayer crawler = arena.crawler();
        Mob hit = of(sturdy(arena.dummy(6.5, 8.5)), UNDEAD);
        Mob witness = of(sturdy(arena.dummy(6.5, 6.5)), UNDEAD);
        strike(crawler, of(arena.dummy(4.5, 6.5), UNDEAD), DEADLY);
        strike(crawler, hit, 1);
        helper.assertTrue(notices(hit, crawler), "it does not mind the blow");
        helper.assertFalse(notices(witness, crawler), "the witness noticed");
        helper.succeed();
    }

    private static List<? extends ItemEntity> parcels(FloorArena arena) {
        return arena.all(EntityTypes.ITEM).stream().filter(item -> Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "copper_loot_box")
                .equals(item.getItem().get(DataComponents.ITEM_MODEL))).toList();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aParcelHandledWithCareIsOneHeavyParcelNobodyIsCuriousAbout(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unboxing_influencer", "handle_with_care");
        ServerPlayer crawler = arena.crawler();
        crawler.setPermanentlyInvulnerable(true);
        Mob passer = sturdy(arena.monster(10.5, 6.5));
        passer.removeFreeWill();
        Mob customer = sturdy(arena.dummy(13.5, 0.5));
        Mob neighbour = sturdy(arena.dummy(13.5, 2.5));
        awake(helper, arena)
                .thenExecute(() -> {
                    strike(crawler, arena.dummy(5.5, 1.5), DEADLY);
                    strike(crawler, arena.dummy(5.5, 1.5), DEADLY);
                    helper.assertValueEqual(parcels(arena).size(), 1, "parcels");
                })
                .thenExecuteFor(100, () -> {
                    var heading = passer.getNavigation().getTargetPos();
                    var parcel = parcels(arena).getFirst().blockPosition();
                    helper.assertFalse(heading != null && heading.closerThan(parcel, 1.5), "the monster walks to the parcel");
                })
                .thenExecute(() -> {
                    Vec3 parcel = parcels(arena).getFirst().position();
                    neighbour.setPos(parcel.add(3.8, 0, 0));
                    customer.setPos(parcel);
                })
                .thenWaitUntil(() -> helper.assertTrue(parcels(arena).isEmpty(), "nobody opened it"))
                .thenExecute(() -> {
                    helper.assertTrue(lost(customer) > 18, "the customer lost " + lost(customer));
                    helper.assertTrue(lost(neighbour) > 18, "the neighbour lost " + lost(neighbour));
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aParcelIsNoLootBoxThatAHopperCouldKeep(GameTestHelper helper) {
        FloorArena arena = called(helper, "unboxing_influencer");
        awake(helper, arena)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(5.5, 6.5), DEADLY))
                .thenExecute(() -> helper.assertFalse(arena.all(EntityTypes.ITEM).stream()
                        .anyMatch(item -> item.getItem().is(ArmsBench.stack("copper_loot_box").getItem())), "a real Loot Box lies there"))
                .thenExecute(() -> helper.assertValueEqual(parcels(arena).size(), 1, "parcels"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCuriousMonsterOpensTheParcel(GameTestHelper helper) {
        FloorArena arena = called(helper, "unboxing_influencer");
        ServerPlayer crawler = arena.crawler();
        Mob curious = sturdy(arena.monster(10.5, 6.5));
        awake(helper, arena)
                .thenExecute(() -> strike(crawler, arena.dummy(5.5, 6.5), DEADLY))
                .thenExecute(() -> helper.assertValueEqual(parcels(arena).size(), 1, "parcels"))
                .thenWaitUntil(() -> helper.assertTrue(lost(curious) > 5, "nobody opened it"))
                .thenExecute(() -> {
                    helper.assertTrue(parcels(arena).isEmpty(), "the parcel is still there");
                    crawler.setHealth(crawler.getMaxHealth());
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void threeParcelsAtMostAndTheyDisappear(GameTestHelper helper) {
        FloorArena arena = called(helper, "unboxing_influencer");
        awake(helper, arena)
                .thenExecute(() -> {
                    for (int i = 0; i < 5; i++) {
                        strike(arena.crawler(), arena.dummy(5.5 + i, 10.5), DEADLY);
                    }
                    helper.assertValueEqual(parcels(arena).size(), 3, "parcels");
                })
                .thenIdle(320)
                .thenExecute(() -> helper.assertTrue(parcels(arena).isEmpty(), "old parcels lie around"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void packingPeanutsHoldWhoeverOpensTheParcel(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unboxing_influencer", "packing_peanuts");
        Mob customer = sturdy(arena.dummy(6.5, 6.5));
        awake(helper, arena)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(5.5, 6.5), DEADLY))
                .thenWaitUntil(() -> helper.assertTrue(customer.hasEffect(Arms.DAZZLED), "it walks away"))
                .thenSucceed();
    }

    private static Mob guest(FloorArena arena, double x, double z) {
        Mob guest = sturdy(arena.monster(x, z));
        guest.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return guest;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aKillPullsTheOthersToTheDead(GameTestHelper helper) {
        FloorArena arena = called(helper, "overbearing_party_host");
        Mob guest = guest(arena, 11.5, 6.5);
        ServerPlayer friend = arena.companion(7.5, 10.5);
        Vec3 before = friend.position();
        awake(helper, arena).thenIdle(5)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(6.5, 6.5), DEADLY))
                .thenWaitUntil(() -> helper.assertTrue(arena.where(guest).x < 9.5, "the guest stays at " + arena.where(guest)))
                .thenExecute(() -> helper.assertValueEqual(friend.position(), before, "place of another Crawler"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void forTheGroupPhotoEverybodyHoldsStill(GameTestHelper helper) {
        FloorArena arena = grown(helper, "overbearing_party_host", "group_photo");
        Mob guest = guest(arena, 9.5, 6.5);
        awake(helper, arena)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(6.5, 6.5), DEADLY))
                .thenWaitUntil(() -> helper.assertTrue(guest.hasEffect(Arms.DAZZLED), "the picture is blurred"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void afterTheLastKillEverybodyIsThrownOut(GameTestHelper helper) {
        FloorArena arena = grown(helper, "overbearing_party_host", "everybody_out");
        Mob guest = guest(arena, 5.5, 8.5);
        awake(helper, arena).thenIdle(5)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(4.5, 6.5), DEADLY))
                .thenWaitUntil(() -> helper.assertTrue(guest.distanceTo(arena.crawler()) > 5, "the guest stays"))
                .thenExecute(() -> assertHurt(helper, guest))
                .thenSucceed();
    }
}
