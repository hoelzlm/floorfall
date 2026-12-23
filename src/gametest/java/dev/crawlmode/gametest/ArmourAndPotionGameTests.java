package dev.crawlmode.gametest;

import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.network.CharacterSheetPayload;
import dev.crawlmode.network.SpendStatPointsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

final class ArmourAndPotionGameTests {
    private static final int SHAMANS_FOR_A_LEVEL = 4;
    private static final float DEADLY = 500;
    private static final int TICKS_FOR_A_PACKET = 5;
    private static final int MANA_BY_WAITING = 2;

    private ArmourAndPotionGameTests() {}

    private static void strike(ServerPlayer crawler) {
        crawler.hurtServer(crawler.level(), crawler.damageSources().magic(), DEADLY);
    }

    @CrawlGameTest(ownCrawl = true)
    static void aFullStuntDoubleSetSurvivesOneDeadlyBlow(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ArmsBench.wearStuntDouble(crawler);
        strike(crawler);
        helper.assertValueEqual(crawler.getHealth(), 1.0F, "health after the first deadly blow");
        helper.runAtTickTime(30, () -> {
            strike(crawler);
            helper.assertTrue(crawler.isDeadOrDying(), "a second rescue came without the cooldown");
            helper.succeed();
        });
    }

    @CrawlGameTest(ownCrawl = true)
    static void anIncompleteSetRescuesNobody(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        ArmsBench.wearStuntDouble(crawler);
        crawler.setItemSlot(EquipmentSlot.FEET, ArmsBench.stack("short_fuse"));
        strike(crawler);
        helper.assertTrue(crawler.isDeadOrDying(), "three pieces were enough");
        helper.succeed();
    }

    @CrawlGameTest
    static void redRescueHealsAndCoolsDownBothPotions(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "red_rescue");
        crawler.setHealth(4);
        ArmsBench.use(crawler);
        helper.succeedWhen(() -> {
            helper.assertTrue(crawler.getHealth() >= 14, "health is " + crawler.getHealth());
            helper.assertTrue(crawler.getMainHandItem().isEmpty(), "the potion was not spent");
            helper.assertTrue(crawler.getCooldowns().isOnCooldown(ArmsBench.stack("red_rescue")), "no cooldown");
            helper.assertTrue(crawler.getCooldowns().isOnCooldown(ArmsBench.stack("blue_refill")), "cooldown is not shared");
        });
    }

    @CrawlGameTest
    static void aPotionIsNotSpentOnAFullCrawler(GameTestHelper helper) {
        ServerPlayer crawler = ArmsBench.crawlerHolding(helper, "red_rescue");
        ArmsBench.use(crawler);
        helper.assertFalse(crawler.isUsingItem(), "drinking at full health");
        helper.succeed();
    }

    private static CharacterSheet sheet(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, CharacterSheetPayload.class).getLast().sheet().orElseThrow();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void blueRefillRestoresManaInTheCrawl(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        for (int i = 0; i < SHAMANS_FOR_A_LEVEL; i++) {
            LivingEntity shaman = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(6, 1, 4));
            shaman.addTag(Rank.SHAMAN.tag());
            shaman.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), Float.MAX_VALUE);
        }
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new SpendStatPointsPayload("wits", 3)));
        int[] manaAtTheFirstSip = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sheet(crawler).mana() < sheet(crawler).maxMana(), "Mana is full"))
                .thenExecute(() -> {
                    crawler.setItemInHand(InteractionHand.MAIN_HAND, ArmsBench.stack("blue_refill"));
                    ArmsBench.use(crawler);
                    helper.assertTrue(crawler.isUsingItem(), "the Crawler does not drink");
                    manaAtTheFirstSip[0] = sheet(crawler).mana();
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.getMainHandItem().isEmpty(), "the potion was not drunk"))
                .thenIdle(TICKS_FOR_A_PACKET)
                .thenExecute(() -> {
                    CharacterSheet after = sheet(crawler);
                    helper.assertTrue(manaAtTheFirstSip[0] < after.maxMana() - MANA_BY_WAITING, "Mana was almost full anyway");
                    helper.assertValueEqual(after.mana(), after.maxMana(), "Mana after the potion");
                })
                .thenSucceed();
    }
}
