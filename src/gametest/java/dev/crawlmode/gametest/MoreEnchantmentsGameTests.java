package dev.crawlmode.gametest;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class MoreEnchantmentsGameTests {
    private MoreEnchantmentsGameTests() {}

    private static float hit(GameTestHelper helper, ServerPlayer crawler, Mob victim, String enchantment, int level) {
        return Enchanted.damageOfHit(crawler, Enchanted.with(helper, Items.IRON_SWORD, enchantment, level), victim);
    }

    private static float plainHit(ServerPlayer crawler, Mob victim) {
        return Enchanted.damageOfHit(crawler, new ItemStack(Items.IRON_SWORD), victim);
    }

    private static void shoot(GameTestHelper helper, ServerPlayer crawler, String enchantment, int level, Vec3 from) {
        ItemStack ammo = new ItemStack(Items.ARROW);
        Arrow arrow = new Arrow(helper.getLevel(), crawler, ammo, Enchanted.with(helper, Items.BOW, enchantment, level));
        arrow.setPos(helper.absoluteVec(from));
        Projectile.spawnProjectile(arrow, helper.getLevel(), ammo, flying -> flying.shoot(1, 0, 0, 2, 0));
    }

    private static void wear(GameTestHelper helper, ServerPlayer crawler, EquipmentSlot slot, Item item, String enchantment, int level) {
        crawler.setItemSlot(slot, Enchanted.with(helper, item, enchantment, level));
    }

    private static float harm(ServerPlayer crawler, Consumer<ServerPlayer> blow) {
        crawler.damageCooldownTime = 0;
        crawler.setHealth(6);
        blow.accept(crawler);
        return 6 - crawler.getHealth();
    }

    private static void kill(ServerPlayer crawler, Mob monster) {
        monster.hurtServer(crawler.level(), crawler.damageSources().playerAttack(crawler), 1000);
    }

    @CrawlGameTest
    static void openingNightCountsOnlyTheFirstHit(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        float plain = plainHit(crawler, victim);
        helper.assertTrue(hit(helper, crawler, victim, "opening_night", 2) > plain + 4, "the first hit is not harder");
        victim.damageCooldownTime = 0;
        float before = victim.getHealth();
        crawler.attack(victim);
        helper.assertTrue(before - victim.getHealth() < plain + 1, "the second hit is harder too");
        helper.succeed();
    }

    @CrawlGameTest
    static void lowBlowSlowsOnlyFromACrouchAndSlowClapUsesIt(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        hit(helper, crawler, victim, "low_blow", 1);
        helper.assertFalse(victim.hasEffect(MobEffects.SLOWNESS), "slowed by a standing hit");
        float brisk = hit(helper, crawler, victim, "slow_clap", 2);
        crawler.setShiftKeyDown(true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(crawler.isCrouching(), "not crouching"))
                .thenExecute(() -> {
                    hit(helper, crawler, victim, "low_blow", 1);
                    helper.assertTrue(victim.hasEffect(MobEffects.SLOWNESS), "not slowed from a crouch");
                    helper.assertTrue(hit(helper, crawler, victim, "slow_clap", 2) > brisk + 2, "no harder on a slowed target");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void splashZoneHitsHarderInWater(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob victim = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        float dry = hit(helper, crawler, victim, "splash_zone", 2);
        BlockPos.betweenClosed(3, 1, 3, 5, 1, 5).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(victim.isInWater(), "the victim is dry"))
                .thenExecute(() -> helper.assertTrue(hit(helper, crawler, victim, "splash_zone", 2) > dry + 3, "no harder in water"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void aKillRepairsTheWeaponAndGetsYouRolling(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ItemStack sword = Enchanted.with(helper, Items.IRON_SWORD, "job_security", 1);
        sword.enchant(Enchanted.of(helper, "on_a_roll"), 1);
        sword.setDamageValue(50);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, sword);
        wear(helper, crawler, EquipmentSlot.HEAD, Items.IRON_HELMET, "applause", 1);
        ArmsBench.blow(crawler, ArmsBench.tough(ArmsBench.monster(helper, 4, 4)));
        helper.assertValueEqual(crawler.getMainHandItem().getDamageValue(), 50, "wear after a hit that did not kill");
        helper.assertTrue(crawler.getActiveEffects().isEmpty(), "an effect without a kill");
        kill(crawler, ArmsBench.monster(helper, 6, 4));
        helper.assertValueEqual(crawler.getMainHandItem().getDamageValue(), 45, "wear after a kill");
        helper.assertTrue(crawler.hasEffect(MobEffects.SPEED) && crawler.hasEffect(MobEffects.HASTE), "not on a roll");
        helper.assertTrue(crawler.hasEffect(MobEffects.REGENERATION), "no applause");
        crawler.getMainHandItem().setDamageValue(2);
        kill(crawler, ArmsBench.monster(helper, 6, 4));
        helper.assertValueEqual(crawler.getMainHandItem().getDamageValue(), 0, "wear of an almost new weapon");
        helper.succeed();
    }

    @CrawlGameTest
    static void armsLengthAndStepItUpReachFurther(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        double reach = crawler.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        double step = crawler.getAttributeValue(Attributes.STEP_HEIGHT);
        crawler.setItemInHand(InteractionHand.MAIN_HAND, Enchanted.with(helper, Items.IRON_SWORD, "arms_length", 2));
        wear(helper, crawler, EquipmentSlot.FEET, Items.IRON_BOOTS, "step_it_up", 1);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertValueEqual(crawler.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), reach + 1, "reach");
                    helper.assertTrue(crawler.getAttributeValue(Attributes.STEP_HEIGHT) >= 1 && step < 1, "cannot step up a block");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void confettiHurtsWhoStandsBesideButNotBehindAWall(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ServerPlayer companion = ArmsBench.companion(helper, 5.5, 3.2);
        Mob target = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        Mob beside = ArmsBench.tough(ArmsBench.monster(helper, 6, 3));
        Mob walled = ArmsBench.tough(ArmsBench.monster(helper, 5, 6));
        BlockPos.betweenClosed(3, 1, 5, 7, 3, 5).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        shoot(helper, crawler, "confetti", 2, new Vec3(3.5, 2.2, 4.5));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(target) > 0, "missed"))
                .thenExecute(() -> {
                    helper.assertTrue(ArmsBench.lost(beside) > 0, "nothing burst");
                    helper.assertValueEqual(ArmsBench.lost(walled), 0.0F, "harm through the wall");
                    ArmsBench.assertUnhurt(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void frontRowRewardsShotsFromCloseBy(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Mob target = ArmsBench.tough(ArmsBench.monster(helper, 6, 4));
        float[] close = new float[1];
        shoot(helper, crawler, "front_row", 3, new Vec3(4.5, 2.2, 4.5));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(target) > 0, "missed"))
                .thenExecute(() -> {
                    close[0] = ArmsBench.lost(target);
                    target.setHealth(target.getMaxHealth());
                    target.damageCooldownTime = 0;
                    target.snapTo(helper.absoluteVec(new Vec3(6.5, 1, 4.5)));
                    target.setDeltaMovement(Vec3.ZERO);
                    crawler.snapTo(helper.absoluteVec(new Vec3(0.5, 1, 4.5)));
                    shoot(helper, crawler, "front_row", 3, new Vec3(4.5, 2.2, 4.5));
                })
                .thenWaitUntil(() -> helper.assertTrue(ArmsBench.lost(target) > 0, "missed from afar"))
                .thenExecute(() -> helper.assertTrue(close[0] > ArmsBench.lost(target) + 4, close[0] + " close, " + ArmsBench.lost(target) + " far"))
                .thenSucceed();
    }

    @CrawlGameTest
    static void theShowMustGoOnHelpsOnlyWhenItIsBad(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        float bare = harm(crawler, hurt -> hurt.hurtServer(hurt.level(), hurt.damageSources().magic(), 4));
        wear(helper, crawler, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, "show_must_go_on", 3);
        float saved = harm(crawler, hurt -> hurt.hurtServer(hurt.level(), hurt.damageSources().magic(), 4));
        crawler.damageCooldownTime = 0;
        crawler.setHealth(20);
        crawler.hurtServer(crawler.level(), crawler.damageSources().magic(), 4);
        helper.assertValueEqual(crawler.getHealth(), 20 - bare, "health after a hit at full health");
        helper.assertTrue(saved < bare * 0.7 && saved > 0, "lost " + saved + " instead of " + bare);
        helper.succeed();
    }

    @CrawlGameTest
    static void duckAndCoverWorksOnBlastsFromACrouch(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        wear(helper, crawler, EquipmentSlot.LEGS, Items.IRON_LEGGINGS, "duck_and_cover", 3);
        Mob monster = ArmsBench.monster(helper, 6, 4);
        Consumer<ServerPlayer> blast = hurt -> hurt.hurtServer(hurt.level(), hurt.damageSources().explosion(monster, monster), 4);
        float standing = harm(crawler, blast);
        crawler.setShiftKeyDown(true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(crawler.isCrouching(), "not crouching"))
                .thenExecute(() -> {
                    float crouching = harm(crawler, blast);
                    helper.assertTrue(crouching < standing * 0.7 && crouching > 0, "crouching " + crouching + ", standing " + standing);
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void elbowRoomPushesOnlyWhileSprinting(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        wear(helper, crawler, EquipmentSlot.LEGS, Items.IRON_LEGGINGS, "elbow_room", 2);
        Mob monster = ArmsBench.monster(helper, 3, 4);
        monster.snapTo(helper.absoluteVec(new Vec3(3.5, 1, 4.7)));
        monster.setDeltaMovement(Vec3.ZERO);
        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(monster.getDeltaMovement().horizontalDistance() < 0.05, "pushed by a walk"))
                .thenWaitUntil(() -> {
                    crawler.setSprinting(true);
                    helper.assertTrue(monster.getDeltaMovement().z > 0.1, "not pushed aside");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void hotUnderTheCollarTurnsFireIntoStrength(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Consumer<ServerPlayer> fire = hurt -> hurt.hurtServer(hurt.level(), hurt.damageSources().inFire(), 4);
        float bare = harm(crawler, fire);
        wear(helper, crawler, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, "hot_under_the_collar", 2);
        helper.assertTrue(harm(crawler, fire) < bare * 0.8, "fire hurts as before");
        helper.startSequence()
                .thenIdle(8)
                .thenExecute(() -> {
                    helper.assertFalse(crawler.hasEffect(MobEffects.STRENGTH), "strong without fire");
                    crawler.igniteForSeconds(4);
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.hasEffect(MobEffects.STRENGTH), "not stronger while burning"))
                .thenSucceed();
    }
}
