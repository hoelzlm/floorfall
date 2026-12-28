package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.PATIENCE;
import static dev.crawlmode.gametest.CreatureGameTests.crawler;
import static dev.crawlmode.gametest.CreatureGameTests.factions;
import static dev.crawlmode.gametest.CreatureGameTests.onlyAbilities;
import static dev.crawlmode.gametest.CreatureGameTests.spawn;
import static dev.crawlmode.gametest.CreatureGameTests.succeedWhenHurt;
import static dev.crawlmode.gametest.RuinCreatureGameTests.walls;

import dev.crawlmode.creature.AbilityPuddle;
import dev.crawlmode.creature.BlindCreature;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RailCreatureGameTests {
    private static final String STAFF = "night_shift";
    private static final String BLIND = "night_burrowers";
    private static final String GANG = "night_couplers";
    private static final Input WALKS = new Input(true, false, false, false, false, false, false);

    private RailCreatureGameTests() {}

    private static boolean strikes(CrawlCreature creature, AbilityKind kind) {
        return !creature.isWindingUp() && creature.act().filter(kind::equals).isPresent();
    }

    private static ServerPlayer walledCrawler(GameTestHelper helper) {
        walls(helper);
        return crawler(helper);
    }

    private static ServerPlayer loud(ServerPlayer crawler) {
        crawler.addEffect(new MobEffectInstance(MobEffects.GLOWING, PATIENCE * 2));
        return crawler;
    }

    private static <T extends Entity> List<T> near(GameTestHelper helper, EntityType<T> type) {
        return helper.getLevel().getEntities(type, AABB.encapsulatingFullBlocks(helper.absolutePos(BlockPos.ZERO),
                helper.absolutePos(new BlockPos(8, 5, 8))), Entity::isAlive);
    }

    private static void hit(GameTestHelper helper, CrawlCreature creature, ServerPlayer crawler, float damage) {
        creature.damageCooldownTime = 0;
        creature.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), damage);
    }

    private static void fights(GameTestHelper helper, String faction, Rank rank) {
        ServerPlayer crawler = loud(walledCrawler(helper));
        succeedWhenHurt(helper, crawler, spawn(helper, faction, rank, 6, 4));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void fareWardenFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, STAFF, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void signalGuardFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, STAFF, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void platformAnnouncerFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, STAFF, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void ballastMoleFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BLIND, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void sleeperCrusherFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BLIND, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void echoMatronFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BLIND, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void railRatFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, GANG, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void doorKeeperFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, GANG, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aFuseFittersBoxShootsACrawler(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        spawn(helper, GANG, Rank.SHAMAN, 6, 4);
        helper.succeedWhen(() -> helper.assertTrue(crawler.getLastDamageSource() != null
                && near(helper, CreatureTypes.all().get("night_fuse_box").get()).contains(crawler.getLastDamageSource().getEntity()),
                "no Fuse Box hurt the Crawler"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aPenaltyFareIsCollectedAtItsEnd(GameTestHelper helper) {
        succeedWhenHurt(helper, walledCrawler(helper), onlyAbilities(spawn(helper, STAFF, Rank.GRUNT, 6, 4)));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aWardenWhoIsHitWaivesTheFare(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        CrawlCreature warden = onlyAbilities(spawn(helper, STAFF, Rank.GRUNT, 6, 4));
        int[] fined = {0};
        helper.onEachTick(() -> {
            if (strikes(warden, AbilityKind.RAIL_PENALTY)) {
                if (++fined[0] == 10) {
                    hit(helper, warden, crawler, 1);
                }
            } else if (fined[0] > 0) {
                helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health after a waived fare");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aRedSignalHurtsWhoWalksAndSparesWhoStandsStill(GameTestHelper helper) {
        ServerPlayer still = walledCrawler(helper);
        still.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 2.5)));
        ServerPlayer walker = walledCrawler(helper);
        walker.setLastClientInput(WALKS);
        CrawlCreature guard = onlyAbilities(spawn(helper, STAFF, Rank.ELITE, 6, 4));
        int[] shown = {0};
        helper.onEachTick(() -> {
            walker.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 5.5 + helper.getTick() % 2 * 0.2)));
            if (strikes(guard, AbilityKind.RAIL_HALT)) {
                shown[0]++;
            } else if (shown[0] > 0) {
                helper.assertTrue(walker.getHealth() < walker.getMaxHealth(), "the walker was not caught");
                helper.assertValueEqual(still.getHealth(), still.getMaxHealth(), "health of who stood still");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aLastCallBringsTheStaffToTheCrawler(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        CrawlCreature warden = onlyAbilities(spawn(helper, STAFF, Rank.GRUNT, 6, 6));
        onlyAbilities(spawn(helper, STAFF, Rank.SHAMAN, 6, 3));
        helper.onEachTick(() -> crawler.setHealth(crawler.getMaxHealth()));
        helper.succeedWhen(() -> {
            helper.assertTrue(warden.distanceTo(crawler) < 3.5, "the Warden stands " + warden.distanceTo(crawler) + " away");
            helper.assertTrue(helper.getLevel().noCollision(warden), "the Warden is stuck");
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBlindBeastNoticesOnlyWhoMakesNoise(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        CrawlCreature mole = onlyAbilities(spawn(helper, BLIND, Rank.GRUNT, 6, 4));
        helper.startSequence()
                .thenIdle(60)
                .thenExecuteFor(60, () -> helper.assertTrue(mole.getTarget() != crawler, "heard a Crawler who stands still"))
                .thenWaitUntil(() -> {
                    crawler.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 4.5 + helper.getTick() % 2 * 0.2)));
                    helper.assertTrue(mole.getTarget() == crawler, "does not hear steps");
                })
                .thenIdle(60)
                .thenExecute(() -> helper.assertTrue(mole.getTarget() != crawler, "still chases a silent Crawler"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBurrowedMoleIsOutOfReachAndBurstsOutUnderTheNoise(GameTestHelper helper) {
        ServerPlayer crawler = loud(walledCrawler(helper));
        BlindCreature mole = (BlindCreature) spawn(helper, BLIND, Rank.GRUNT, 6, 4);
        boolean[] dived = {false};
        helper.onEachTick(() -> {
            if (mole.isUnderground()) {
                float before = mole.getHealth();
                hit(helper, mole, crawler, 5);
                helper.assertValueEqual(mole.getHealth(), before, "health under the ground");
                dived[0] = true;
            } else if (!dived[0]) {
                crawler.setHealth(crawler.getMaxHealth());
            } else {
                helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "the burst did no harm");
                helper.assertTrue(helper.getLevel().noCollision(mole), "the mole is stuck");
                float before = mole.getHealth();
                hit(helper, mole, crawler, 5);
                helper.assertTrue(mole.getHealth() < before, "the mole cannot be hit after its return");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBurrowedMoleMissesWhoLeavesTheCircle(GameTestHelper helper) {
        ServerPlayer crawler = loud(walledCrawler(helper));
        BlindCreature mole = (BlindCreature) spawn(helper, BLIND, Rank.GRUNT, 6, 4);
        boolean[] marked = {false};
        helper.onEachTick(() -> {
            if (!marked[0]) {
                crawler.setHealth(crawler.getMaxHealth());
                near(helper, CreatureTypes.GROUND_MARK.get()).stream().findFirst().ifPresent(circle -> {
                    marked[0] = true;
                    boolean low = circle.getZ() < helper.absoluteVec(new Vec3(4, 1, 4)).z;
                    crawler.snapTo(helper.absoluteVec(new Vec3(1.5, 1, low ? 7.5 : 1.5)));
                });
            } else if (!mole.isUnderground()) {
                helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health outside the circle");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest
    static void onlyBlindBeastsAreGivenABurrow(GameTestHelper helper) {
        Set<AbilityKind> digging = Set.of(AbilityKind.RAIL_BURROW, AbilityKind.RAIL_BREACH);
        for (Faction faction : factions().all()) {
            for (MobDef mob : faction.mobs().values()) {
                if (mob.abilities().stream().anyMatch(ability -> digging.contains(ability.kind()))) {
                    helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(mob.entity()))
                            .create(helper.getLevel(), EntitySpawnReason.EVENT) instanceof BlindCreature, mob.name() + " cannot dig");
                }
            }
        }
        helper.succeed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSinkholePullsInwardsAndBitesInTheMiddle(GameTestHelper helper) {
        ServerPlayer crawler = loud(walledCrawler(helper));
        crawler.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
        onlyAbilities(spawn(helper, BLIND, Rank.ELITE, 6, 6));
        boolean[] pulled = {false};
        helper.onEachTick(() -> near(helper, CreatureTypes.PUDDLE.get()).stream().findFirst().ifPresent(hole -> {
            if (!pulled[0]) {
                helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health at the edge");
                crawler.snapTo(hole.position().add(-2.2, 0, 0));
                pulled[0] = crawler.getDeltaMovement().x > 0.05;
            } else {
                crawler.snapTo(hole.position());
                if (crawler.getHealth() < crawler.getMaxHealth()) {
                    helper.succeed();
                }
            }
        }));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anEchoMakesASilentCrawlerHeard(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        CrawlCreature matron = onlyAbilities(spawn(helper, BLIND, Rank.SHAMAN, 6, 4));
        matron.setTarget(crawler);
        CrawlCreature mole = onlyAbilities(spawn(helper, BLIND, Rank.GRUNT, 6, 6));
        helper.onEachTick(() -> {
            if (!crawler.hasEffect(MobEffects.GLOWING)) {
                crawler.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 4.5 + helper.getTick() % 2 * 0.2)));
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(crawler.hasEffect(MobEffects.GLOWING), "no echo came back"))
                .thenIdle(70)
                .thenWaitUntil(() -> {
                    helper.assertTrue(crawler.hasEffect(MobEffects.GLOWING), "the echo faded");
                    helper.assertTrue(mole.getTarget() == crawler, "the mole does not hear the echo");
                })
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aJawTrapOpensThenHoldsWhoeverStepsInAndIsGone(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        crawler.snapTo(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
        CrawlCreature rat = onlyAbilities(spawn(helper, GANG, Rank.GRUNT, 6, 6));
        AbilityPuddle[] trap = {null};
        helper.onEachTick(() -> {
            if (trap[0] == null) {
                List<AbilityPuddle> traps = near(helper, CreatureTypes.PUDDLE.get());
                if (!traps.isEmpty()) {
                    helper.assertValueEqual(traps.size(), 3, "traps");
                    helper.assertTrue(traps.stream().noneMatch(laid -> laid.distanceTo(crawler) < laid.radius()), "a trap under the feet");
                    helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health before the step");
                    trap[0] = traps.getFirst();
                }
            } else if (trap[0].isAlive()) {
                crawler.snapTo(trap[0].position());
            } else {
                helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "the trap did no harm");
                helper.assertTrue(crawler.hasEffect(MobEffects.SLOWNESS), "the trap did not hold");
                helper.assertTrue(rat.isAlive(), "the rat is gone");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aCarriageDoorStopsBlowsFromTheFrontOnly(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        ServerPlayer behind = walledCrawler(helper);
        CrawlCreature keeper = onlyAbilities(spawn(helper, GANG, Rank.ELITE, 5, 4));
        helper.onEachTick(() -> {
            keeper.setTarget(crawler);
            if (keeper.isWindingUp()) {
                keeper.setYHeadRot(-90);
            }
            if (strikes(keeper, AbilityKind.RAIL_GUARD) && keeper.actProgress(0) > 0.1F) {
                Vec3 ahead = Vec3.directionFromRotation(0, keeper.yBodyRot);
                Vec3 back = keeper.position().subtract(ahead.scale(1.8));
                behind.snapTo(back.x, back.y, back.z);
                float before = keeper.getHealth();
                hit(helper, keeper, crawler, 5);
                helper.assertValueEqual(keeper.getHealth(), before, "health after a blow on the door");
                hit(helper, keeper, behind, 5);
                helper.assertTrue(keeper.getHealth() < before, "the door covers the back");
                helper.succeed();
            }
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aFitterPlugsInABoxAndTheWireBetweenThemShocks(GameTestHelper helper) {
        ServerPlayer crawler = walledCrawler(helper);
        CrawlCreature fitter = onlyAbilities(spawn(helper, GANG, Rank.SHAMAN, 6, 4));
        float[] health = {0};
        helper.onEachTick(() -> {
            List<CrawlCreature> boxes = near(helper, CreatureTypes.all().get("night_fuse_box").get());
            if (!boxes.isEmpty() && strikes(fitter, AbilityKind.RAIL_WIRE)) {
                Vec3 middle = boxes.getFirst().position().add(fitter.position()).scale(0.5);
                crawler.snapTo(middle.x, helper.absoluteVec(new Vec3(0, 1, 0)).y, middle.z);
                if (health[0] == 0) {
                    crawler.setHealth(crawler.getMaxHealth());
                    health[0] = crawler.getHealth();
                } else if (crawler.getHealth() < health[0] && crawler.getLastDamageSource().getEntity() == fitter) {
                    helper.succeed();
                }
            } else {
                crawler.setHealth(crawler.getMaxHealth());
                health[0] = 0;
            }
        });
    }
}
