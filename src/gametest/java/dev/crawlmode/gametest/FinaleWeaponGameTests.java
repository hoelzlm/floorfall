package dev.crawlmode.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class FinaleWeaponGameTests {
    private static final float DOWN_AT_A_MONSTER = 10;

    private FinaleWeaponGameTests() {}

    private static ServerPlayer crawler(GameTestHelper helper, String weapon) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, weapon);
        crawler.snapTo(helper.absoluteVec(new Vec3(1, 1, 4.5)));
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        return crawler;
    }

    @CrawlGameTest
    static void showstopperPlaysTheNearNumberThenTheFarOneThenBoth(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "showstopper");
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        float[] before = {0, 0};
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            before[0] = ArmsBench.lost(near);
            helper.assertTrue(before[0] > 0, "the first number missed");
            helper.assertValueEqual(ArmsBench.lost(far), 0.0F, "harm far away in the first number");
        }).thenIdle(12).thenExecute(() -> {
            before[1] = ArmsBench.lost(far);
            helper.assertTrue(before[1] > 0, "the second number missed");
            helper.assertValueEqual(ArmsBench.lost(near), before[0], "harm nearby in the second number");
        }).thenIdle(12).thenExecute(() -> {
            helper.assertTrue(ArmsBench.lost(near) > 2 * before[0] && ArmsBench.lost(far) > 2 * before[1], "the last number is not the biggest");
            helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
            ArmsBench.assertUnhurt(helper, crawler);
            ArmsBench.assertWallStands(helper);
        }).thenSucceed();
    }

    @CrawlGameTest
    static void lastDanceHurtsMoreWithEveryTurnThatHits(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "last_dance");
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        float[] first = {0};
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            first[0] = ArmsBench.lost(near);
            helper.assertTrue(first[0] > 0, "the first turn missed");
        }).thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(near) > first[0], "no second turn")).thenExecute(() -> {
            float second = ArmsBench.lost(near) - first[0];
            helper.assertTrue(second > first[0], "first " + first[0] + ", second " + second);
        }).thenIdle(50).thenExecute(() -> {
            helper.assertValueEqual(ArmsBench.lost(far), 0.0F, "harm out of reach");
            ArmsBench.assertUnhurt(helper, crawler);
            ArmsBench.assertWallStands(helper);
        }).thenSucceed();
    }

    @CrawlGameTest
    static void slowBurnBlowsUpAtTheFarEndOnceTheSparkGetsThere(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "slow_burn");
        Mob aimedAt = ArmsBench.tough(ArmsBench.monster(helper, 6, 4));
        Mob nearby = ArmsBench.tough(ArmsBench.monster(helper, 1, 7));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(4).thenExecute(() ->
                helper.assertValueEqual(ArmsBench.lost(aimedAt), 0.0F, "harm before the spark arrives"))
                .thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(aimedAt)))
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(nearby), 0.0F, "harm at the near end");
                    helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
                    ArmsBench.assertUnhurt(helper, crawler);
                    ArmsBench.assertWallStands(helper);
                }).thenSucceed();
    }
}
