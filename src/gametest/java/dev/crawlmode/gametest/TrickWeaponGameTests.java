package dev.crawlmode.gametest;

import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class TrickWeaponGameTests {
    private static final float DOWN_AT_A_MONSTER = 15;
    private static final int BEAT = 16;

    private TrickWeaponGameTests() {}

    private static ServerPlayer crawler(GameTestHelper helper, String weapon) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, weapon);
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        return crawler;
    }

    private static Mob asBoss(Mob monster) {
        monster.addTag(Bosses.MOB_TAG + "test");
        return monster;
    }

    @CrawlGameTest
    static void deadLiftBowlsOneMonsterIntoTheOthers(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "dead_lift");
        Mob ball = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        Mob pin = ArmsBench.tough(ArmsBench.monster(helper, 6, 4));
        Mob aside = ArmsBench.tough(ArmsBench.monster(helper, 4, 7));
        ArmsBench.use(crawler);
        helper.assertTrue(ball.getDeltaMovement().x > 1, "the monster was not thrown");
        helper.startSequence().thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(ball, pin)))
                .thenExecute(() -> {
                    helper.assertTrue(ArmsBench.lost(pin) > ArmsBench.lost(ball), "a pin takes more than the ball");
                    helper.assertValueEqual(ArmsBench.lost(aside), 0.0F, "harm to the monster aside");
                }).thenSucceed();
    }

    @CrawlGameTest
    static void deadLiftDoesNotThrowABoss(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "dead_lift");
        Mob boss = asBoss(ArmsBench.tough(ArmsBench.monster(helper, 4, 4)));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(boss));
        helper.assertTrue(boss.getDeltaMovement().horizontalDistance() < 0.1, "a Boss flies");
        helper.succeed();
    }

    @CrawlGameTest
    static void finalVerdictEndsAWeakMonsterAndIsReadyForTheNext(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "final_verdict");
        Mob weak = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        weak.setHealth(weak.getMaxHealth() * 0.29F);
        ArmsBench.use(crawler);
        helper.assertTrue(weak.isDeadOrDying(), "the weak monster lives");
        helper.assertFalse(ArmsBench.coolsDown(crawler), "cools down after a kill");
        weak.discard();
        Mob strong = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(strong));
        helper.assertTrue(strong.isAlive(), "a healthy monster died");
        helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
        helper.succeed();
    }

    @CrawlGameTest
    static void finalVerdictIsNeverFinalForABoss(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "final_verdict");
        Mob boss = asBoss(ArmsBench.tough(ArmsBench.monster(helper, 4, 4)));
        boss.setHealth(20);
        ArmsBench.use(crawler);
        helper.assertTrue(boss.isAlive() && boss.getHealth() < 20, "Boss health " + boss.getHealth());
        helper.succeed();
    }

    @CrawlGameTest(maxTicks = CreatureGameTests.PATIENCE)
    static void cuttingRemarkBreaksOffWhatAMonsterWindsUpFor(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "cutting_remark");
        CrawlCreature shaman = CreatureGameTests.onlyAbilities(CreatureGameTests.spawn(helper, "brass_constructs", Rank.SHAMAN, 6, 4));
        ArmsBench.tough(shaman);
        helper.onEachTick(() -> {
            crawler.setHealth(crawler.getMaxHealth());
            shaman.setTarget(crawler);
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(shaman.isWindingUp(), "it never winds up"))
                .thenExecute(() -> ArmsBench.use(crawler))
                .thenIdle(2)
                .thenExecuteFor(90, () -> helper.assertTrue(shaman.act().isEmpty(), "it does " + shaman.act()))
                .thenExecute(() -> ArmsBench.assertHurt(helper, List.of(shaman)))
                .thenWaitUntil(() -> helper.assertTrue(shaman.isWindingUp(), "it never speaks again"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void rainCheckLiftsTheCrawlerOutOfTheCrowd(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "rain_check");
        List<Mob> monsters = List.of(ArmsBench.monster(helper, 4, 4), ArmsBench.monster(helper, 1, 5));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, monsters);
        helper.assertTrue(crawler.getDeltaMovement().y > 0.8, "the Crawler stays on the ground");
        helper.assertTrue(crawler.hasEffect(MobEffects.SLOW_FALLING), "the Crawler would drop like a stone");
        helper.succeed();
    }

    @CrawlGameTest
    static void tradingPlacesSwapsCrawlerAndMonster(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "trading_places");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 6, 4));
        Vec3 here = crawler.position();
        Vec3 there = monster.position();
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            ArmsBench.assertHurt(helper, List.of(monster));
            helper.assertTrue(crawler.position().distanceTo(there) < 0.8, "the Crawler is at " + crawler.position());
            helper.assertTrue(monster.position().distanceTo(here) < 0.8, "the monster is at " + monster.position());
        });
    }

    @CrawlGameTest
    static void tradingPlacesLeavesABossWhereItIs(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "trading_places");
        Mob boss = asBoss(ArmsBench.tough(ArmsBench.monster(helper, 6, 4)));
        Vec3 here = crawler.position();
        ArmsBench.use(crawler);
        helper.startSequence().thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(boss))).thenIdle(2)
                .thenExecute(() -> helper.assertTrue(crawler.position().distanceTo(here) < 0.5, "the Crawler moved")).thenSucceed();
    }

    @CrawlGameTest
    static void looseCannonHurtsMostUpCloseAndKicksBack(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "loose_cannon");
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 6));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(near, far));
        helper.assertTrue(ArmsBench.lost(near) > ArmsBench.lost(far) + 3, ArmsBench.lost(near) + " and " + ArmsBench.lost(far));
        helper.assertTrue(crawler.getDeltaMovement().x < -0.8, "no recoil");
        helper.succeed();
    }

    @CrawlGameTest
    static void powerChordGrowsWithEveryNoteOnTheBeat(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "power_chord");
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(BEAT).thenExecute(() -> ArmsBench.use(crawler)).thenIdle(BEAT).thenExecute(() -> {
            helper.assertValueEqual(ArmsBench.lost(far), 0.0F, "harm before the third note");
            helper.assertFalse(ArmsBench.coolsDown(crawler), "cools down between the notes");
            ArmsBench.use(crawler);
            ArmsBench.assertHurt(helper, List.of(far));
            helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown after the chord");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void powerChordPunishesHurry(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "power_chord");
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(4).thenExecute(() -> {
            ArmsBench.use(crawler);
            helper.assertTrue(ArmsBench.coolsDown(crawler), "a wrong note goes unpunished");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void rightOfWayCallsATrainThatWarnsFirstAndRunsOverTheLineOnly(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "right_of_way");
        ArmsBench.turn(crawler, crawler.getYRot(), 0);
        ServerPlayer friend = ArmsBench.companion(helper, 5.5, 4.5);
        Mob ahead = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        Mob aside = ArmsBench.tough(ArmsBench.monster(helper, 4, 7));
        helper.setBlock(new BlockPos(6, 1, 4), Blocks.GLASS);
        helper.setBlock(new BlockPos(6, 2, 4), Blocks.GLASS);
        Mob behindTheWall = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        ArmsBench.use(crawler);
        helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
        helper.startSequence().thenExecuteFor(18, () -> helper.assertValueEqual(ArmsBench.lost(ahead), 0.0F, "harm before the train"))
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(ahead)))
                .thenIdle(15)
                .thenExecute(() -> {
                    helper.assertTrue(ArmsBench.lost(ahead) <= 15, "one train struck twice: " + ArmsBench.lost(ahead));
                    helper.assertValueEqual(ArmsBench.lost(aside), 0.0F, "harm beside the track");
                    helper.assertValueEqual(ArmsBench.lost(behindTheWall), 0.0F, "harm behind the wall");
                    helper.assertValueEqual(friend.getHealth(), friend.getMaxHealth(), "health of a Crawler on the track");
                }).thenSucceed();
    }

    @CrawlGameTest
    static void sinkingFeelingDragsMonstersTogether(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "sinking_feeling");
        ArmsBench.turn(crawler, crawler.getYRot(), 30);
        Mob one = ArmsBench.tough(ArmsBench.monster(helper, 5, 1));
        Mob other = ArmsBench.tough(ArmsBench.monster(helper, 5, 7));
        one.setNoAi(false);
        other.setNoAi(false);
        double apart = one.distanceTo(other);
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(one, other));
        helper.assertTrue(one.hasEffect(MobEffects.SLOWNESS) && other.hasEffect(MobEffects.SLOWNESS), "they walk freely");
        helper.succeedWhen(() -> helper.assertTrue(one.distanceTo(other) < apart * 0.6, "still " + one.distanceTo(other) + " apart"));
    }

    @CrawlGameTest
    static void sinkingFeelingNeitherMovesNorSlowsABoss(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "sinking_feeling");
        ArmsBench.turn(crawler, crawler.getYRot(), 30);
        Mob boss = asBoss(ArmsBench.tough(ArmsBench.monster(helper, 6, 6)));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(boss));
        helper.assertFalse(boss.hasEffect(MobEffects.SLOWNESS), "a Boss wades");
        helper.succeed();
    }

    @CrawlGameTest
    static void sinkingFeelingOpensUnderTheMonsterAimedAtAndNotFarBehindIt(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "sinking_feeling");
        ArmsBench.turn(crawler, crawler.getYRot(), 0);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(8, y, 4), Blocks.AIR);
        }
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 2, 4));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(near));
        helper.succeed();
    }

    @CrawlGameTest
    static void aBlockAtTheKneeDoesNotStopTheTrain(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "right_of_way");
        ArmsBench.turn(crawler, crawler.getYRot(), 0);
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.STONE);
        Mob beyond = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> ArmsBench.assertHurt(helper, List.of(beyond)));
    }
}
