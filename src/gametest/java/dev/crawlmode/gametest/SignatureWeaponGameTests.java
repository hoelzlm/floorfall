package dev.crawlmode.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

final class SignatureWeaponGameTests {
    private static final int SHOTS = 32;
    private static final double SHOT_STEP = 0.04;
    private static final int FLIGHT_TICKS = 7;
    private static final float DOWN_AT_A_MONSTER = 15;

    private SignatureWeaponGameTests() {}

    @CrawlGameTest(maxTicks = 600)
    static void aShotHitsFromEveryDistance(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "compound_interest");
        ArmsBench.turn(crawler, crawler.getYRot(), 0);
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        Vec3 nearest = monster.position();
        List<Float> losses = new ArrayList<>();
        GameTestSequence shots = helper.startSequence();
        for (int i = 0; i < SHOTS; i++) {
            Vec3 stand = nearest.add(i * SHOT_STEP, 0, 0);
            shots.thenExecute(() -> {
                monster.snapTo(stand);
                monster.setDeltaMovement(Vec3.ZERO);
                monster.setHealth(monster.getMaxHealth());
                monster.damageCooldownTime = 0;
                crawler.getCooldowns().removeCooldown(crawler.getCooldowns().getCooldownGroup(crawler.getMainHandItem()));
                ArmsBench.use(crawler);
            }).thenExecuteAfter(FLIGHT_TICKS, () -> {
                losses.add(ArmsBench.lost(monster));
                helper.getLevel().getEntitiesOfClass(Projectile.class, helper.getBounds().inflate(2)).forEach(Projectile::discard);
            });
        }
        shots.thenExecute(() -> {
            helper.assertTrue(losses.getFirst() > 0, "the first shot missed");
            helper.assertTrue(losses.stream().distinct().count() == 1, "not every shot hit at once: " + losses);
        }).thenSucceed();
    }

    @CrawlGameTest
    static void bellringerSlamsEveryMonsterAroundAndThenCoolsDown(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "bellringer");
        ServerPlayer companion = ArmsBench.companion(helper, 3.5, 3.5);
        List<Mob> monsters = List.of(ArmsBench.monster(helper, 4, 4), ArmsBench.monster(helper, 1, 6));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, monsters);
        monsters.forEach(monster -> helper.assertTrue(monster.getDeltaMovement().y > 0.2, "monster was not thrown up"));
        ArmsBench.assertUnhurt(helper, companion);
        helper.assertTrue(crawler.getCooldowns().isOnCooldown(crawler.getMainHandItem()), "no cooldown");
        helper.assertValueEqual(crawler.getMainHandItem().getDamageValue(), 1, "durability used");
        float health = monsters.getFirst().getHealth();
        ArmsBench.use(crawler);
        helper.assertValueEqual(monsters.getFirst().getHealth(), health, "monster health after a use on cooldown");
        helper.succeed();
    }

    @CrawlGameTest
    static void leavingAndComingBackDoesNotCutACooldownShort(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "bellringer");
        ArmsBench.monster(helper, 4, 4);
        ArmsBench.use(crawler);
        ServerPlayer back = MockCrawlers.rejoin(helper, crawler);
        helper.assertTrue(back.getCooldowns().isOnCooldown(ArmsBench.stack("bellringer")), "the cooldown is gone");
        helper.assertFalse(back.getCooldowns().isOnCooldown(ArmsBench.stack("second_opinion")), "another weapon cools down");
        helper.succeed();
    }

    @CrawlGameTest
    static void secondOpinionLungesThroughMonsters(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "second_opinion");
        List<Mob> onTheWay = List.of(ArmsBench.monster(helper, 4, 4), ArmsBench.monster(helper, 6, 4));
        Mob aside = ArmsBench.monster(helper, 4, 7);
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, onTheWay);
        helper.assertValueEqual(aside.getHealth(), aside.getMaxHealth(), "health of the monster beside the path");
        helper.assertTrue(crawler.getDeltaMovement().x > 1, "the Crawler did not lunge");
        helper.succeed();
    }

    @CrawlGameTest
    static void overdueNoticeHealsPerMonsterReaped(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "overdue_notice");
        crawler.setHealth(10);
        List<Mob> monsters = List.of(ArmsBench.monster(helper, 4, 4), ArmsBench.monster(helper, 2, 6));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, monsters);
        helper.assertValueEqual(crawler.getHealth(), 13.0F, "health after reaping two monsters");
        helper.succeed();
    }

    @CrawlGameTest
    static void grudgekeeperVentsOnlyWhatItStored(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "grudgekeeper");
        crawler.setXRot(DOWN_AT_A_MONSTER);
        Mob monster = ArmsBench.monster(helper, 4, 4);
        ArmsBench.use(crawler);
        helper.assertValueEqual(monster.getHealth(), monster.getMaxHealth(), "health without a grudge");
        helper.assertFalse(crawler.getCooldowns().isOnCooldown(crawler.getMainHandItem()), "a use without effect must not cool down");
        crawler.attack(monster);
        float afterTheHit = monster.getHealth();
        helper.assertTrue(afterTheHit < monster.getMaxHealth(), "the hit did nothing");
        ArmsBench.use(crawler);
        float afterVenting = monster.getHealth();
        helper.assertTrue(afterVenting < afterTheHit, "the grudge did nothing");
        crawler.getCooldowns().removeCooldown(crawler.getCooldowns().getCooldownGroup(crawler.getMainHandItem()));
        ArmsBench.use(crawler);
        helper.assertValueEqual(monster.getHealth(), afterVenting, "health after venting with no grudge left");
        helper.succeed();
    }

    @CrawlGameTest
    static void partyLineJumpsFromMonsterToMonster(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "party_line");
        crawler.setXRot(DOWN_AT_A_MONSTER);
        ServerPlayer companion = ArmsBench.companion(helper, 5.5, 5.5);
        List<Mob> monsters = List.of(ArmsBench.monster(helper, 5, 4), ArmsBench.monster(helper, 6, 7), ArmsBench.monster(helper, 6, 1));
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, monsters);
        ArmsBench.assertUnhurt(helper, companion);
        helper.succeed();
    }

    @CrawlGameTest
    static void coldShoulderSlowsWhatIsAheadOnly(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "cold_shoulder");
        Mob ahead = ArmsBench.monster(helper, 5, 4);
        Mob behind = ArmsBench.monster(helper, 0, 4);
        ArmsBench.use(crawler);
        ArmsBench.assertHurt(helper, List.of(ahead));
        helper.assertTrue(ahead.hasEffect(MobEffects.SLOWNESS), "the monster ahead is not slowed");
        helper.assertValueEqual(behind.getHealth(), behind.getMaxHealth(), "health of the monster behind");
        helper.succeed();
    }

    @CrawlGameTest
    static void longGoodbyePullsTheMonsterIn(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "long_goodbye");
        Mob monster = ArmsBench.monster(helper, 7, 4);
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            ArmsBench.assertHurt(helper, List.of(monster));
            helper.assertTrue(monster.getDeltaMovement().x < -0.5, "the monster is not pulled towards the Crawler");
        });
    }

    @CrawlGameTest
    static void returnToSenderHitsOnTheWayOutAndBack(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "return_to_sender");
        Mob monster = ArmsBench.monster(helper, 5, 4);
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            helper.assertTrue(monster.getHealth() < monster.getMaxHealth() - 12, "the monster was not hit twice");
            helper.assertFalse(crawler.getMainHandItem().isEmpty(), "the weapon left the hand");
            ArmsBench.assertWallStands(helper);
        });
    }

    @CrawlGameTest
    static void smallChangeHitsWithSeveralCoins(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "small_change");
        ServerPlayer companion = ArmsBench.companion(helper, 3.5, 4.5);
        Mob monster = ArmsBench.monster(helper, 4, 4);
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            helper.assertTrue(monster.getHealth() < monster.getMaxHealth() - 7, "fewer than two coins hit");
            ArmsBench.assertUnhurt(helper, companion);
        });
    }

    private static void slingsAPearlAt(GameTestHelper helper, int monsterX, float least, float most) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "compound_interest");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, monsterX, 4));
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            float lost = ArmsBench.lost(monster);
            helper.assertTrue(lost >= least && lost <= most, "the pearl took " + lost);
            ArmsBench.assertUnhurt(helper, crawler);
            ArmsBench.assertWallStands(helper);
        });
    }

    @CrawlGameTest
    static void compoundInterestPaysItsBaseRateStraightAhead(GameTestHelper helper) {
        slingsAPearlAt(helper, 5, 5, 7);
    }

    @CrawlGameTest
    static void compoundInterestPaysMoreOffTheWall(GameTestHelper helper) {
        slingsAPearlAt(helper, 0, 8, 10);
    }
}
