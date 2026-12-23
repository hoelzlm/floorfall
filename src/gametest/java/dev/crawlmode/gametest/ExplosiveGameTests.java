package dev.crawlmode.gametest;

import dev.crawlmode.arms.Arms;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

final class ExplosiveGameTests {
    private static final float DOWN_AT_THE_FLOOR = 50;
    private static final float FULL_HEALTH = 20;
    private static final float LITTLE_DAMAGE = 3;

    private ExplosiveGameTests() {}

    private record Scene(ServerPlayer thrower, ServerPlayer companion, Mob monster) {}

    private static ServerPlayer thrower(GameTestHelper helper, String id) {
        ArmsBench.wall(helper);
        ServerPlayer thrower = ArmsBench.crawlerHolding(helper, id);
        thrower.setXRot(DOWN_AT_THE_FLOOR);
        return thrower;
    }

    private static Scene thrown(GameTestHelper helper, String id) {
        ServerPlayer thrower = thrower(helper, id);
        Scene scene = new Scene(thrower, ArmsBench.companion(helper, 4.5, 2.5), ArmsBench.monster(helper, 5, 4));
        ArmsBench.use(thrower);
        helper.assertTrue(thrower.getMainHandItem().isEmpty(), "the explosive was not spent");
        return scene;
    }

    private static void assertItHurtMonsterAndThrowerOnly(GameTestHelper helper, Scene scene) {
        ArmsBench.assertHurt(helper, List.of(scene.monster()));
        helper.assertTrue(scene.thrower().getHealth() < scene.thrower().getMaxHealth(), "the thrower is unhurt");
        ArmsBench.assertUnhurt(helper, scene.companion());
        ArmsBench.assertWallStands(helper);
    }

    @CrawlGameTest
    static void shortFuseWaitsAndThenHurtsMonsterAndThrowerOnly(GameTestHelper helper) {
        Scene scene = thrown(helper, "short_fuse");
        helper.startSequence()
                .thenIdle(25)
                .thenExecute(() -> helper.assertValueEqual(
                        scene.monster().getHealth(), scene.monster().getMaxHealth(), "health before the fuse ends"))
                .thenWaitUntil(() -> assertItHurtMonsterAndThrowerOnly(helper, scene))
                .thenSucceed();
    }

    @CrawlGameTest
    static void firewaterJugKeepsBurningMonsterAndThrowerOnly(GameTestHelper helper) {
        Scene scene = thrown(helper, "firewater_jug");
        helper.succeedWhen(() -> {
            assertItHurtMonsterAndThrowerOnly(helper, scene);
            helper.assertTrue(scene.monster().getHealth() < scene.monster().getMaxHealth() - 5, "burnt only once");
            helper.assertTrue(scene.monster().isOnFire(), "the monster is not on fire");
        });
    }

    @CrawlGameTest
    static void chimneyBombMakesMonstersLoseSight(GameTestHelper helper) {
        Scene scene = thrown(helper, "chimney_bomb");
        scene.monster().setTarget(scene.companion());
        helper.assertTrue(scene.monster().getTarget() == scene.companion(), "the monster has no target to lose");
        helper.succeedWhen(() -> {
            helper.assertTrue(scene.monster().getTarget() == null, "the monster still has a target");
            scene.monster().setTarget(scene.companion());
            helper.assertTrue(scene.monster().getTarget() == null, "the monster found a target in the smoke");
            assertItHurtMonsterAndThrowerOnly(helper, scene);
        });
    }

    @CrawlGameTest
    static void doorstepSurpriseWaitsForAMonster(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "doorstep_surprise");
        ServerPlayer companion = ArmsBench.companion(helper, 4.5, 4.5);
        ArmsBench.use(thrower);
        Mob[] visitor = new Mob[1];
        helper.startSequence()
                .thenIdle(60)
                .thenExecute(() -> {
                    helper.assertEntityPresent(Arms.THROWN_EXPLOSIVE.get());
                    visitor[0] = ArmsBench.monster(helper, 5, 4);
                })
                .thenWaitUntil(() -> assertItHurtMonsterAndThrowerOnly(helper, new Scene(thrower, companion, visitor[0])))
                .thenSucceed();
    }

    @CrawlGameTest
    static void groupHugDragsMonstersTogetherBeforeItBursts(GameTestHelper helper) {
        Scene scene = thrown(helper, "group_hug");
        Mob far = ArmsBench.monster(helper, 7, 7);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        far.getDeltaMovement().x < -0.15 && far.getDeltaMovement().z < -0.05, "not dragged in"))
                .thenExecute(() -> helper.assertValueEqual(far.getHealth(), far.getMaxHealth(), "health while dragged"))
                .thenWaitUntil(() -> assertItHurtMonsterAndThrowerOnly(helper, scene))
                .thenSucceed();
    }

    @CrawlGameTest
    static void aFullStuntDoubleSetTakesLittleFromItsOwnBlast(GameTestHelper helper) {
        ServerPlayer thrower = thrower(helper, "short_fuse");
        ArmsBench.wearStuntDouble(thrower);
        Mob monster = ArmsBench.monster(helper, 4, 4);
        ArmsBench.use(thrower);
        helper.succeedWhen(() -> {
            ArmsBench.assertHurt(helper, List.of(monster));
            helper.assertTrue(thrower.getHealth() < FULL_HEALTH && thrower.getHealth() > FULL_HEALTH - LITTLE_DAMAGE,
                    "thrower health " + thrower.getHealth());
        });
    }
}
