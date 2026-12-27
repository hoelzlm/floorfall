package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.PATIENCE;
import static dev.crawlmode.gametest.CreatureGameTests.crawler;
import static dev.crawlmode.gametest.CreatureGameTests.fights;
import static dev.crawlmode.gametest.CreatureGameTests.onlyAbilities;
import static dev.crawlmode.gametest.CreatureGameTests.spawn;

import dev.crawlmode.creature.AbilityPuddle;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class HothouseCreatureGameTests {
    private static final String BEDS = "hothouse_hungry_beds";
    private static final String ORDER = "hothouse_damp_order";
    private static final String KEEPERS = "hothouse_glass_keepers";
    private static final float BLOW = 10;

    private HothouseCreatureGameTests() {}

    @CrawlGameTest(maxTicks = PATIENCE)
    static void snaplingFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BEDS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void pitcherHulkFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BEDS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void nectarNurseFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, BEDS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void dampNoviceFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, ORDER, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void capFriarFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, ORDER, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void threadCantorFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, ORDER, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void latchbugFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, KEEPERS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void hedgeBarberFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, KEEPERS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void scentWardenFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, KEEPERS, Rank.SHAMAN);
    }

    private static boolean strikes(CrawlCreature creature, AbilityKind kind) {
        return !creature.isWindingUp() && creature.act().filter(kind::equals).isPresent();
    }

    private static boolean winds(CrawlCreature creature, AbilityKind kind) {
        return creature.isWindingUp() && creature.act().filter(kind::equals).isPresent();
    }

    private static GameTestSequence until(GameTestSequence sequence, GameTestHelper helper, CrawlCreature creature, AbilityKind kind) {
        return sequence.thenWaitUntil(() -> helper.assertTrue(strikes(creature, kind), kind + " never comes"));
    }

    private static void keepAlive(GameTestHelper helper, LivingEntity... all) {
        helper.onEachTick(() -> {
            for (LivingEntity one : all) {
                if (one.isAlive()) {
                    one.setHealth(one.getMaxHealth());
                }
            }
        });
    }

    private static float hit(GameTestHelper helper, ServerPlayer crawler, CrawlCreature creature) {
        creature.damageCooldownTime = 0;
        float before = creature.getHealth();
        creature.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), BLOW);
        creature.damageCooldownTime = 0;
        return before - creature.getHealth();
    }

    private static void stand(GameTestHelper helper, Entity who, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 1, z));
        who.teleportTo(at.x, at.y, at.z);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSnaplingThatBitesNothingIsStuckAndHurtsTwiceAsMuch(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature snapling = onlyAbilities(spawn(helper, BEDS, Rank.GRUNT, 2, 4));
        until(helper.startSequence().thenWaitUntil(() -> helper.assertTrue(winds(snapling, AbilityKind.HOTHOUSE_CLAMP), "it does not open its jaws"))
                .thenExecute(() -> stand(helper, crawler, 6.5, 1.5)), helper, snapling, AbilityKind.HOTHOUSE_CLAMP)
                .thenExecute(() -> helper.assertValueEqual(hit(helper, crawler, snapling), 2 * BLOW, "harm to a stuck Snapling"))
                .thenWaitUntil(() -> helper.assertTrue(snapling.act().isEmpty(), "stuck for good"))
                .thenExecute(() -> helper.assertValueEqual(hit(helper, crawler, snapling), BLOW, "harm to a free Snapling"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSnaplingHoldsWhomItCaughtAndBitesAgain(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature snapling = onlyAbilities(spawn(helper, BEDS, Rank.GRUNT, 2, 4));
        int[] bites = {0};
        helper.onEachTick(() -> {
            if (crawler.getHealth() < crawler.getMaxHealth()) {
                if (crawler.getLastDamageSource().getEntity() == snapling) {
                    helper.assertTrue(crawler.hasEffect(MobEffects.SLOWNESS), "caught, but not held");
                    bites[0]++;
                }
                crawler.setHealth(crawler.getMaxHealth());
            }
        });
        until(helper.startSequence(), helper, snapling, AbilityKind.HOTHOUSE_CLAMP)
                .thenWaitUntil(() -> helper.assertTrue(snapling.act().isEmpty(), "it never lets go"))
                .thenExecute(() -> helper.assertValueEqual(bites[0], 3, "bites"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSwallowedCrawlerCutsItsWayOut(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature hulk = onlyAbilities(spawn(helper, BEDS, Rank.ELITE, 3, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(crawler.getVehicle() == hulk, "not swallowed"))
                .thenExecute(() -> {
                    crawler.setShiftKeyDown(true);
                    crawler.stopRiding();
                    helper.assertTrue(crawler.getVehicle() == hulk, "climbed out by sneaking");
                    crawler.setShiftKeyDown(false);
                    hit(helper, crawler, hulk);
                    hit(helper, crawler, hulk);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getVehicle() == hulk, "two blows are enough");
                    hit(helper, crawler, hulk);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getVehicle() == null, "still inside after three blows");
                    helper.assertTrue(hulk.hasEffect(MobEffects.SLOWNESS), "the Hulk shrugs it off");
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aHulkSpitsOutWhomItSwallowedWhenItDies(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature hulk = onlyAbilities(spawn(helper, BEDS, Rank.ELITE, 3, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(crawler.getVehicle() == hulk, "not swallowed"))
                .thenExecute(() -> hulk.kill(helper.getLevel()))
                .thenIdle(1)
                .thenExecute(() -> helper.assertTrue(crawler.getVehicle() == null, "swallowed by a dead Hulk"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aPoolOfNectarFeedsThePlantsAndHoldsTheCrawler(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature hulk = spawn(helper, BEDS, Rank.ELITE, 4, 4);
        hulk.setNoAi(true);
        hulk.setHealth(30);
        onlyAbilities(spawn(helper, BEDS, Rank.SHAMAN, 7, 6));
        helper.startSequence().thenWaitUntil(() -> {
            List<AbilityPuddle> pools = helper.getLevel().getEntities(CreatureTypes.PUDDLE.get(), hulk.getBoundingBox().inflate(0.5), pool -> true).stream()
                    .map(AbilityPuddle.class::cast).toList();
            helper.assertFalse(pools.isEmpty(), "no pool at the wounded Hulk");
        }).thenExecute(() -> stand(helper, crawler, 3.2, 4.5)).thenWaitUntil(() -> {
            helper.assertTrue(hulk.getHealth() >= 40, "the Hulk has " + hulk.getHealth());
            helper.assertTrue(crawler.hasEffect(MobEffects.SLOWNESS), "the nectar does not stick");
        }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aLoweredCapStopsBlowsFromTheFrontButNotFromBehind(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature friar = onlyAbilities(spawn(helper, ORDER, Rank.ELITE, 5, 4));
        helper.onEachTick(() -> {
            if (winds(friar, AbilityKind.HOTHOUSE_SHELTER)) {
                friar.setYHeadRot(-90);
            }
        });
        until(helper.startSequence(), helper, friar, AbilityKind.HOTHOUSE_SHELTER)
                .thenExecute(() -> {
                    helper.assertValueEqual(hit(helper, crawler, friar), 0F, "harm from the front");
                    stand(helper, crawler, 7.5, 4.5);
                    helper.assertValueEqual(hit(helper, crawler, friar), 1.5F * BLOW, "harm from behind");
                })
                .thenWaitUntil(() -> helper.assertTrue(friar.act().isEmpty(), "ducks for good"))
                .thenExecute(() -> helper.assertValueEqual(hit(helper, crawler, friar), BLOW, "harm without the cap"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aCrawlerWhoCrossesTheThreadCutsIt(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature friar = spawn(helper, ORDER, Rank.ELITE, 2, 7);
        friar.setNoAi(true);
        CrawlCreature cantor = onlyAbilities(spawn(helper, ORDER, Rank.SHAMAN, 7, 7));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(friar.hasEffect(MobEffects.RESISTANCE), "nobody is tied"))
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(strikes(cantor, AbilityKind.HOTHOUSE_THREAD), "the thread broke by itself");
                    stand(helper, crawler, 5, 7.5);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertFalse(friar.hasEffect(MobEffects.RESISTANCE), "still protected");
                    helper.assertTrue(cantor.act().isEmpty() && cantor.hasEffect(MobEffects.SLOWNESS), "the Cantor feels nothing");
                }).thenSucceed();
    }

    private static CrawlCreature stub(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature novice = spawn(helper, ORDER, Rank.GRUNT, 4, 4);
        novice.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(crawler), 1000);
        List<CrawlCreature> left = near(helper, "hothouse_novice_stub");
        helper.assertValueEqual(left.size(), 1, "stubs");
        return left.getFirst();
    }

    private static List<CrawlCreature> near(GameTestHelper helper, String id) {
        return helper.getLevel().getEntitiesOfClass(CrawlCreature.class, new AABB(helper.absolutePos(new BlockPos(4, 1, 4))).inflate(3),
                found -> found.isAlive() && found.getType() == CreatureTypes.all().get(id).get());
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aNoviceGrowsBackFromItsStubInTheShade(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
            }
        }
        CrawlCreature[] stub = new CrawlCreature[1];
        helper.startSequence().thenIdle(10).thenExecute(() -> stub[0] = stub(helper))
                .thenWaitUntil(() -> helper.assertFalse(near(helper, "hothouse_damp_novice").isEmpty(), "nothing grew"))
                .thenExecute(() -> {
                    helper.assertTrue(stub[0].isRemoved(), "the stub is still there");
                    near(helper, "hothouse_damp_novice").getFirst().kill(helper.getLevel());
                    helper.assertTrue(near(helper, "hothouse_novice_stub").isEmpty(), "it grows back for ever");
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aStubWithersInTheSun(GameTestHelper helper) {
        CrawlCreature[] stub = new CrawlCreature[1];
        helper.startSequence().thenIdle(10).thenExecute(() -> stub[0] = stub(helper))
                .thenWaitUntil(() -> helper.assertFalse(stub[0].isAlive(), "the sun does nothing"))
                .thenIdle(20)
                .thenExecute(() -> helper.assertTrue(near(helper, "hothouse_damp_novice").isEmpty(), "it grew all the same"))
                .thenSucceed();
    }

    private static boolean rides(CrawlCreature bug, ServerPlayer crawler) {
        return strikes(bug, AbilityKind.HOTHOUSE_LATCH) && bug.position().distanceTo(crawler.position()) < 1.3 && bug.getY() > crawler.getY() + 0.5;
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aLatchbugBitesOnUntilItsVictimHasJumpedTwice(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature bug = onlyAbilities(spawn(helper, KEEPERS, Rank.GRUNT, 5, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(rides(bug, crawler), "it holds on to nobody"))
                .thenIdle(6)
                .thenExecute(() -> {
                    stand(helper, crawler, 4.5, 6.5);
                })
                .thenIdle(2)
                .thenExecute(crawler::jumpFromGround)
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(rides(bug, crawler), "one jump is enough");
                    crawler.jumpFromGround();
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertFalse(strikes(bug, AbilityKind.HOTHOUSE_LATCH), "still on the back after two jumps");
                    helper.assertTrue(bug.hasEffect(MobEffects.SLOWNESS), "not stunned");
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void theBitesOfALatchbugDoNotPushItsVictimAbout(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature bug = onlyAbilities(spawn(helper, KEEPERS, Rank.GRUNT, 5, 4));
        float[] before = new float[1];
        double[] pushed = new double[1];
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(rides(bug, crawler), "it holds on to nobody"))
                .thenIdle(6)
                .thenExecute(() -> {
                    before[0] = crawler.getHealth();
                    crawler.setDeltaMovement(Vec3.ZERO);
                })
                .thenExecuteFor(25, () -> pushed[0] = Math.max(pushed[0], crawler.getDeltaMovement().horizontalDistance()))
                .thenExecute(() -> {
                    helper.assertTrue(crawler.getHealth() < before[0], "it does not bite");
                    helper.assertTrue(pushed[0] < 0.05, "pushed by a bite in the back: " + pushed[0]);
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void waterTakesALatchbugOff(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature bug = onlyAbilities(spawn(helper, KEEPERS, Rank.GRUNT, 5, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(rides(bug, crawler), "it holds on to nobody"))
                .thenExecute(() -> helper.setBlock(BlockPos.containing(helper.relativeVec(crawler.position())), Blocks.WATER))
                .thenIdle(4)
                .thenExecute(() -> helper.assertFalse(strikes(bug, AbilityKind.HOTHOUSE_LATCH), "it likes the water"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void theShearsHurtAtArmsLengthAndMissWhoeverStepsInside(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        ServerPlayer close = MockCrawlers.join(helper);
        CrawlCreature barber = onlyAbilities(spawn(helper, KEEPERS, Rank.ELITE, 5, 4));
        int[] cuts = {0};
        helper.onEachTick(() -> {
            Vec3 inside = barber.position().add(-1.4, 0, 0);
            close.teleportTo(inside.x, inside.y, inside.z);
            helper.assertFalse(close.getLastDamageSource() != null && close.getLastDamageSource().getEntity() == barber
                    && strikes(barber, AbilityKind.HOTHOUSE_SHEAR), "cut although inside the shears");
            close.setHealth(close.getMaxHealth());
            boolean cut = crawler.getHealth() < crawler.getMaxHealth() && crawler.getLastDamageSource().getEntity() == barber;
            cuts[0] += cut && strikes(barber, AbilityKind.HOTHOUSE_SHEAR) ? 1 : 0;
            crawler.setHealth(crawler.getMaxHealth());
        });
        helper.succeedWhen(() -> helper.assertTrue(cuts[0] >= 2, "the shears do not reach"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aScentDrivesTheInsectsMadUntilItIsWashedOff(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        keepAlive(helper, crawler);
        CrawlCreature bug = spawn(helper, KEEPERS, Rank.GRUNT, 4, 7);
        bug.setNoAi(true);
        onlyAbilities(spawn(helper, KEEPERS, Rank.SHAMAN, 6, 4));
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(crawler.hasEffect(MobEffects.GLOWING), "no scent");
            helper.assertFalse(crawler.hasEffect(MobEffects.SPEED), "the scent helps its victim");
            helper.assertTrue(bug.hasEffect(MobEffects.SPEED) && bug.hasEffect(MobEffects.STRENGTH), "the bug smells nothing");
        }).thenExecute(() -> helper.setBlock(BlockPos.containing(helper.relativeVec(crawler.position())), Blocks.WATER))
                .thenIdle(4)
                .thenExecute(() -> {
                    helper.assertFalse(crawler.hasEffect(MobEffects.GLOWING), "it does not wash off");
                    helper.assertFalse(bug.hasEffect(MobEffects.SPEED), "the bug still smells it");
                }).thenSucceed();
    }
}
