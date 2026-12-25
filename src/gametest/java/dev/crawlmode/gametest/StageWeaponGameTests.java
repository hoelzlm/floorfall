package dev.crawlmode.gametest;

import dev.crawlmode.engine.boss.Bosses;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;

final class StageWeaponGameTests {
    private static final float BLOW = 10;
    private static final double SHARE = 0.6;

    private StageWeaponGameTests() {}

    private static Mob toughMonster(GameTestHelper helper, int x, int z) {
        return ArmsBench.tough(ArmsBench.monster(helper, x, z));
    }

    private static void blow(GameTestHelper helper, ServerPlayer crawler, Mob monster) {
        monster.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), BLOW);
        monster.damageCooldownTime = 0;
    }

    @CrawlGameTest
    static void whatWasDoneInATakeIsDoneAgainWhenItIsCut(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "cut_to_the_chase");
        ServerPlayer companion = ArmsBench.companion(helper, 5.5, 4.5);
        Mob hitBefore = toughMonster(helper, 4, 2);
        Mob hitInTheTake = toughMonster(helper, 4, 6);
        float[] lost = {0, 0};
        helper.startSequence().thenExecute(() -> {
            blow(helper, crawler, hitBefore);
            ArmsBench.use(crawler);
            blow(helper, crawler, hitInTheTake);
            blow(helper, crawler, hitInTheTake);
            lost[0] = ArmsBench.lost(hitBefore);
            lost[1] = ArmsBench.lost(hitInTheTake);
        }).thenIdle(60).thenExecute(() -> helper.assertValueEqual(ArmsBench.lost(hitInTheTake), lost[1], "harm before the cut"))
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(hitInTheTake) > lost[1], "never cut"))
                .thenExecuteAfter(5, () -> {
                    double again = ArmsBench.lost(hitInTheTake) - lost[1];
                    helper.assertTrue(Math.abs(again / lost[1] - SHARE) < 0.05, again + " of " + lost[1] + " done again");
                    helper.assertValueEqual(ArmsBench.lost(hitBefore), lost[0], "harm to who was not in the take");
                    ArmsBench.assertUnhurt(helper, companion);
                }).thenSucceed();
    }

    @CrawlGameTest
    static void aHouseFrontFallsOnEverybodyAheadButNotBehindOrBeyondAWall(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "curb_appeal");
        ServerPlayer companion = ArmsBench.companion(helper, 4.5, 3.5);
        List<Mob> under = List.of(toughMonster(helper, 4, 4), toughMonster(helper, 5, 7));
        Mob boss = toughMonster(helper, 4, 1);
        boss.addTag(Bosses.MOB_TAG + "test");
        Mob beyond = toughMonster(helper, 10, 4);
        ArmsBench.use(crawler);
        under.forEach(monster -> helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "harm before it lands"));
        helper.startSequence().thenWaitUntil(() -> ArmsBench.assertHurt(helper, under)).thenExecute(() -> {
            ArmsBench.assertHurt(helper, List.of(boss));
            under.forEach(monster -> helper.assertTrue(monster.hasEffect(MobEffects.SLOWNESS), "it gets up at once"));
            helper.assertFalse(boss.hasEffect(MobEffects.SLOWNESS), "a Boss stays down");
            helper.assertValueEqual(ArmsBench.lost(beyond), 0.0F, "harm beyond the wall");
            ArmsBench.assertUnhurt(helper, companion);
        }).thenSucceed();
    }
}
