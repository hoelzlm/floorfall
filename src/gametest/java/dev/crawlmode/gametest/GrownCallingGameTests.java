package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CallingGameTests.assertHurt;
import static dev.crawlmode.gametest.CallingGameTests.awake;
import static dev.crawlmode.gametest.CallingGameTests.called;
import static dev.crawlmode.gametest.CallingGameTests.choose;
import static dev.crawlmode.gametest.CallingGameTests.grown;
import static dev.crawlmode.gametest.CallingGameTests.lost;
import static dev.crawlmode.gametest.CallingGameTests.strike;
import static dev.crawlmode.gametest.CallingGameTests.sturdy;
import static dev.crawlmode.gametest.CallingGameTests.view;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.engine.calling.CallingView;
import dev.crawlmode.magic.Magic;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

final class GrownCallingGameTests {
    private static final float DEADLY = 1000;
    private static final int PUNCH_RECOVERY = 12;

    private GrownCallingGameTests() {}

    private static GameTestSequence thrownByABlast(GameTestHelper helper, FloorArena arena) {
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("short_fuse"));
        crawler.setXRot(80);
        return awake(helper, arena)
                .thenExecute(() -> ArmsBench.use(crawler))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getDeltaMovement().y > 0.5, "the Crawler was not thrown"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSteepTicketGoesUp(GameTestHelper helper) {
        FloorArena arena = grown(helper, "human_cannonball", "steep_ticket");
        thrownByABlast(helper, arena)
                .thenExecute(() -> helper.assertTrue(arena.crawler().getDeltaMovement().y > 2 * arena.crawler().getDeltaMovement().x,
                        "thrown to " + arena.crawler().getDeltaMovement()))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSkippingStoneLandsThreeTimes(GameTestHelper helper) {
        FloorArena arena = grown(helper, "human_cannonball", "skipping_stone");
        ServerPlayer crawler = arena.crawler();
        thrownByABlast(helper, arena).thenExecute(() -> {
            for (int landing = 1; landing <= 3; landing++) {
                crawler.setDeltaMovement(Vec3.ZERO);
                crawler.causeFallDamage(6, 1, crawler.damageSources().fall());
                helper.assertValueEqual(crawler.getDeltaMovement().y > 0.5, landing < 3, "a bounce after landing " + landing);
            }
        }).thenSucceed();
    }

    private static void blowUp(FloorArena arena, Mob monster) {
        monster.hurtServer(arena.level(), arena.level().damageSources().source(Arms.BLAST_DAMAGE, arena.crawler()), DEADLY);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void comeCloserPullsTheOthersIn(GameTestHelper helper) {
        FloorArena arena = grown(helper, "party_popper", "come_closer");
        Mob other = sturdy(arena.monster(9.5, 6.5));
        other.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        awake(helper, arena).thenIdle(5)
                .thenExecute(() -> blowUp(arena, arena.dummy(5.5, 6.5)))
                .thenWaitUntil(() -> helper.assertTrue(arena.where(other).x < 8.5, "it stays at " + arena.where(other)))
                .thenWaitUntil(() -> assertHurt(helper, other))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aLongFuseTakesItsTime(GameTestHelper helper) {
        FloorArena arena = grown(helper, "party_popper", "long_fuse");
        Mob other = sturdy(arena.dummy(11.5, 6.5));
        awake(helper, arena)
                .thenExecute(() -> blowUp(arena, arena.dummy(5.5, 6.5)))
                .thenExecuteFor(40, () -> helper.assertValueEqual(lost(other), 0.0, "harm before the fuse burnt down"))
                .thenWaitUntil(() -> assertHurt(helper, other))
                .thenSucceed();
    }

    private static GameTestSequence punches(GameTestHelper helper, FloorArena arena, Mob monster, double[] harm) {
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        GameTestSequence sequence = awake(helper, arena).thenIdle(PUNCH_RECOVERY);
        for (int i = 0; i < harm.length; i++) {
            int punch = i;
            sequence.thenExecute(() -> {
                double before = lost(monster);
                crawler.attack(monster);
                harm[punch] = lost(monster) - before;
            }).thenIdle(PUNCH_RECOVERY);
        }
        return sequence;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aHaymakerIsTheSeventhPunch(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unlicensed_boxer", "haymaker");
        double[] harm = new double[7];
        punches(helper, arena, sturdy(arena.dummy(4.5, 6.5)), harm)
                .thenExecute(() -> {
                    helper.assertTrue(harm[3] < 1.5 * harm[0], "the fourth punch did " + harm[3]);
                    helper.assertTrue(harm[6] > 4 * harm[0], "the seventh punch did " + harm[6] + ", the first " + harm[0]);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aRevolvingDoorHitsEverybodyAround(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unlicensed_boxer", "revolving_door");
        Mob behind = sturdy(arena.dummy(0.5, 6.5));
        punches(helper, arena, sturdy(arena.dummy(4.5, 6.5)), new double[2])
                .thenExecute(() -> helper.assertValueEqual(lost(behind), 0.0, "harm behind before the third punch"))
                .thenExecute(() -> arena.crawler().attack(arena.all(EntityTypes.HUSK).stream()
                        .filter(monster -> lost(monster) > 0).findFirst().orElseThrow()))
                .thenWaitUntil(() -> assertHurt(helper, behind))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aKillMakesWitnessesForget(GameTestHelper helper) {
        FloorArena arena = grown(helper, "professional_stranger", "never_here");
        Mob witness = sturdy(arena.dummy(6.5, 6.5));
        witness.setTarget(arena.crawler());
        double noticed = ArmsBench.blow(arena.crawler(), witness);
        strike(arena.crawler(), arena.dummy(4.5, 6.5), DEADLY);
        helper.assertTrue(witness.getTarget() == null, "the witness remembers");
        double surprise = ArmsBench.blow(arena.crawler(), witness);
        helper.assertTrue(surprise > 1.8 * noticed && surprise < 2.4 * noticed, noticed + ", then " + surprise);
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aGrandEntranceHurtsFiveTimesAsMuch(GameTestHelper helper) {
        FloorArena arena = grown(helper, "professional_stranger", "grand_entrance");
        Mob monster = sturdy(arena.dummy(4.5, 6.5));
        double first = ArmsBench.blow(arena.crawler(), monster);
        double second = ArmsBench.blow(arena.crawler(), monster);
        helper.assertTrue(first > 4 * second, first + ", then " + second);
        helper.succeed();
    }

    private static void houndsAfterEightKills(GameTestHelper helper, String improvement, int hounds) {
        FloorArena arena = grown(helper, "overbooked_dog_sitter", improvement);
        awake(helper, arena)
                .thenExecute(() -> {
                    for (int i = 0; i < 8; i++) {
                        strike(arena.crawler(), arena.dummy(5.5, 1.5 + 1.5 * i), DEADLY);
                    }
                })
                .thenWaitUntil(() -> helper.assertValueEqual(arena.all(Magic.HOUND.get()).size(), hounds, "hounds"))
                .thenExecuteFor(20, () -> helper.assertValueEqual(arena.all(Magic.HOUND.get()).size(), hounds, "hounds"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void oneGoodDogStaysAlone(GameTestHelper helper) {
        houndsAfterEightKills(helper, "one_good_dog", 1);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aPuppyClassHasSevenPuppies(GameTestHelper helper) {
        houndsAfterEightKills(helper, "puppy_class", 7);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aStubbornPatientHealsLateButALot(GameTestHelper helper) {
        FloorArena arena = grown(helper, "difficult_patient", "stubborn_recovery");
        ServerPlayer crawler = arena.crawler();
        Mob monster = sturdy(arena.dummy(4.5, 6.5));
        crawler.setHealth(0.35F * crawler.getMaxHealth());
        float before = crawler.getHealth();
        ArmsBench.blow(crawler, monster);
        helper.assertValueEqual(crawler.getHealth(), before, "health of a patient who is only badly hurt");
        crawler.setHealth(2);
        double harm = ArmsBench.blow(crawler, monster);
        helper.assertTrue(crawler.getHealth() - 2 > 0.4 * harm, "only " + (crawler.getHealth() - 2) + " of " + harm + " came back");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBadInfluenceHitsHarderAndHealsNothing(GameTestHelper helper) {
        FloorArena arena = grown(helper, "difficult_patient", "bad_influence");
        ServerPlayer crawler = arena.crawler();
        Mob monster = sturdy(arena.dummy(4.5, 6.5));
        double healthy = ArmsBench.blow(crawler, monster);
        crawler.setHealth(4);
        double hurt = ArmsBench.blow(crawler, monster);
        helper.assertTrue(hurt > 1.4 * healthy, healthy + " in good shape, " + hurt + " badly hurt");
        helper.assertValueEqual(crawler.getHealth(), 4F, "health");
        helper.succeed();
    }

    private static void shoot(FloorArena arena) {
        Arrow arrow = new Arrow(arena.level(), arena.crawler(), new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        arrow.shootFromRotation(arena.crawler(), 0, arena.crawler().getYRot(), 0, 3, 0);
        arena.level().addFreshEntity(arrow);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aPubStoryHasMoreThanTwoBounces(GameTestHelper helper) {
        FloorArena arena = grown(helper, "trick_shot_uncle", "pub_story");
        List<Mob> monsters = List.of(sturdy(arena.dummy(6.5, 6.5)), sturdy(arena.dummy(8.5, 10.5)), sturdy(arena.dummy(8.5, 2.5)),
                sturdy(arena.dummy(12.5, 2.5)), sturdy(arena.dummy(12.5, 10.5)));
        awake(helper, arena).thenExecute(() -> shoot(arena))
                .thenWaitUntil(() -> monsters.forEach(monster -> assertHurt(helper, monster)))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCalledShotBouncesToTheHealthiest(GameTestHelper helper) {
        FloorArena arena = grown(helper, "trick_shot_uncle", "called_shot");
        sturdy(arena.dummy(6.5, 6.5));
        Mob weakButClose = arena.dummy(7.5, 9.5);
        Mob healthiest = sturdy(arena.dummy(11.5, 2.5));
        awake(helper, arena).thenExecute(() -> shoot(arena))
                .thenWaitUntil(() -> assertHurt(helper, healthiest))
                .thenExecuteFor(20, () -> helper.assertValueEqual(lost(weakButClose), 0.0, "harm to the closest monster"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMatineeNeedsTwoKills(GameTestHelper helper) {
        FloorArena arena = grown(helper, "scene_stealer", "matinee");
        Mob witness = arena.monster(8.5, 6.5);
        awake(helper, arena)
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(5.5, 4.5), DEADLY))
                .thenExecuteFor(5, () -> helper.assertFalse(witness.hasEffect(Magic.STAGE_FRIGHT), "frightened by one kill"))
                .thenExecute(() -> strike(arena.crawler(), arena.dummy(5.5, 8.5), DEADLY))
                .thenWaitUntil(() -> helper.assertTrue(witness.hasEffect(Magic.STAGE_FRIGHT), "the witness is calm"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aStandingOvationHoldsTheRoom(GameTestHelper helper) {
        FloorArena arena = grown(helper, "scene_stealer", "standing_ovation");
        Mob witness = arena.dummy(8.5, 6.5);
        awake(helper, arena)
                .thenExecute(() -> {
                    for (int i = 0; i < 5; i++) {
                        strike(arena.crawler(), arena.dummy(5.5, 2.5 + 2 * i), DEADLY);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(witness.hasEffect(Arms.DAZZLED), "it does not care"))
                .thenExecute(() -> helper.assertFalse(witness.hasEffect(Magic.STAGE_FRIGHT), "it runs"))
                .thenSucceed();
    }

    private static GameTestSequence eat(GameTestHelper helper, FloorArena arena) {
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PUMPKIN_PIE));
        return awake(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(crawler.canEat(false), "the eater is full"))
                .thenExecute(() -> ArmsBench.use(crawler));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void hiccupsComeThreeMoreTimes(GameTestHelper helper) {
        FloorArena arena = grown(helper, "competitive_eater", "hiccups");
        Mob monster = sturdy(arena.dummy(5.5, 6.5));
        double[] first = new double[1];
        eat(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, monster))
                .thenExecute(() -> first[0] = lost(monster)).thenIdle(140)
                .thenExecute(() -> helper.assertTrue(Math.abs(lost(monster) - 4 * first[0]) < 0.5, first[0] + " at first, "
                        + lost(monster) + " in the end"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMegaphoneBurpsFarAhead(GameTestHelper helper) {
        FloorArena arena = grown(helper, "competitive_eater", "megaphone");
        Mob far = sturdy(arena.dummy(12.5, 6.5));
        Mob beside = sturdy(arena.dummy(2.5, 9.5));
        eat(helper, arena)
                .thenWaitUntil(() -> helper.assertTrue(lost(far) > 8, "the burp did " + lost(far)))
                .thenExecute(() -> helper.assertValueEqual(lost(beside), 0.0, "harm beside the eater"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCallingGrowsOnFloorSixUnderATruce(GameTestHelper helper) {
        ServerPlayer crawler = called(helper, "sore_loser").crawler();
        helper.startSequence()
                .thenExecute(() -> Crawls.visitFloor(crawler, 6))
                .thenWaitUntil(() -> helper.assertTrue(view(crawler) instanceof CallingView.Growing, "no improvement on offer"))
                .thenExecute(() -> {
                    Mob monster = EntityTypes.HUSK.create(crawler.level(), EntitySpawnReason.COMMAND);
                    crawler.damageCooldownTime = 0;
                    helper.assertFalse(crawler.hurtServer(crawler.level(), crawler.damageSources().mobAttack(monster), 1), "hurt while choosing");
                    helper.assertFalse(strike(crawler, monster, 1), "a choosing Crawler hurt a monster");
                    choose(crawler, "long_list");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(view(crawler), new CallingView.Grown("sore_loser", "long_list"), "Calling"))
                .thenExecute(() -> {
                    Mob monster = EntityTypes.HUSK.create(crawler.level(), EntitySpawnReason.COMMAND);
                    helper.assertTrue(strike(crawler, monster, 1), "the truce goes on");
                })
                .thenSucceed();
    }
}
