package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

final class FloorGameTests {
    private static final ResourceKey<Level> FLOOR_1 =
            ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_1"));

    private FloorGameTests() {}

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void factionMobSpawnsWithTheStatsOfItsData(GameTestHelper helper) {
        Map<String, MobDef> mobsByName = Factions.load(new StringReader(FloorSpec.readFactionData("factions"))).forFloor(1).stream()
                .flatMap(faction -> faction.mobs().values().stream())
                .collect(Collectors.toMap(MobDef::name, mob -> mob));
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Crawls.walkIntoFactionArea(crawler, 1);
        helper.succeedWhen(() -> {
            List<Mob> spawned = crawler.level().getEntitiesOfClass(Mob.class, crawler.getBoundingBox().inflate(64),
                    mob -> mob.hasCustomName() && mobsByName.containsKey(mob.getCustomName().getString()));
            helper.assertFalse(spawned.isEmpty(), "no Faction mob near the Crawler");
            for (Mob mob : spawned) {
                MobDef def = mobsByName.get(mob.getCustomName().getString());
                helper.assertValueEqual((int) mob.getMaxHealth(), def.health(), def.name() + " max health");
                helper.assertValueEqual((int) mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), def.damage(), def.name() + " damage");
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void freshCrawlGivesBackAWorkingFloor(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        ServerLevel oldFloor = crawler.level();
        helper.assertValueEqual(oldFloor.dimension(), FLOOR_1, "dimension after the Apocalypse");
        Crawls.die(crawler);
        Crawls.fresh(crawler);
        helper.assertValueEqual(crawler.level().dimension(), Level.OVERWORLD, "dimension after a fresh Crawl");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(server.getLevel(FLOOR_1) != oldFloor, "Floor 1 was not replaced"))
                .thenExecute(() -> Crawls.apocalypse(server))
                .thenExecute(() -> {
                    helper.assertTrue(crawler.level() == server.getLevel(FLOOR_1), "Crawler is not on the new Floor 1");
                    helper.assertTrue(crawler.isAlive() && !crawler.isSpectator(), "Crawler does not play on");
                    helper.assertFalse(crawler.level().getBlockState(crawler.blockPosition().below()).isAir(), "no ground under the Crawler");
                    Crawls.walkIntoFactionArea(crawler, 1);
                })
                .thenWaitUntil(() -> helper.assertFalse(crawler.level().getEntitiesOfClass(Mob.class,
                        crawler.getBoundingBox().inflate(64)).isEmpty(), "no mobs on the new Floor 1"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anApocalypseRightAfterAFreshCrawlPullsEveryoneToTheNewFloor(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer fallen = MockCrawlers.join(helper);
        ServerPlayer survivor = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        ServerLevel oldFloor = fallen.level();
        Crawls.die(fallen);
        Crawls.fresh(fallen);
        Crawls.apocalypse(server);
        ServerPlayer late = MockCrawlers.join(helper);
        helper.succeedWhen(() -> {
            for (ServerPlayer crawler : List.of(fallen, survivor, late)) {
                helper.assertTrue(crawler.level() == server.getLevel(FLOOR_1), "a Crawler was left behind on "
                        + crawler.level().dimension().identifier());
                helper.assertTrue(crawler.level() != oldFloor, "the old Floor 1 is still in use");
                helper.assertFalse(crawler.level().getBlockState(crawler.blockPosition().below()).isAir(), "no ground under a Crawler");
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theCommandAfterTheEndBeginsANewCrawlForEveryoneOnline(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer fallen = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        ServerLevel oldFloor = fallen.level();
        Crawls.die(fallen);
        ServerPlayer late = MockCrawlers.join(helper);
        helper.assertValueEqual(late.level().dimension(), Level.OVERWORLD, "dimension of someone who joins after the end");
        Crawls.apocalypse(server);
        helper.succeedWhen(() -> {
            for (ServerPlayer crawler : List.of(fallen, late)) {
                helper.assertTrue(crawler.level() == server.getLevel(FLOOR_1) && crawler.level() != oldFloor,
                        "a Crawler is on " + crawler.level().dimension().identifier());
                helper.assertFalse(crawler.isSpectator(), "a Crawler still spectates");
            }
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void anEliminatedSpectatorWhoWasAwayPlaysTheNextCrawl(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer fallen = MockCrawlers.join(helper);
        ServerPlayer other = MockCrawlers.join(helper);
        Crawls.apocalypse(server);
        ServerLevel oldFloor = fallen.level();
        Crawls.die(fallen);
        MockCrawlers.leave(fallen);
        Crawls.die(other);
        Crawls.apocalypse(server);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(server.getLevel(FLOOR_1) != oldFloor, "Floor 1 was not replaced"))
                .thenExecute(() -> {
                    ServerPlayer back = MockCrawlers.comeBackWhereTheyLeft(helper, fallen);
                    helper.assertTrue(back.level() == server.getLevel(FLOOR_1), "on " + back.level().dimension().identifier());
                    helper.assertFalse(back.isSpectator(), "still a spectator");
                })
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theTimerBarDisappearsWhenTheCrawlEnds(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(timerBars(crawler), 1, "timer bars"))
                .thenExecute(() -> Crawls.die(crawler))
                .thenWaitUntil(() -> helper.assertValueEqual(timerBars(crawler), 0, "timer bars after the end"))
                .thenSucceed();
    }

    private static int timerBars(ServerPlayer crawler) {
        int[] bars = {0};
        MockCrawlers.packets(crawler, ClientboundBossEventPacket.class).forEach(packet -> packet.dispatch(new ClientboundBossEventPacket.Handler() {
            @Override
            public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay,
                    boolean darkenScreen, boolean playMusic, boolean createWorldFog) {
                bars[0]++;
            }

            @Override
            public void remove(UUID id) {
                bars[0]--;
            }
        }));
        return bars[0];
    }
}
