package dev.crawlmode.gametest;

import dev.crawlmode.arms.Sips;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class MorePotionsGameTests {
    private static final float EAST = -90;
    private static final int LONG = 400;

    private MorePotionsGameTests() {}

    private static GameTestSequence drink(GameTestHelper helper, ServerPlayer crawler, String potion, Holder<MobEffect> effect) {
        crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack(potion));
        ArmsBench.turn(crawler, EAST, 0);
        ArmsBench.use(crawler);
        return helper.startSequence().thenWaitUntil(() -> helper.assertTrue(crawler.hasEffect(effect), "nothing happens"));
    }

    @CrawlGameTest
    static void liquidCourageGrowsWithTheCrowd(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        float sober = ArmsBench.blow(crawler, victim);
        drink(helper, crawler, "liquid_courage", Sips.COURAGEOUS)
                .thenExecute(() -> {
                    float alone = ArmsBench.blow(crawler, victim);
                    ArmsBench.monster(helper, 5, 6);
                    ArmsBench.monster(helper, 5, 2);
                    float surrounded = ArmsBench.blow(crawler, victim);
                    helper.assertTrue(alone > sober && surrounded > alone, sober + ", " + alone + ", " + surrounded);
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void aShortDrinkMakesSmallAndQuick(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        float tall = crawler.getBbHeight();
        double slow = crawler.getAttributeValue(Attributes.MOVEMENT_SPEED);
        drink(helper, crawler, "short_drink", Sips.SHRUNK)
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getBbHeight() < 1, "height " + crawler.getBbHeight() + " after " + tall);
                    helper.assertTrue(crawler.getAttributeValue(Attributes.MOVEMENT_SPEED) > slow, "not faster");
                    crawler.removeEffect(Sips.SHRUNK);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(crawler.getBbHeight(), tall, "height afterwards"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void spicyRegretBurnsWhatIsAheadButNotBehindAWallOrAFriend(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob ahead = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        Mob behind = ArmsBench.tough(ArmsBench.monster(helper, 1, 7));
        Mob walled = ArmsBench.tough(ArmsBench.monster(helper, 4, 6));
        ServerPlayer companion = ArmsBench.companion(helper, 3.5, 4.5);
        BlockPos.betweenClosed(2, 1, 5, 6, 3, 5).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        drink(helper, crawler, "spicy_regret", Sips.BREATHING_FIRE)
                .thenWaitUntil(() -> helper.assertTrue(ahead.isOnFire() && ArmsBench.lost(ahead) > 5, "it does not burn"))
                .thenExecute(() -> {
                    helper.assertValueEqual(ArmsBench.lost(behind) + ArmsBench.lost(walled), 0.0F, "harm behind or through the wall");
                    ArmsBench.assertUnhurt(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void aStatueTakesLittleAndDoesNothing(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        drink(helper, crawler, "stone_cold_sober", Sips.PETRIFIED)
                .thenExecute(() -> {
                    ArmsBench.strikeBack(crawler, monster, 10);
                    helper.assertTrue(crawler.getHealth() < 20 && crawler.getHealth() > 17, "health " + crawler.getHealth());
                    crawler.attack(monster);
                    helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "a blow of a statue");
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("short_fuse"));
                    ArmsBench.use(crawler);
                    helper.assertFalse(crawler.getMainHandItem().isEmpty(), "a statue threw something");
                    helper.assertValueEqual(crawler.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "speed of a statue");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = LONG)
    static void tripleEspressoEndsInACrash(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        double slow = crawler.getAttributeValue(Attributes.ATTACK_SPEED);
        drink(helper, crawler, "triple_espresso", Sips.RUSHING)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getAttributeValue(Attributes.ATTACK_SPEED) > slow * 1.3, "not quicker");
                    helper.assertFalse(crawler.hasEffect(MobEffects.SLOWNESS), "crashed at once");
                    crawler.removeEffectNoUpdate(Sips.RUSHING);
                    crawler.addEffect(new MobEffectInstance(Sips.RUSHING, 10));
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.hasEffect(MobEffects.SLOWNESS) && !crawler.hasEffect(Sips.RUSHING), "no crash"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void whoClimbsAWallDoesNotFall(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ArmsBench.wall(helper);
        drink(helper, crawler, "wallflower", Sips.CLIMBING)
                .thenExecute(() -> {
                    crawler.snapTo(helper.absoluteVec(new Vec3(5.5, 2.5, 4.5)));
                    crawler.fallDistance = 12;
                    crawler.doTick();
                    helper.assertTrue(crawler.fallDistance >= 12, "saved without a wall");
                    crawler.snapTo(helper.absoluteVec(new Vec3(7.7, 2.5, 4.5)));
                    crawler.doTick();
                    helper.assertValueEqual(crawler.fallDistance, 0.0, "fall distance at the wall");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void theNewPotionsShareTheCooldownOfTheOldOnes(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        drink(helper, crawler, "short_drink", Sips.SHRUNK)
                .thenExecute(() -> {
                    for (String other : List.of("red_rescue", "liquid_courage", "stone_cold_sober", "triple_espresso")) {
                        helper.assertTrue(crawler.getCooldowns().isOnCooldown(ArmsBench.stack(other)), other + " is ready at once");
                    }
                })
                .thenSucceed();
    }
}
