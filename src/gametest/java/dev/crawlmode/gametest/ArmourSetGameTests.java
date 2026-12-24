package dev.crawlmode.gametest;

import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.SetPower;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class ArmourSetGameTests {
    private static final SetPower.Drums DRUMS = Arsenal.shipped().power(SetPower.Drums.class);
    private static final Input FORWARD = new Input(true, false, false, false, false, false, false);
    private static final double STEP = 0.5;

    private ArmourSetGameTests() {}

    private static ServerPlayer wearing(GameTestHelper helper, String set) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ArmsBench.wear(crawler, set);
        crawler.setHealth(crawler.getMaxHealth());
        return crawler;
    }

    private static void march(ServerPlayer crawler, double blocks) {
        Vec3 spot = crawler.position();
        crawler.setOnGround(true);
        for (int i = 0; i <= blocks / STEP; i++) {
            crawler.setPos(spot.add(i % 2 == 0 ? STEP : 0, 0, 0));
            crawler.setOnGround(true);
            crawler.doTick();
        }
        crawler.setPos(spot);
    }

    @CrawlGameTest
    static void theMarchingBandDrumsAfterAWalkAndSparesFriends(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "marching_band");
        ServerPlayer companion = ArmsBench.companion(helper, 2.5, 5.5);
        Mob struck = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        Mob beside = ArmsBench.tough(ArmsBench.monster(helper, 2, 2));
        Mob walled = ArmsBench.tough(ArmsBench.monster(helper, 0, 4));
        BlockPos.betweenClosed(1, 1, 3, 1, 3, 5).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ArmsBench.blow(crawler, struck);
                    helper.assertValueEqual(ArmsBench.lost(beside), 0.0F, "harm of a drum without a march");
                    march(crawler, DRUMS.blocks() + 2);
                    ArmsBench.blow(crawler, struck);
                    helper.assertTrue(ArmsBench.lost(beside) > 0, "the drum was not heard");
                    helper.assertValueEqual(ArmsBench.lost(walled), 0.0F, "harm through the wall");
                    ArmsBench.assertUnhurt(helper, companion);
                    float once = ArmsBench.lost(beside);
                    ArmsBench.blow(crawler, struck);
                    helper.assertValueEqual(ArmsBench.lost(beside), once, "harm of a second drum");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void theCouchPotatoIsToughUntilItMoves(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "couch_potato");
        Mob monster = ArmsBench.monster(helper, 4, 6);
        crawler.setLastClientInput(FORWARD);
        float[] lost = new float[1];
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    ArmsBench.strikeBack(crawler, monster, 10);
                    lost[0] = 20 - crawler.getHealth();
                    crawler.setHealth(20);
                    crawler.setLastClientInput(Input.EMPTY);
                    crawler.setOnGround(true);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    ArmsBench.strikeBack(crawler, monster, 10);
                    float still = 20 - crawler.getHealth();
                    helper.assertTrue(still > 0 && still < lost[0] * 0.75, "lost " + still + " sitting, " + lost[0] + " walking");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void theDoubleActTurnsSpellsIntoOneHarderBlow(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "double_act");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 3, 4));
        helper.startSequence()
                .thenIdle(30)
                .thenExecute(() -> {
                    float plain = ArmsBench.blow(crawler, monster);
                    ArmsBench.spell(crawler, monster, 20);
                    float charged = ArmsBench.blow(crawler, monster);
                    helper.assertTrue(charged > plain + 5, "charged " + charged + ", plain " + plain);
                    helper.assertValueEqual(ArmsBench.blow(crawler, monster), plain, "the blow after the charged one");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void theDivingSuitBurstsOnceWhenItGetsTight(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "deep_end");
        Mob monster = ArmsBench.tough(ArmsBench.monster(helper, 4, 4));
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ArmsBench.strikeBack(crawler, monster, 2);
                    helper.assertValueEqual(ArmsBench.lost(monster), 0.0F, "burst at full health");
                    crawler.setHealth(5);
                    ArmsBench.strikeBack(crawler, monster, 2);
                    float once = ArmsBench.lost(monster);
                    helper.assertTrue(once > 0, "the suit did not burst");
                    ItemStack tank = crawler.getItemBySlot(EquipmentSlot.CHEST);
                    helper.assertTrue(crawler.getCooldowns().isOnCooldown(tank), "no cooldown");
                    monster.damageCooldownTime = 0;
                    ArmsBench.strikeBack(crawler, monster, 1);
                    helper.assertValueEqual(ArmsBench.lost(monster), once, "a second burst");
                })
                .thenSucceed();
    }

    @CrawlGameTest
    static void theDivingSuitNeverRunsOutOfAir(GameTestHelper helper) {
        ServerPlayer crawler = wearing(helper, "deep_end");
        BlockPos.betweenClosed(0, 1, 2, 4, 4, 6).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
        crawler.snapTo(helper.absoluteVec(new Vec3(2.5, 1, 4.5)));
        crawler.setAirSupply(20);
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertValueEqual(crawler.getAirSupply(), crawler.getMaxAirSupply(), "air under water");
                    crawler.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                })
                .thenIdle(20)
                .thenExecute(() -> helper.assertTrue(crawler.getAirSupply() < crawler.getMaxAirSupply(), "three pieces are enough"))
                .thenSucceed();
    }
}
