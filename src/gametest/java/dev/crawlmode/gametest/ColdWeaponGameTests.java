package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.spawn;

import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class ColdWeaponGameTests {
    private static final float DOWN_AT_A_MONSTER = 10;

    private ColdWeaponGameTests() {}

    private static ServerPlayer crawler(GameTestHelper helper, String weapon) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, weapon);
        ArmsBench.turn(crawler, crawler.getYRot(), DOWN_AT_A_MONSTER);
        return crawler;
    }

    @CrawlGameTest
    static void primeCutChopsItsWayAheadAndTheLastCutIsTheDeepest(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "prime_cut");
        crawler.snapTo(helper.absoluteVec(new Vec3(1, 1, 4.5)));
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        Mob aside = ArmsBench.tough(ArmsBench.monster(helper, 3, 7));
        ArmsBench.use(crawler);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            helper.assertTrue(ArmsBench.lost(near) > 0, "the first cut missed");
            helper.assertValueEqual(ArmsBench.lost(far), 0.0F, "harm before the last cut");
        }).thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(far) > ArmsBench.lost(near), "the last cut took " + ArmsBench.lost(far)))
                .thenIdle(20).thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(aside), 0.0F, "harm to the monster aside");
                    ArmsBench.assertUnhurt(helper, crawler);
                    ArmsBench.assertWallStands(helper);
                }).thenSucceed();
    }

    @CrawlGameTest
    static void snowballEffectHurtsMoreTheFurtherItRolls(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "snowball_effect");
        Mob near = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 7, 4));
        ArmsBench.use(crawler);
        helper.startSequence().thenWaitUntil(() -> ArmsBench.assertHurt(helper, List.of(near, far)))
                .thenIdle(20).thenExecute(() -> {
                    helper.assertTrue(ArmsBench.lost(far) > ArmsBench.lost(near) + 1, "near " + ArmsBench.lost(near) + ", far " + ArmsBench.lost(far));
                    ArmsBench.assertUnhurt(helper, crawler);
                    ArmsBench.assertWallStands(helper);
                }).thenSucceed();
    }

    @CrawlGameTest
    static void specialDeliveryHitsWhereItIsAimedAndFreezesTheAddressee(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper, "special_delivery");
        CrawlCreature addressee = CreatureGameTests.onlyAbilities(spawn(helper, "cold_cuts", Rank.ELITE, 6, 4));
        Mob far = ArmsBench.tough(ArmsBench.monster(helper, 2, 7));
        ArmsBench.use(crawler);
        helper.startSequence().thenExecute(() -> helper.assertFalse(addressee.isInIce(), "frozen at once"))
                .thenWaitUntil(() -> helper.assertTrue(addressee.isInIce() && addressee.getHealth() < addressee.getMaxHealth(), "not delivered"))
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(far), 0.0F, "harm to the neighbour");
                    helper.assertTrue(ArmsBench.coolsDown(crawler), "no cooldown");
                }).thenSucceed();
    }
}
