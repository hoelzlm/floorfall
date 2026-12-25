package dev.crawlmode.adapter;

import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.finale.Footlights;
import dev.crawlmode.engine.finale.Reaction;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Prop;
import dev.crawlmode.finale.Spectator;
import dev.crawlmode.finale.Spectators;
import dev.crawlmode.gametest.Awake;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

final class FinaleHouseGameTests {
    private static final int LONG = 6000;
    private static final int FLOOR = 9;
    private static final int LOADED_AROUND = 4;
    private static final int ALONE_WITHIN = 48;

    private FinaleHouseGameTests() {}

    private static Cell first(GameTestHelper helper, Prop prop) {
        Crawls.apocalypse(helper.getLevel().getServer());
        return Crawls.layout(helper.getLevel().getServer(), FloorSpec.forFloor(FLOOR).orElseThrow()).cells().stream()
                .filter(cell -> !cell.template().props(prop).isEmpty() && !BossAdapter.bossCells(FLOOR).contains(cell.pos())).findFirst().orElseThrow();
    }

    private static BlockPos at(Cell cell, FloorTemplate.Marker mark) {
        return new BlockPos(cell.pos().originX() + mark.x(), FloorLayout.FLOOR_Y + mark.y(), cell.pos().originZ() + mark.z());
    }

    private static GameTestSequence arrive(GameTestHelper helper, ServerPlayer crawler, Cell cell, FloorTemplate.Marker mark) {
        BlockPos spot = at(cell, mark);
        helper.onEachTick(() -> {
            if (crawler.level().dimension().identifier().getPath().equals("floor_" + FLOOR)) {
                crawler.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
                MockCrawlers.arrive(crawler);
                crawler.level().getChunkSource().move(crawler);
                crawler.level().getEntitiesOfClass(CrawlCreature.class, crawler.getBoundingBox().inflate(ALONE_WITHIN)).forEach(CrawlCreature::discard);
            }
        });
        return helper.startSequence()
                .thenExecute(() -> Crawls.visitFloor(crawler, FLOOR))
                .thenWaitUntil(() -> helper.assertTrue(crawler.level().dimension().identifier().getPath().equals("floor_" + FLOOR), "not there yet"))
                .thenWaitUntil(() -> {
                    ChunkPos.rangeClosed(ChunkPos.containing(spot), LOADED_AROUND).forEach(chunk -> crawler.level().getChunk(chunk.x(), chunk.z()));
                    helper.assertFalse(crawler.level().getBlockState(new BlockPos(cell.pos().originX(), FloorLayout.FLOOR_Y, cell.pos().originZ()))
                            .isAir(), "the room is not built");
                    helper.assertTrue(Awake.at(helper, crawler.level(), spot), "the room sleeps");
                });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void footlightsHurtOnlyWhileTheyBurnAndNeverTakeTheLastHeart(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Cell cell = first(helper, Prop.FOOTLIGHT_FIRST);
        GameTestSequence visit = arrive(helper, crawler, cell, cell.template().props(Prop.FOOTLIGHT_FIRST).getFirst());
        helper.onEachTick(() -> crawler.removeAllEffects());
        visit.thenWaitUntil(() -> helper.assertTrue(light(crawler) == Footlights.Light.DARK, "it burns"))
                .thenExecute(() -> crawler.setHealth(crawler.getMaxHealth()))
                .thenWaitUntil(() -> helper.assertTrue(light(crawler) == Footlights.Light.BURNING, "it does not burn yet"))
                .thenExecute(() -> crawler.setHealth(3))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < 3, "no flame hurt the Crawler"))
                .thenExecuteFor(2 * Footlights.CYCLE, () -> {
                    crawler.damageCooldownTime = 0;
                    helper.assertTrue(crawler.getHealth() >= 1.9F, "the footlights left " + crawler.getHealth());
                    helper.assertTrue(crawler.isAlive(), "the footlights killed");
                })
                .thenSucceed();
    }

    private static Footlights.Light light(ServerPlayer crawler) {
        return Footlights.at(crawler.level().getGameTime(), 0);
    }

    private static List<Spectator> crowd(ServerPlayer crawler, Cell cell) {
        return crawler.level().getEntitiesOfClass(Spectator.class, new AABB(at(cell, new FloorTemplate.Marker(8, 6, 8))).inflate(8));
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = LONG)
    static void theHouseRisesForACrawlerAndThrowsHealingRoses(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Cell cell = first(helper, Prop.SPECTATOR);
        arrive(helper, crawler, cell, new FloorTemplate.Marker(8, 1, 8))
                .thenWaitUntil(() -> helper.assertFalse(crowd(crawler, cell).isEmpty(), "nobody has come"))
                .thenExecute(() -> {
                    helper.assertValueEqual(crowd(crawler, cell).size(), cell.template().props(Prop.SPECTATOR).size(), "spectators");
                    crawler.removeAllEffects();
                    Spectators.react(crawler, cell, Reaction.APPLAUSE);
                    helper.assertFalse(crawler.hasEffect(MobEffects.REGENERATION), "applause does not heal");
                    Spectators.react(crawler, cell, Reaction.OVATION);
                    helper.assertTrue(crawler.hasEffect(MobEffects.REGENERATION), "no roses");
                    helper.assertTrue(crowd(crawler, cell).stream().allMatch(one -> one.mood().equals(Optional.of(Reaction.OVATION))),
                            "somebody stays seated");
                })
                .thenWaitUntil(() -> helper.assertTrue(crowd(crawler, cell).stream().allMatch(one -> one.mood().isEmpty()), "still cheering"))
                .thenSucceed();
    }
}
