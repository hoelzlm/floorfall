package dev.crawlmode.gametest;

import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Stat;
import dev.crawlmode.network.CharacterSheetPayload;
import dev.crawlmode.network.SpendStatPointsPayload;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class ProgressionGameTests {
    private static final int KILLS_FOR_A_LEVEL = 4;
    private static final BlockPos MONSTER = new BlockPos(6, 1, 4);

    private ProgressionGameTests() {}

    private static LivingEntity shaman(GameTestHelper helper) {
        LivingEntity shaman = helper.spawn(EntityTypes.ZOMBIE, MONSTER);
        shaman.addTag(Rank.SHAMAN.tag());
        return shaman;
    }

    private static void levelUp(GameTestHelper helper, ServerPlayer crawler) {
        for (int i = 0; i < KILLS_FOR_A_LEVEL; i++) {
            LivingEntity shaman = shaman(helper);
            shaman.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), Float.MAX_VALUE);
        }
    }

    private static void spend(ServerPlayer crawler, String stat, int points) {
        crawler.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new SpendStatPointsPayload(stat, points)));
    }

    private static Optional<CharacterSheet> lastSheet(ServerPlayer crawler) {
        return MockCrawlers.received(crawler, CharacterSheetPayload.class).getLast().sheet();
    }

    private static CharacterSheet sheet(ServerPlayer crawler) {
        return lastSheet(crawler).orElseThrow();
    }

    private static void assertAttribute(GameTestHelper helper, ServerPlayer crawler, Holder<Attribute> attribute,
            double expected) {
        double value = crawler.getAttributeValue(attribute);
        helper.assertTrue(Math.abs(value - expected) < 1e-4,
                attribute.getRegisteredName() + " is " + value + ", expected " + expected);
    }

    private static void assertVanillaAttributes(GameTestHelper helper, ServerPlayer crawler) {
        assertAttribute(helper, crawler, Attributes.ATTACK_DAMAGE, 1.0);
        assertAttribute(helper, crawler, Attributes.MOVEMENT_SPEED, 0.1);
        assertAttribute(helper, crawler, Attributes.ATTACK_SPEED, 4.0);
        assertAttribute(helper, crawler, Attributes.MAX_HEALTH, 20.0);
    }

    private static ServerPlayer levelTwoCrawler(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        levelUp(helper, crawler);
        helper.assertValueEqual(sheet(crawler).level(), 2, "Level after the kills");
        return crawler;
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void statPointsChangeTheCrawlerUntilElimination(GameTestHelper helper) {
        ServerPlayer crawler = levelTwoCrawler(helper);
        spend(crawler, "might", 1);
        spend(crawler, "agility", 1);
        spend(crawler, "vigor", 1);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(sheet(crawler).unspentPoints(), 0, "points left"))
                .thenExecute(() -> {
                    assertAttribute(helper, crawler, Attributes.ATTACK_DAMAGE, 1.2);
                    assertAttribute(helper, crawler, Attributes.MOVEMENT_SPEED, 0.101);
                    assertAttribute(helper, crawler, Attributes.ATTACK_SPEED, 4.04);
                    assertAttribute(helper, crawler, Attributes.MAX_HEALTH, 20.5);
                    Crawls.die(crawler);
                    helper.assertTrue(crawler.isSpectator(), "Crawler was not eliminated");
                    helper.assertTrue(lastSheet(crawler).isEmpty(), "the client still has a character sheet");
                    assertVanillaAttributes(helper, crawler);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(crawler.getHealth(), 20.0F, "health"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anInvalidRequestToSpendChangesNothing(GameTestHelper helper) {
        ServerPlayer crawler = levelTwoCrawler(helper);
        CharacterSheet before = sheet(crawler);
        spend(crawler, "might", 4);
        spend(crawler, "might", -1);
        spend(crawler, "luck", 1);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertValueEqual(sheet(crawler), before, "character sheet");
                    assertVanillaAttributes(helper, crawler);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void rejoiningKeepsStatsAndHealth(GameTestHelper helper) {
        ServerPlayer crawler = levelTwoCrawler(helper);
        ServerPlayer companion = MockCrawlers.join(helper);
        spend(crawler, "vigor", 3);
        helper.startSequence()
                .thenWaitUntil(() -> assertAttribute(helper, crawler, Attributes.MAX_HEALTH, 21.5))
                .thenExecute(() -> {
                    crawler.setHealth(21.5F);
                    ServerPlayer back = MockCrawlers.rejoin(helper, crawler);
                    helper.assertValueEqual(sheet(back).stat(Stat.VIGOR), 3, "Vigor after rejoining");
                    assertAttribute(helper, back, Attributes.MAX_HEALTH, 21.5);
                    helper.assertValueEqual(back.getHealth(), 21.5F, "health after rejoining");
                    assertVanillaAttributes(helper, companion);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aFreshCrawlStartsWithVanillaAttributes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer survivor = levelTwoCrawler(helper);
        ServerPlayer fallen = MockCrawlers.join(helper);
        spend(survivor, "agility", 3);
        helper.startSequence()
                .thenWaitUntil(() -> assertAttribute(helper, survivor, Attributes.MOVEMENT_SPEED, 0.103))
                .thenExecute(() -> {
                    Crawls.die(fallen);
                    Crawls.fresh(fallen);
                    helper.assertTrue(lastSheet(survivor).isEmpty(), "the client still has a character sheet");
                    assertVanillaAttributes(helper, survivor);
                    Crawls.apocalypse(server);
                    helper.assertValueEqual(sheet(survivor).level(), 1, "Level in the fresh Crawl");
                    assertVanillaAttributes(helper, survivor);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void winningTakesTheStatsAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = levelTwoCrawler(helper);
        ServerPlayer staysOnFloorOne = MockCrawlers.join(helper);
        ServerPlayer staysOnFloorTwo = MockCrawlers.join(helper);
        spend(crawler, "might", 3);
        helper.startSequence()
                .thenWaitUntil(() -> assertAttribute(helper, crawler, Attributes.ATTACK_DAMAGE, 1.6))
                .thenExecute(() -> Crawls.skipTimer(server, 10)).thenIdle(2)
                .thenExecute(() -> {
                    Crawls.useStairwell(crawler);
                    Crawls.useStairwell(staysOnFloorTwo);
                    Crawls.skipTimer(server, 0);
                })
                .thenWaitUntil(() -> helper.assertTrue(staysOnFloorOne.isSpectator(), "Floor 1 did not collapse"))
                .thenExecute(() -> Crawls.skipTimer(server, 10)).thenIdle(2)
                .thenExecute(() -> {
                    Crawls.useStairwell(crawler);
                    Crawls.skipTimer(server, 0);
                })
                .thenWaitUntil(() -> helper.assertTrue(staysOnFloorTwo.isSpectator(), "Floor 2 did not collapse"))
                .thenExecute(() -> assertAttribute(helper, crawler, Attributes.ATTACK_DAMAGE, 1.6))
                .thenExecute(() -> Crawls.visitFloor(crawler, FloorSpec.last().floor()))
                .thenExecute(() -> Crawls.skipTimer(server, 10)).thenIdle(2)
                .thenExecute(() -> Crawls.useStairwell(crawler))
                .thenWaitUntil(() ->
                        helper.assertTrue(lastSheet(crawler).isEmpty(), "the client still has a character sheet"))
                .thenExecute(() -> {
                    helper.assertTrue(crawler.level() == server.overworld(), "the winner is still in the Crawl");
                    assertVanillaAttributes(helper, crawler);
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aMonsterThatBurnsToDeathCreditsWhoeverHitItLast(GameTestHelper helper) {
        ServerPlayer hitter = MockCrawlers.join(helper);
        ServerPlayer bystander = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        LivingEntity shaman = shaman(helper);
        shaman.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(hitter), 1.0F);
        shaman.hurtServer(helper.getLevel(), helper.getLevel().damageSources().onFire(), Float.MAX_VALUE);
        helper.assertTrue(shaman.isDeadOrDying(), "the monster survived");
        helper.assertTrue(sheet(hitter).experience() > 0, "the hitter got no experience");
        helper.assertValueEqual(sheet(bystander).experience(), 0, "experience of the bystander");
        helper.succeed();
    }
}
