package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

final class NineFloorsGameTests {
    private NineFloorsGameTests() {}

    private static ResourceKey<Level> dimension(int floor) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_" + floor));
    }

    private static void assertOn(GameTestHelper helper, ServerPlayer crawler, int floor) {
        helper.assertTrue(crawler.level().dimension().equals(dimension(floor)),
                "wanted Floor " + floor + ", is on " + crawler.level().dimension().identifier());
    }

    private static Set<String> locals(int floor) {
        return Factions.shipped().forFloor(floor).stream().flatMap(faction -> faction.mobs().values().stream())
                .map(mob -> mob.entity()).collect(Collectors.toSet());
    }

    private static void assertMeetsLocals(GameTestHelper helper, ServerPlayer crawler, int floor) {
        Set<String> locals = locals(floor);
        helper.assertTrue(crawler.level().getEntitiesOfClass(Mob.class, crawler.getBoundingBox().inflate(48)).stream()
                .anyMatch(mob -> locals.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())),
                "no monster of Floor " + floor + " in its own area");
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCrawlIsPlayedDownToTheLastFloorAndWonThere(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.getAbilities().invulnerable = true;
        Crawls.apocalypse(server);
        GameTestSequence crawl = helper.startSequence();
        for (FloorSpec spec : FloorSpec.ALL) {
            crawl.thenWaitUntil(() -> assertOn(helper, crawler, spec.floor()))
                    .thenExecute(() -> Crawls.walkIntoFactionArea(crawler, spec.floor()))
                    .thenWaitUntil(() -> assertMeetsLocals(helper, crawler, spec.floor()))
                    .thenExecute(() -> Crawls.skipTimer(server, 5))
                    .thenIdle(2)
                    .thenExecute(() -> Crawls.useStairwell(crawler));
        }
        crawl.thenWaitUntil(() -> helper.assertTrue(crawler.level().dimension().equals(Level.OVERWORLD),
                        "the winner is on " + crawler.level().dimension().identifier()))
                .thenExecute(() -> helper.assertFalse(crawler.isSpectator(), "the winner was eliminated"))
                .thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 1200)
    static void anOperatorReachesEveryFloorDirectly(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        GameTestSequence visits = helper.startSequence();
        for (FloorSpec spec : FloorSpec.ALL.reversed()) {
            visits.thenExecute(() -> Crawls.visitFloor(crawler, spec.floor()))
                    .thenWaitUntil(() -> assertOn(helper, crawler, spec.floor()));
        }
        visits.thenSucceed();
    }
}
