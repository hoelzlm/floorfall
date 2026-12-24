package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.PATIENCE;
import static dev.crawlmode.gametest.CreatureGameTests.crawler;
import static dev.crawlmode.gametest.CreatureGameTests.fights;
import static dev.crawlmode.gametest.CreatureGameTests.onlyAbilities;
import static dev.crawlmode.gametest.CreatureGameTests.spawn;
import static dev.crawlmode.gametest.CreatureGameTests.strikesFrom;
import static dev.crawlmode.gametest.CreatureGameTests.succeedWhenHurt;

import dev.crawlmode.creature.AbilityMissile;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class ArcadeCreatureGameTests {
    private static final String CREW = "arcade_salvage_crew";
    private static final String CRABS = "arcade_shoplifters";
    private static final String CHORUS = "arcade_chorus";
    private static final int LAST = 8;

    private ArcadeCreatureGameTests() {}

    private static boolean strikes(CrawlCreature creature, AbilityKind kind) {
        return !creature.isWindingUp() && creature.act().filter(kind::equals).isPresent();
    }

    private static void flood(GameTestHelper helper, int layers) {
        for (int y = 1; y <= layers; y++) {
            for (int x = 0; x <= LAST; x++) {
                for (int z = 0; z <= LAST; z++) {
                    boolean rim = x == 0 || z == 0 || x == LAST || z == LAST;
                    Block block = rim ? Blocks.GLASS : Blocks.WATER;
                    helper.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
    }

    private static void endure(GameTestHelper helper, ServerPlayer crawler) {
        crawler.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        helper.onEachTick(() -> crawler.setHealth(crawler.getMaxHealth()));
    }

    private static void hit(GameTestHelper helper, ServerPlayer from, CrawlCreature creature, float damage) {
        creature.damageCooldownTime = 0;
        creature.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(from), damage);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void bubbleDeckhandFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CREW, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void bellDiverFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CREW, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void pumpKeeperFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CREW, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void tillCrabFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CRABS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void safecrackerCrabFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CRABS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void pearlBrokerFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CRABS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void liveWireFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHORUS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void sirenTenorFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHORUS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void highNoteFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHORUS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBubbleLiftsWhoeverItReaches(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        onlyAbilities(spawn(helper, CREW, Rank.GRUNT, 7, 4));
        helper.succeedWhen(() -> helper.assertTrue(crawler.hasEffect(MobEffects.LEVITATION), "not lifted"));
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aStruckBubblePopsAndHurtsNobody(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature deckhand = onlyAbilities(spawn(helper, CREW, Rank.GRUNT, 7, 4));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(bubbles(helper, deckhand).isEmpty(), "no bubble"))
                .thenExecute(() -> {
                    AbilityMissile bubble = bubbles(helper, deckhand).getFirst();
                    helper.assertTrue(bubble.isPickable(), "nobody can aim at the bubble");
                    crawler.attack(bubble);
                    helper.assertTrue(bubble.isRemoved(), "the bubble is still there");
                    deckhand.discard();
                })
                .thenIdle(40)
                .thenExecute(() -> helper.assertFalse(crawler.hasEffect(MobEffects.LEVITATION), "lifted by a popped bubble"))
                .thenSucceed();
    }

    private static List<? extends AbilityMissile> bubbles(GameTestHelper helper, CrawlCreature owner) {
        return helper.getLevel().getEntities(CreatureTypes.MISSILE.get(), missile -> missile.getOwner() == owner);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anUndertowDragsTheCrawlerInAndSlamsAtTheEnd(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature diver = onlyAbilities(spawn(helper, CREW, Rank.ELITE, 6, 4));
        boolean[] dragged = {false};
        helper.onEachTick(() -> {
            if (strikes(diver, AbilityKind.DRAG) && crawler.getDeltaMovement().x > 0.1) {
                dragged[0] = true;
                crawler.snapTo(helper.absoluteVec(new Vec3(4.6, 1, 4.5)));
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(dragged[0], "not dragged");
            helper.assertTrue(crawler.getHealth() < crawler.getMaxHealth(), "not slammed");
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anUndertowDoesNotReachBehindAWall(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature diver = onlyAbilities(spawn(helper, CREW, Rank.ELITE, 6, 4));
        boolean[] sheltered = {false};
        helper.onEachTick(() -> {
            if (diver.isWindingUp() && !sheltered[0]) {
                sheltered[0] = true;
                BlockPos.betweenClosed(3, 1, 0, 3, 5, LAST).forEach(at -> helper.setBlock(at, Blocks.STONE));
            }
            helper.assertTrue(crawler.getDeltaMovement().x < 0.1, "dragged through a wall");
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(sheltered[0], "it never hauls"))
                .thenIdle(100)
                .thenExecute(() -> helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health behind the wall"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSeaMineIsLaidAndGoesOff(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature keeper = onlyAbilities(spawn(helper, CREW, Rank.SHAMAN, 7, 4));
        helper.succeedWhen(() -> {
            helper.getLevel().getEntitiesOfClass(CrawlCreature.class, keeper.getBoundingBox().inflate(6),
                    other -> other != keeper && other.hasCustomName() && other.getCustomName().getString().equals("Sea Mine"))
                    .forEach(mine -> crawler.snapTo(mine.position().add(1.2, 0, 0)));
            helper.assertTrue(crawler.getLastDamageSource() != null && crawler.getLastDamageSource().getEntity() != keeper
                    && crawler.getHealth() < crawler.getMaxHealth(), "no mine went off");
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aClosedTillTurnsBlowsAsideFromTheFrontOnly(GameTestHelper helper) {
        ServerPlayer front = crawler(helper);
        ServerPlayer behind = crawler(helper);
        endure(helper, front);
        behind.getAbilities().invulnerable = true;
        behind.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 7.5)));
        CrawlCreature crab = onlyAbilities(spawn(helper, CRABS, Rank.GRUNT, 5, 4));
        helper.succeedWhen(() -> {
            helper.assertTrue(strikes(crab, AbilityKind.GUARD), "the till is open");
            Vec3 way = Vec3.directionFromRotation(0, crab.getYRot());
            front.snapTo(crab.position().add(way.scale(1.5)));
            behind.snapTo(crab.position().subtract(way.scale(1.5)));
            float before = crab.getHealth();
            hit(helper, front, crab, 6);
            helper.assertValueEqual(crab.getHealth(), before, "health after a blow from the front");
            hit(helper, behind, crab, 6);
            helper.assertTrue(crab.getHealth() < before, "unhurt from behind");
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aDeadlockHoldsUntilItIsHitHardEnough(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        endure(helper, crawler);
        CrawlCreature crab = onlyAbilities(spawn(helper, CRABS, Rank.ELITE, 4, 4));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(strikes(crab, AbilityKind.CLAMP) && crawler.hasEffect(MobEffects.SLOWNESS), "not held"))
                .thenExecute(() -> hit(helper, crawler, crab, 4))
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(strikes(crab, AbilityKind.CLAMP), "a scratch opened the claw");
                    hit(helper, crawler, crab, 25);
                })
                .thenIdle(2)
                .thenExecuteFor(20, () -> helper.assertTrue(crab.act().isEmpty(), "it does " + crab.act()))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aLoosePearlComesBackOffTheWall(GameTestHelper helper) {
        ArmsBench.wall(helper);
        ServerPlayer crawler = crawler(helper);
        CrawlCreature broker = onlyAbilities(spawn(helper, CRABS, Rank.SHAMAN, 2, 4));
        boolean[] turned = {false};
        crawler.snapTo(helper.absoluteVec(new Vec3(6.5, 1, 4.5)));
        helper.onEachTick(() -> bubbles(helper, broker).forEach(pearl -> {
            Vec3 at = helper.relativeVec(pearl.position());
            crawler.snapTo(helper.absoluteVec(new Vec3(6.5, 1, turned[0] ? 4.5 : 1.5)));
            turned[0] |= pearl.getDeltaMovement().x < 0 && at.x > 5;
        }));
        helper.succeedWhen(() -> helper.assertTrue(turned[0], "the pearl never came back"));
    }

    private static void shortCircuits(GameTestHelper helper, boolean dry) {
        flood(helper, 1);
        ServerPlayer crawler = crawler(helper);
        if (dry) {
            helper.setBlock(new BlockPos(1, 1, 4), Blocks.STONE);
        }
        crawler.snapTo(helper.absoluteVec(new Vec3(1.5, dry ? 2 : 1, 4.5)));
        CrawlCreature eel = onlyAbilities(spawn(helper, CHORUS, Rank.GRUNT, 6, 4));
        if (!dry) {
            succeedWhenHurt(helper, crawler, eel);
            return;
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(eel.isWindingUp(), "it never sparks"))
                .thenIdle(60)
                .thenExecute(() -> helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health on dry ground"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aShortCircuitHurtsWhoeverStandsInTheWater(GameTestHelper helper) {
        shortCircuits(helper, false);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aShortCircuitSparesWhoeverStandsOnDryGround(GameTestHelper helper) {
        shortCircuits(helper, true);
    }

    private static void serenades(GameTestHelper helper, float yaw, boolean pulled) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature tenor = onlyAbilities(spawn(helper, CHORUS, Rank.ELITE, 7, 4));
        boolean[] walked = {false};
        helper.onEachTick(() -> {
            ArmsBench.turn(crawler, yaw, 0);
            walked[0] |= crawler.getDeltaMovement().x > 0.1;
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(strikes(tenor, AbilityKind.LURE), "it never sings"))
                .thenWaitUntil(() -> helper.assertFalse(strikes(tenor, AbilityKind.LURE), "it sings on"))
                .thenExecute(() -> helper.assertValueEqual(walked[0], pulled, "walked towards the singer"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSerenadePullsWhoeverLooksAtTheSinger(GameTestHelper helper) {
        serenades(helper, -90, true);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSerenadeLeavesWhoeverLooksAwayAlone(GameTestHelper helper) {
        serenades(helper, 90, false);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aTopNoteReachesTheWholeRoom(GameTestHelper helper) {
        strikesFrom(helper, CHORUS, Rank.SHAMAN, 7);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aTopNoteBreaksWhenTheSingerIsHit(GameTestHelper helper) {
        ServerPlayer crawler = crawler(helper);
        CrawlCreature singer = onlyAbilities(spawn(helper, CHORUS, Rank.SHAMAN, 7, 4));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(singer.isWindingUp(), "she never breathes in"))
                .thenExecute(() -> hit(helper, crawler, singer, 22))
                .thenIdle(2)
                .thenExecuteFor(30, () -> helper.assertTrue(singer.act().isEmpty(), "she does " + singer.act()))
                .thenExecute(() -> helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health"))
                .thenSucceed();
    }

    private static void climbsOut(GameTestHelper helper, String faction, Rank rank) {
        flood(helper, 1);
        BlockPos.betweenClosed(1, 1, 1, 3, 1, 7).forEach(at -> helper.setBlock(at, Blocks.STONE));
        ServerPlayer crawler = crawler(helper);
        crawler.snapTo(helper.absoluteVec(new Vec3(1.5, 2, 4.5)));
        endure(helper, crawler);
        CrawlCreature monster = spawn(helper, faction, rank, 6, 4);
        helper.succeedWhen(() -> {
            Vec3 at = helper.relativeVec(monster.position());
            helper.assertTrue(at.y >= 1.9 && at.x < 4, monster.getName().getString() + " is still at " + at);
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aDiverWadesAndClimbsOutOfTheWater(GameTestHelper helper) {
        climbsOut(helper, CREW, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aCrabWadesAndClimbsOutOfTheWater(GameTestHelper helper) {
        climbsOut(helper, CRABS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anEelWadesAndClimbsOutOfTheWater(GameTestHelper helper) {
        climbsOut(helper, CHORUS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void noMonsterDrowns(GameTestHelper helper) {
        flood(helper, 4);
        List<CrawlCreature> monsters = List.of(onlyAbilities(spawn(helper, CREW, Rank.GRUNT, 2, 2)),
                onlyAbilities(spawn(helper, CRABS, Rank.GRUNT, 4, 4)), onlyAbilities(spawn(helper, CHORUS, Rank.SHAMAN, 6, 6)),
                onlyAbilities(spawn(helper, "wild_beasts", Rank.GRUNT, 2, 6)));
        monsters.forEach(monster -> monster.setAirSupply(5));
        helper.runAfterDelay(80, () -> {
            for (CrawlCreature monster : monsters) {
                helper.assertValueEqual(monster.getHealth(), monster.getMaxHealth(), "health of the " + monster.getName().getString());
            }
            helper.succeed();
        });
    }

    @CrawlGameTest
    static void explosivesSettleAndGoOffInWater(GameTestHelper helper) {
        flood(helper, 1);
        ServerPlayer thrower = ArmsBench.crawlerHolding(helper, "short_fuse");
        ArmsBench.turn(thrower, thrower.getYRot(), 50);
        var monster = ArmsBench.tough(ArmsBench.monster(helper, 5, 4));
        ArmsBench.use(thrower);
        helper.succeedWhen(() -> ArmsBench.assertHurt(helper, List.of(monster)));
    }
}
