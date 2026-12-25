package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CallingGameTests.assertHurt;
import static dev.crawlmode.gametest.CallingGameTests.awake;
import static dev.crawlmode.gametest.CallingGameTests.called;
import static dev.crawlmode.gametest.CallingGameTests.grown;
import static dev.crawlmode.gametest.CallingGameTests.lost;
import static dev.crawlmode.gametest.CallingGameTests.strike;
import static dev.crawlmode.gametest.CallingGameTests.sturdy;

import dev.crawlmode.arms.Arms;
import dev.crawlmode.magic.Magic;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

final class BlowCallingGameTests {
    private static final int SETTLED = 12;

    private BlowCallingGameTests() {}

    private static Mob beside(FloorArena arena) {
        return sturdy(arena.dummy(4.5, 6.5));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aFireInspectorsFireJumpsFromMonsterToMonsterOnly(GameTestHelper helper) {
        FloorArena arena = called(helper, "retired_fire_inspector");
        ServerPlayer friend = arena.companion(4.5, 8.5);
        Wolf pet = arena.pet(5.5, 8.5);
        Mob first = beside(arena);
        Mob next = sturdy(arena.dummy(6.5, 6.5));
        Mob far = sturdy(arena.dummy(12.5, 6.5));
        awake(helper, arena)
                .thenExecute(() -> strike(arena.crawler(), first, 1))
                .thenExecute(() -> helper.assertTrue(first.isOnFire(), "the blow lit nothing"))
                .thenWaitUntil(() -> helper.assertTrue(next.isOnFire(), "the fire did not jump"))
                .thenExecuteFor(40, () -> {
                    helper.assertFalse(far.isOnFire(), "the fire jumped too far");
                    helper.assertFalse(friend.isOnFire() || pet.isOnFire(), "a friend burns");
                })
                .thenWaitUntil(() -> helper.assertFalse(first.isOnFire() || next.isOnFire(), "they pass the fire back and forth"))
                .thenExecuteFor(40, () -> helper.assertFalse(first.isOnFire() || next.isOnFire(), "it burns again"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aFlashoverSpendsTheFireAllAtOnce(GameTestHelper helper) {
        FloorArena arena = grown(helper, "retired_fire_inspector", "flashover");
        Mob burning = beside(arena);
        Mob near = sturdy(arena.dummy(6.5, 6.5));
        strike(arena.crawler(), burning, 1);
        helper.assertTrue(burning.isOnFire(), "the blow lit nothing");
        burning.damageCooldownTime = 0;
        strike(arena.crawler(), burning, 1);
        helper.assertFalse(burning.isOnFire(), "it still burns");
        helper.assertTrue(lost(burning) > 10 && lost(near) > 8, lost(burning) + " and " + lost(near) + " beside it");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theBurningPanicAtASmokeAlarm(GameTestHelper helper) {
        FloorArena arena = grown(helper, "retired_fire_inspector", "smoke_alarm");
        Mob monster = beside(arena);
        strike(arena.crawler(), monster, 1);
        helper.assertTrue(monster.hasEffect(Magic.STAGE_FRIGHT), "it burns and stays calm");
        helper.succeed();
    }

    private static double blowInTheAir(ServerPlayer crawler, Mob monster) {
        crawler.setOnGround(false);
        return ArmsBench.blow(crawler, monster);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBlowInMidAirHurtsMoreAndThrowsYouUp(GameTestHelper helper) {
        FloorArena arena = called(helper, "trampoline_instructor");
        ServerPlayer crawler = arena.crawler();
        Mob monster = beside(arena);
        crawler.setOnGround(true);
        double standing = ArmsBench.blow(crawler, monster);
        crawler.setDeltaMovement(0, -1, 0);
        double flying = blowInTheAir(crawler, monster);
        helper.assertTrue(flying > 1.4 * standing, flying + " in mid-air, " + standing + " standing");
        helper.assertTrue(crawler.getDeltaMovement().y > 0.5, "not thrown up");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aTripleTwistCountsTheBlowsWithoutALanding(GameTestHelper helper) {
        FloorArena arena = grown(helper, "trampoline_instructor", "triple_twist");
        Mob monster = beside(arena);
        double first = blowInTheAir(arena.crawler(), monster);
        double second = blowInTheAir(arena.crawler(), monster);
        helper.assertTrue(second > 1.15 * first, first + ", then " + second);
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anElbowDropPinsTheMonster(GameTestHelper helper) {
        FloorArena arena = grown(helper, "trampoline_instructor", "elbow_drop");
        Mob monster = beside(arena);
        blowInTheAir(arena.crawler(), monster);
        helper.assertTrue(monster.hasEffect(Arms.DAZZLED), "it stands up at once");
        helper.assertTrue(arena.crawler().getDeltaMovement().y < 0, "the Crawler bounced");
        helper.succeed();
    }

    private static GameTestSequence behindAShield(GameTestHelper helper, FloorArena arena, Mob attacker) {
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        return awake(helper, arena)
                .thenExecute(() -> ArmsBench.use(crawler)).thenIdle(SETTLED)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.isBlocking(), "the shield is not up");
                    ArmsBench.strikeBack(crawler, attacker, 10);
                    ArmsBench.assertUnhurt(helper, crawler);
                });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aDoormatPaysBackWhatTheShieldStopped(GameTestHelper helper) {
        FloorArena arena = called(helper, "professional_doormat");
        Mob ahead = beside(arena);
        Mob behind = sturdy(arena.dummy(0.5, 6.5));
        behindAShield(helper, arena, ahead)
                .thenExecuteFor(5, () -> helper.assertValueEqual(lost(ahead), 0.0, "harm while the shield is up"))
                .thenExecute(() -> arena.crawler().stopUsingItem())
                .thenWaitUntil(() -> helper.assertTrue(lost(ahead) > 8, "only " + lost(ahead) + " came back"))
                .thenExecute(() -> helper.assertValueEqual(lost(behind), 0.0, "harm behind the Crawler"))
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(lost(ahead) < 14, "paid twice: " + lost(ahead)))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aStronglyWordedReplyWaitsForTheNextBlow(GameTestHelper helper) {
        FloorArena arena = grown(helper, "professional_doormat", "strongly_worded_reply");
        Mob monster = beside(arena);
        behindAShield(helper, arena, monster)
                .thenExecute(() -> arena.crawler().stopUsingItem()).thenIdle(5)
                .thenExecute(() -> {
                    helper.assertValueEqual(lost(monster), 0.0, "harm by lowering the shield");
                    double first = ArmsBench.blow(arena.crawler(), monster);
                    double second = ArmsBench.blow(arena.crawler(), monster);
                    helper.assertTrue(first > second + 10, first + ", then " + second);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aWelcomeMatCallsTheMonstersButNoBoss(GameTestHelper helper) {
        FloorArena arena = grown(helper, "professional_doormat", "welcome_mat");
        Mob monster = arena.dummy(9.5, 6.5);
        Mob boss = arena.boss(9.5, 9.5);
        arena.crawler().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        awake(helper, arena)
                .thenExecute(() -> ArmsBench.use(arena.crawler()))
                .thenWaitUntil(() -> helper.assertTrue(monster.getTarget() == arena.crawler(), "nobody comes"))
                .thenExecute(() -> helper.assertTrue(boss.getTarget() == null, "the Boss comes too"))
                .thenSucceed();
    }

    private static double blowWith(ServerPlayer crawler, Mob monster, ItemLike weapon) {
        crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        return ArmsBench.blow(crawler, monster);
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anotherWeaponEachTimeHurtsMore(GameTestHelper helper) {
        FloorArena arena = called(helper, "indecisive_knight");
        ServerPlayer crawler = arena.crawler();
        Mob monster = beside(arena);
        double[] blows = new double[4];
        awake(helper, arena)
                .thenExecute(() -> blows[0] = blowWith(crawler, monster, Items.IRON_AXE)).thenIdle(1)
                .thenExecute(() -> blows[1] = blowWith(crawler, monster, Items.IRON_SHOVEL)).thenIdle(1)
                .thenExecute(() -> blows[2] = blowWith(crawler, monster, Items.IRON_AXE)).thenIdle(1)
                .thenExecute(() -> {
                    blows[3] = blowWith(crawler, monster, Items.IRON_AXE);
                    helper.assertTrue(blows[1] > 1.2 * blows[0] && blows[2] > 1.1 * blows[1], blows[0] + ", " + blows[1] + ", " + blows[2]);
                    helper.assertTrue(Math.abs(blows[3] - blows[0]) < 0.1, "the same weapon twice did " + blows[3]);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theFourthDifferentWeaponHitsEverybodyAround(GameTestHelper helper) {
        FloorArena arena = grown(helper, "indecisive_knight", "full_drawer");
        ServerPlayer crawler = arena.crawler();
        Mob monster = beside(arena);
        Mob other = sturdy(arena.dummy(2.5, 9.5));
        awake(helper, arena)
                .thenExecute(() -> blowWith(crawler, monster, Items.IRON_AXE)).thenIdle(1)
                .thenExecute(() -> blowWith(crawler, monster, Items.IRON_SHOVEL)).thenIdle(1)
                .thenExecute(() -> blowWith(crawler, monster, Items.IRON_PICKAXE)).thenIdle(3)
                .thenExecute(() -> {
                    helper.assertValueEqual(lost(other), 0.0, "harm before the fourth weapon");
                    blowWith(crawler, monster, Items.IRON_HOE);
                })
                .thenWaitUntil(() -> assertHurt(helper, other))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aQuickChangeReadiesTheSwing(GameTestHelper helper) {
        FloorArena arena = grown(helper, "indecisive_knight", "quick_change");
        ServerPlayer crawler = arena.crawler();
        Mob monster = beside(arena);
        double[] usual = new double[1];
        awake(helper, arena)
                .thenIdle(SETTLED)
                .thenExecute(() -> usual[0] = crawler.getAttributeValue(Attributes.ATTACK_SPEED))
                .thenExecute(() -> crawler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE)))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getAttributeValue(Attributes.ATTACK_SPEED) > 20, "the axe is slow"))
                .thenExecute(() -> {
                    ArmsBench.blow(crawler, monster);
                    helper.assertTrue(crawler.getAttributeValue(Attributes.ATTACK_SPEED) <= usual[0], "the axe stays quick");
                })
                .thenSucceed();
    }

    private static GameTestSequence drink(GameTestHelper helper, FloorArena arena) {
        ServerPlayer crawler = arena.crawler();
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("wallflower"));
        return awake(helper, arena)
                .thenExecute(() -> ArmsBench.use(crawler))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getMainHandItem().isEmpty(), "still drinking"));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aPotionLeavesThreeBottlesToBreak(GameTestHelper helper) {
        FloorArena arena = called(helper, "unlicensed_mixologist");
        ServerPlayer crawler = arena.crawler();
        Mob monster = beside(arena);
        double sober = ArmsBench.blow(crawler, monster);
        drink(helper, arena).thenExecute(() -> {
            for (int i = 0; i < 3; i++) {
                double blow = ArmsBench.blow(crawler, monster);
                helper.assertTrue(blow > sober + 4, "bottle " + i + " did " + blow + ", a blow " + sober);
            }
            helper.assertTrue(monster.hasEffect(Arms.DAZZLED), "the head is made of stone");
            double fourth = ArmsBench.blow(crawler, monster);
            helper.assertTrue(fourth < sober + 1, "a fourth bottle: " + fourth);
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBottleOnTheRocksCutsTheNeighbours(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unlicensed_mixologist", "on_the_rocks");
        Mob monster = beside(arena);
        Mob neighbour = sturdy(arena.dummy(6.5, 6.5));
        drink(helper, arena).thenExecute(() -> {
            ArmsBench.blow(arena.crawler(), monster);
            assertHurt(helper, neighbour);
            ArmsBench.assertUnhurt(helper, arena.crawler());
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void bottlesOfATableServiceFlyByThemselves(GameTestHelper helper) {
        FloorArena arena = grown(helper, "unlicensed_mixologist", "table_service");
        Mob far = sturdy(arena.dummy(11.5, 6.5));
        double[] harm = new double[1];
        drink(helper, arena)
                .thenWaitUntil(() -> assertHurt(helper, far)).thenIdle(40)
                .thenExecute(() -> harm[0] = lost(far)).thenIdle(30)
                .thenExecute(() -> helper.assertValueEqual(lost(far), harm[0], "harm after the last bottle"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anOpenRelationshipDragsFourMonstersAlong(GameTestHelper helper) {
        FloorArena arena = grown(helper, "clingy_ex", "open_relationship");
        ServerPlayer crawler = arena.crawler();
        crawler.setPermanentlyInvulnerable(true);
        List<Mob> monsters = IntStream.range(0, 4).mapToObj(i -> sturdy(arena.monster(4.5, 3.5 + 2 * i))).toList();
        monsters.forEach(monster -> monster.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0));
        awake(helper, arena)
                .thenExecute(() -> monsters.forEach(monster -> strike(crawler, monster, 1))).thenIdle(10)
                .thenExecute(() -> IntStream.range(0, monsters.size())
                        .forEach(i -> monsters.get(i).setPos(crawler.position().add(9, 0, 2 * i - 3))))
                .thenWaitUntil(() -> monsters.forEach(monster -> helper.assertTrue(monster.distanceTo(crawler) < 7,
                        "one stays " + monster.distanceTo(crawler) + " away")))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aTiedMonsterIsDraggedAlong(GameTestHelper helper) {
        FloorArena arena = called(helper, "clingy_ex");
        ServerPlayer crawler = arena.crawler();
        Mob monster = sturdy(arena.monster(4.5, 6.5));
        monster.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        double[] atFirst = new double[1];
        awake(helper, arena)
                .thenExecute(() -> strike(crawler, monster, 1)).thenIdle(10)
                .thenExecute(() -> {
                    atFirst[0] = lost(monster);
                    monster.setPos(crawler.position().add(9, 0, 0));
                })
                .thenWaitUntil(() -> helper.assertTrue(monster.distanceTo(crawler) < 6, "it stays away"))
                .thenExecute(() -> helper.assertTrue(lost(monster) > atFirst[0] + 2, "it was dragged gently"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void crouchingPullsALongStringIn(GameTestHelper helper) {
        FloorArena arena = grown(helper, "clingy_ex", "long_distance");
        ServerPlayer crawler = arena.crawler();
        Mob monster = sturdy(arena.monster(10.5, 6.5));
        monster.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        awake(helper, arena)
                .thenExecute(() -> strike(crawler, monster, 1)).thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(monster.distanceTo(crawler) > 6, "pulled without a reason");
                    crawler.setShiftKeyDown(true);
                })
                .thenWaitUntil(() -> helper.assertTrue(monster.distanceTo(crawler) < 5, "the string did not pull"))
                .thenExecute(() -> assertHurt(helper, monster))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aFrozenMonsterShattersAndHurtsItsNeighbour(GameTestHelper helper) {
        FloorArena arena = called(helper, "discontinued_ice_cream_vendor");
        ServerPlayer crawler = arena.crawler();
        Mob frozen = beside(arena);
        Mob neighbour = sturdy(arena.dummy(6.5, 6.5));
        awake(helper, arena).thenExecute(() -> {
            ArmsBench.spell(crawler, frozen, 1);
            helper.assertTrue(frozen.hasEffect(Arms.DAZZLED), "the Spell froze nothing");
            ArmsBench.blow(crawler, frozen);
            helper.assertFalse(frozen.hasEffect(Arms.DAZZLED), "the ice holds");
        }).thenWaitUntil(() -> assertHurt(helper, neighbour))
                .thenExecute(() -> {
                    ArmsBench.spell(crawler, frozen, 1);
                    helper.assertFalse(frozen.hasEffect(Arms.DAZZLED), "frozen again at once");
                    helper.assertFalse(neighbour.hasEffect(Arms.DAZZLED), "splinters froze it");
                }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aDoubleScoopFreezesTheNeighbour(GameTestHelper helper) {
        FloorArena arena = grown(helper, "discontinued_ice_cream_vendor", "double_scoop");
        Mob frozen = beside(arena);
        Mob neighbour = sturdy(arena.dummy(6.5, 6.5));
        awake(helper, arena).thenExecute(() -> {
            ArmsBench.spell(arena.crawler(), frozen, 1);
            ArmsBench.blow(arena.crawler(), frozen);
        }).thenWaitUntil(() -> helper.assertTrue(neighbour.hasEffect(Arms.DAZZLED), "only one serving")).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBrainFreezeSurvivesABlow(GameTestHelper helper) {
        FloorArena arena = grown(helper, "discontinued_ice_cream_vendor", "brain_freeze");
        Mob frozen = beside(arena);
        ArmsBench.spell(arena.crawler(), frozen, 1);
        ArmsBench.blow(arena.crawler(), frozen);
        helper.assertTrue(frozen.hasEffect(Arms.DAZZLED), "the ice broke");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aLongListKeepsFourNamesAtASmallerPrice(GameTestHelper helper) {
        FloorArena arena = grown(helper, "sore_loser", "long_list");
        ServerPlayer crawler = arena.crawler();
        List<Mob> culprits = IntStream.range(0, 4).mapToObj(i -> sturdy(arena.dummy(4.5, 2.5 + 2 * i))).toList();
        Mob bystander = sturdy(arena.dummy(6.5, 6.5));
        ArmsBench.strikeBack(crawler, culprits.getFirst(), 6);
        double lostToTheFirst = crawler.getMaxHealth() - crawler.getHealth();
        culprits.stream().skip(1).forEach(culprit -> ArmsBench.strikeBack(crawler, culprit, 1));
        double onBystander = ArmsBench.blow(crawler, bystander);
        culprits.forEach(culprit -> {
            double harm = ArmsBench.blow(crawler, culprit);
            helper.assertTrue(harm > 1.1 * onBystander && harm < 1.3 * onBystander, harm + " and " + onBystander);
        });
        double hurt = crawler.getHealth();
        culprits.getFirst().damageCooldownTime = 0;
        strike(crawler, culprits.getFirst(), 1000);
        double share = (crawler.getHealth() - hurt) / lostToTheFirst;
        helper.assertTrue(share > 0.2 && share < 0.4, share + " of the health came back");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aSoreLoserHitsTheCulpritHarderAndGetsHealthBack(GameTestHelper helper) {
        FloorArena arena = called(helper, "sore_loser");
        ServerPlayer crawler = arena.crawler();
        Mob culprit = beside(arena);
        Mob bystander = sturdy(arena.dummy(4.5, 8.5));
        ArmsBench.strikeBack(crawler, culprit, 8);
        double hurt = crawler.getHealth();
        double onCulprit = ArmsBench.blow(crawler, culprit);
        double onBystander = ArmsBench.blow(crawler, bystander);
        helper.assertTrue(onCulprit > 1.3 * onBystander, onCulprit + " and " + onBystander);
        strike(crawler, bystander, 1000);
        helper.assertValueEqual((double) crawler.getHealth(), hurt, "health after the wrong death");
        culprit.damageCooldownTime = 0;
        strike(crawler, culprit, 1000);
        double back = crawler.getHealth() - hurt;
        helper.assertTrue(back > 2.5 && back < 5, back + " health came back");
        helper.succeed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void inADuelTheOthersHurtLess(GameTestHelper helper) {
        FloorArena arena = grown(helper, "sore_loser", "pistols_at_dawn");
        ServerPlayer crawler = arena.crawler();
        Mob enemy = beside(arena);
        Mob other = sturdy(arena.dummy(4.5, 8.5));
        ArmsBench.strikeBack(crawler, enemy, 4);
        double byEnemy = crawler.getMaxHealth() - crawler.getHealth();
        ArmsBench.strikeBack(crawler, other, 4);
        double byOther = crawler.getMaxHealth() - crawler.getHealth() - byEnemy;
        helper.assertTrue(byOther < 0.75 * byEnemy, byEnemy + " by the enemy, " + byOther + " by another");
        helper.succeed();
    }
}
