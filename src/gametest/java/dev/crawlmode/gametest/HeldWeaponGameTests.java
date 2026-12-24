package dev.crawlmode.gametest;

import dev.crawlmode.arms.Arms;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class HeldWeaponGameTests {
    private static final float DOWN_AT_A_MONSTER = 12;
    private static final float SOUTH = 0;
    private static final int RAISED = 6;

    private HeldWeaponGameTests() {}

    @CrawlGameTest
    static void personalSpaceStabsWhateverComesNear(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "personal_space");
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        Mob late = ArmsBench.tough(ArmsBench.monster(helper, 1, 7));
        Vec3 before = near.position();
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(8).thenExecute(() -> {
            ArmsBench.assertHurt(helper, List.of(near));
            helper.assertTrue(near.getX() > before.x + 0.5, "the monster was not shoved back");
            helper.assertValueEqual(ArmsBench.lost(late), 0.0F, "harm to the monster behind");
            late.snapTo(helper.absoluteVec(new Vec3(5.5, 1, 4.5)));
        }).thenIdle(4).thenExecute(() -> {
            ArmsBench.assertHurt(helper, List.of(late));
            helper.assertFalse(ArmsBench.coolsDown(crawler), "cools down while it is held");
            crawler.releaseUsingItem();
            helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void personalSpaceLetsGoByItself(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "personal_space");
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(60).thenExecute(() -> helper.assertTrue(crawler.isUsingItem(), "let go too early"))
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.coolsDown(crawler) && !crawler.isUsingItem(), "still held"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void leavingWithAHeldWeaponStillCostsTheCooldown(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "personal_space");
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(RAISED).thenExecute(() -> {
            ServerPlayer back = MockCrawlers.rejoin(helper, crawler);
            helper.assertTrue(back.getCooldowns().isOnCooldown(ArmsBench.stack("personal_space")), "the cooldown is gone");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void talkToTheHandTurnsAHitAgainstItsOwner(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "talk_to_the_hand");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            ArmsBench.strikeBack(crawler, monster, 8);
            ArmsBench.assertUnhurt(helper, crawler);
            helper.assertTrue(ArmsBench.lost(monster) > 10, "the monster lost only " + ArmsBench.lost(monster));
            helper.assertTrue(monster.hasEffect(MobEffects.SLOWNESS), "the monster is not dazed");
        }).thenWaitUntil(() -> helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown")).thenExecute(() -> {
            ArmsBench.strikeBack(crawler, monster, 8);
            helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "still parrying");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void talkToTheHandDoesNothingAgainstAHitFromBehind(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "talk_to_the_hand");
        Mob behind = ArmsBench.monster(helper, 1, 4);
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            ArmsBench.strikeBack(crawler, behind, 8);
            helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "parried a hit from behind");
            helper.assertValueEqual(ArmsBench.lost(behind), 0.0F, "harm to the monster behind");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void doorPolicyBlocksAndThenThrowsMonstersAgainstTheWall(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "door_policy");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(RAISED).thenExecute(() -> {
            ArmsBench.strikeBack(crawler, monster, 8);
            ArmsBench.assertUnhurt(helper, crawler);
            crawler.releaseUsingItem();
            helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
        }).thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(monster) > 11, "no crash, lost " + ArmsBench.lost(monster)))
                .thenExecute(() -> ArmsBench.assertWallStands(helper)).thenSucceed();
    }

    @CrawlGameTest
    static void doorPolicyWithNobodyAheadDoesNotCoolDown(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "door_policy");
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(RAISED).thenExecute(() -> {
            crawler.releaseUsingItem();
            helper.assertFalse(ArmsBench.coolsDown(crawler), "cools down for nothing");
        }).thenSucceed();
    }

    @CrawlGameTest
    static void limelightBurnsHotterOnTheSameMonster(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "limelight");
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 6, 4));
        float[] early = new float[1];
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            early[0] = ArmsBench.lost(monster);
            helper.assertTrue(early[0] > 0, "the beam does nothing");
        }).thenIdle(20).thenExecute(() -> helper.assertTrue(ArmsBench.lost(monster) > 2.3F * early[0],
                "first " + early[0] + ", then " + ArmsBench.lost(monster))).thenSucceed();
    }

    @CrawlGameTest
    static void upsAndDownsFollowsTheEyesOfTheCrawler(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "ups_and_downs");
        BlockPos.betweenClosed(0, 1, 8, 8, 3, 8).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        Mob ahead = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        Mob aside = ArmsBench.tough(ArmsBench.monster(helper, 2, 7));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(30).thenExecute(() -> {
            helper.assertTrue(ArmsBench.lost(ahead) > 6, "struck less than twice: " + ArmsBench.lost(ahead));
            helper.assertValueEqual(ArmsBench.lost(aside), 0.0F, "harm to the monster aside");
            ArmsBench.turn(crawler, SOUTH, DOWN_AT_A_MONSTER);
        }).thenIdle(25).thenExecute(() -> {
            ArmsBench.assertHurt(helper, List.of(aside));
            crawler.releaseUsingItem();
        }).thenIdle(3).thenExecute(() -> {
            helper.assertTrue(crawler.level().getEntities(Arms.YOYO.get(), yoyo -> yoyo.getOwner() == crawler).isEmpty(), "still out");
            helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
            ArmsBench.assertWallStands(helper);
        }).thenSucceed();
    }
}
