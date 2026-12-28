package dev.crawlmode.adapter;

import dev.crawlmode.adapter.SparringBout.Ring;
import dev.crawlmode.engine.arcade.Crosshair;
import dev.crawlmode.engine.boss.BossDef;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Scatter;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.settings.Difficulty;
import dev.crawlmode.engine.space.Vector;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.MockCrawlers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;

final class SparringGameTests {
    private static final int EQUIPPED = 3;
    private static final int MANY_BLOWS = 200;
    private static final float HARD_BLOW = 55;

    private SparringGameTests() {}

    @CrawlGameTest
    static void aBlowCostsTheSameAtTheEndOfALongSparringBoutAsAtItsStart(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Ring ring = new Ring(helper, helper.getLevel(), crawler, helper.absolutePos(BlockPos.ZERO), true);
        LivingEntity monster = helper.spawn(EntityTypes.ZOMBIE, 2, 2, 2);
        SparringGear.later(FloorSpec.forFloor(6).orElseThrow()).equip(helper, crawler);
        helper.runAfterDelay(EQUIPPED, () -> {
            float first = blow(ring, monster, HARD_BLOW);
            for (int i = 1; i < MANY_BLOWS; i++) {
                float cost = blow(ring, monster, HARD_BLOW);
                helper.assertTrue(cost == first, "blow " + i + " costs " + cost + ", the first " + first);
            }
            helper.succeed();
        });
    }

    @CrawlGameTest
    static void noHitOfABossOrItsVassalsTakesAllHealthFromACrawlerInArrivingGear(GameTestHelper helper) {
        Factions factions = FactionMobs.factions();
        LivingEntity monster = helper.spawn(EntityTypes.ZOMBIE, 2, 2, 2);
        List<Runnable> checks = new ArrayList<>();
        for (FloorSpec spec : FloorSpec.ALL) {
            checks.add(survives(helper, monster, factions, spec, SparringGear.arriving(spec), Difficulty.NORMAL));
            checks.add(survives(helper, monster, factions, spec, SparringGear.later(spec), Difficulty.BRUTAL));
        }
        helper.runAfterDelay(EQUIPPED, () -> {
            checks.forEach(Runnable::run);
            helper.succeed();
        });
    }

    private static Runnable survives(GameTestHelper helper, LivingEntity monster, Factions factions, FloorSpec spec, SparringGear gear,
            Difficulty difficulty) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Ring ring = new Ring(helper, helper.getLevel(), crawler, helper.absolutePos(BlockPos.ZERO), true);
        gear.equip(helper, crawler);
        return () -> hitsOfFloor(factions, spec.floor()).forEach(hit -> {
            float cost = blows(ring, monster, hit.times(), (float) (hit.damage() * difficulty.damageFactor()));
            helper.assertTrue(cost < crawler.getMaxHealth(), String.format(Locale.ROOT, "%s on %s: %s takes %.1f of %.1f health",
                    gear, difficulty.name(), hit.name(), cost, crawler.getMaxHealth()));
        });
    }

    private record Hit(String name, int times, double damage) {}

    private static List<Hit> hitsOfFloor(Factions factions, int floor) {
        List<BossDef> bosses = BossAdapter.loadBosses().all().stream()
                .filter(boss -> factions.faction(boss.factions().getFirst()).floor() == floor).toList();
        Stream<Ability> abilities = Stream.concat(
                bosses.stream().flatMap(boss -> boss.phases().stream()).flatMap(phase -> phase.attacks().stream()),
                factions.forFloor(floor).stream().flatMap(faction -> faction.mobs().values().stream()).flatMap(mob -> mob.abilities().stream()));
        return Stream.concat(abilities.distinct().map(SparringGameTests::hit),
                bosses.stream().map(boss -> new Hit(boss.id() + " melee", 1, boss.damage()))).toList();
    }

    private static Hit hit(Ability ability) {
        int atOnce = ability.kind() == AbilityKind.SCATTER ? Scatter.around(new Vector(1, 0, 0)).size() : 1;
        double worst = ability.kind() == AbilityKind.CROSSHAIR ? Crosshair.CROSSING_FACTOR : 1;
        return new Hit(ability.id(), atOnce, ability.damage() * worst);
    }

    private static float blow(Ring ring, LivingEntity monster, float damage) {
        return blows(ring, monster, 1, damage);
    }

    private static float blows(Ring ring, LivingEntity monster, int times, float damage) {
        ServerPlayer crawler = ring.crawler();
        crawler.setHealth(crawler.getMaxHealth());
        for (int i = 0; i < times; i++) {
            crawler.damageCooldownTime = 0;
            crawler.hurtServer(ring.level(), ring.level().damageSources().mobAttack(monster), damage);
        }
        float cost = crawler.getMaxHealth() - crawler.getHealth();
        ring.rest();
        return cost;
    }
}
