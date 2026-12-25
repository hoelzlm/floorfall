package dev.crawlmode.gametest;

import static dev.crawlmode.gametest.CreatureGameTests.PATIENCE;
import static dev.crawlmode.gametest.CreatureGameTests.crawler;
import static dev.crawlmode.gametest.CreatureGameTests.fights;
import static dev.crawlmode.gametest.CreatureGameTests.onlyAbilities;
import static dev.crawlmode.gametest.CreatureGameTests.spawn;

import dev.crawlmode.creature.AbilityPuddle;
import dev.crawlmode.creature.ChampionCreature;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.FinaleProp;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.npc.NpcTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class FinaleCreatureGameTests {
    private static final String COURT = "finale_court";
    private static final String FIRE = "finale_fire";
    private static final String CHAMPIONS = "finale_champions";
    private static final int STURDY = 200;

    private FinaleCreatureGameTests() {}

    private static ServerPlayer sturdy(GameTestHelper helper, double x, double z) {
        ServerPlayer crawler = crawler(helper);
        crawler.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY);
        crawler.setHealth(STURDY);
        move(helper, crawler, x, z);
        return crawler;
    }

    private static void move(GameTestHelper helper, ServerPlayer crawler, double x, double z) {
        stand(crawler, helper.absoluteVec(new Vec3(x, 1, z)));
    }

    private static void stand(ServerPlayer crawler, Vec3 at) {
        crawler.snapTo(at, crawler.getYRot(), 0);
    }

    private static DamageSource blade(ServerPlayer from) {
        return from.damageSources().playerAttack(from);
    }

    private static float hurt(LivingEntity victim, DamageSource source, float damage) {
        float before = victim.getHealth();
        victim.damageCooldownTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), source, damage);
        return before - victim.getHealth();
    }

    private static boolean does(CrawlCreature creature, AbilityKind kind) {
        return creature.act().filter(kind::equals).isPresent();
    }

    private static boolean performs(CrawlCreature creature, AbilityKind kind) {
        return does(creature, kind) && !creature.isWindingUp();
    }

    private static List<? extends GroundMark> marks(GameTestHelper helper, GroundMark.Form form) {
        return helper.getLevel().getEntitiesOfClass(GroundMark.class, helper.getBounds(), mark -> mark.form() == form);
    }

    private static List<FinaleProp> props(LivingEntity over, String look) {
        return over.level().getEntitiesOfClass(FinaleProp.class, over.getBoundingBox().inflate(0.5, 2, 0.5), prop -> prop.look().equals(look));
    }

    private static List<FinaleProp> masks(LivingEntity over) {
        return props(over, "mask");
    }

    private static List<FinaleProp> candles(LivingEntity over) {
        return props(over, "candle");
    }

    private static void unhurt(GameTestHelper helper, ServerPlayer crawler, String where) {
        helper.assertValueEqual(crawler.getHealth(), crawler.getMaxHealth(), "health " + where);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void maskedDuellistFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, COURT, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void waltzingPairFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, COURT, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void maskMakerFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, COURT, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void footlightImpFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, FIRE, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void burningGlassFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, FIRE, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void burntOutPrompterFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, FIRE, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void comebackKidFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHAMPIONS, Rank.GRUNT);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void oldRivalFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHAMPIONS, Rank.ELITE);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void cornerCoachFindsAndHurtsACrawler(GameTestHelper helper) {
        fights(helper, CHAMPIONS, Rank.SHAMAN);
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBlowOnARaisedGuardDoesNothingAndBringsTheLunge(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 3.5, 4.5);
        CrawlCreature duellist = onlyAbilities(spawn(helper, COURT, Rank.GRUNT, 6, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(duellist, AbilityKind.FINALE_RIPOSTE), "no guard"))
                .thenExecute(() -> helper.assertValueEqual(hurt(duellist, blade(crawler), 10), 0.0F, "harm through the guard"))
                .thenIdle(5).thenExecute(() -> unhurt(helper, crawler, "while the blade is drawn back"))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < STURDY, "no lunge")).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void whoSidestepsTheLungeFindsTheDuellistOffBalance(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 3.5, 4.5);
        CrawlCreature duellist = onlyAbilities(spawn(helper, COURT, Rank.GRUNT, 6, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(duellist, AbilityKind.FINALE_RIPOSTE), "no guard"))
                .thenExecute(() -> hurt(duellist, blade(crawler), 10))
                .thenIdle(4).thenExecute(() -> move(helper, crawler, 3.5, 7.5))
                .thenIdle(12).thenExecute(() -> {
                    unhurt(helper, crawler, "beside the lunge");
                    float lost = hurt(duellist, blade(crawler), 10);
                    helper.assertTrue(lost > 14, "off balance it lost only " + lost);
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void whoKeepsStepWithTheWaltzingPairIsNeverCut(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 3.5, 4.5);
        CrawlCreature pair = onlyAbilities(spawn(helper, COURT, Rank.ELITE, 5, 4));
        helper.onEachTick(() -> marks(helper, GroundMark.Form.REFUGE).forEach(floor -> stand(crawler, floor.position())));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(pair, AbilityKind.FINALE_WALTZ), "no waltz"))
                .thenWaitUntil(() -> helper.assertFalse(does(pair, AbilityKind.FINALE_WALTZ), "still dancing"))
                .thenExecute(() -> unhurt(helper, crawler, "in step")).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void whoIsOutOfStepIsCutAtTheEndOfABar(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 3.5, 4.5);
        CrawlCreature pair = onlyAbilities(spawn(helper, COURT, Rank.ELITE, 5, 4));
        helper.onEachTick(() -> marks(helper, GroundMark.Form.REFUGE).forEach(floor ->
                stand(crawler, pair.position().add(pair.position().subtract(floor.position()).normalize().scale(1.5)))));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(pair, AbilityKind.FINALE_WALTZ), "no waltz"))
                .thenIdle(20).thenExecute(() -> unhurt(helper, crawler, "before the bar is over"))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < STURDY, "never cut")).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aSecondMaskTakesOneBlowForAnAlly(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        CrawlCreature ally = onlyAbilities(spawn(helper, COURT, Rank.ELITE, 6, 2));
        onlyAbilities(spawn(helper, COURT, Rank.SHAMAN, 7, 6));
        helper.startSequence().thenWaitUntil(() -> helper.assertFalse(masks(ally).isEmpty(), "no second mask"))
                .thenExecute(() -> {
                    helper.assertValueEqual(hurt(ally, blade(crawler), 50), 0.0F, "harm behind the mask");
                    helper.assertTrue(hurt(ally, blade(crawler), 10) > 0, "the mask takes a second blow");
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aFootlightImpLeavesATrailOfFireThatBurns(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 2.5, 4.5);
        CrawlCreature imp = onlyAbilities(spawn(helper, FIRE, Rank.GRUNT, 7, 4));
        List<Vec3> trail = new ArrayList<>();
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(imp, AbilityKind.FINALE_BLAZE_TRAIL), "no dash"))
                .thenExecute(() -> move(helper, crawler, 2.5, 7.5))
                .thenWaitUntil(() -> helper.assertFalse(does(imp, AbilityKind.FINALE_BLAZE_TRAIL), "still running"))
                .thenExecute(() -> {
                    helper.getLevel().getEntitiesOfClass(AbilityPuddle.class, helper.getBounds()).forEach(fire -> trail.add(fire.position()));
                    helper.assertTrue(trail.size() >= 4, "only " + trail.size() + " fires");
                    crawler.setHealth(STURDY);
                    stand(crawler, trail.getFirst());
                })
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < STURDY, "the fire does not burn")).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void theBurningGlassFlaresOnWhoStandsStill(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 2.5, 4.5);
        CrawlCreature glass = onlyAbilities(spawn(helper, FIRE, Rank.ELITE, 7, 4));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(glass, AbilityKind.FINALE_BURNING_GLASS), "no light"))
                .thenExecute(() -> helper.assertValueEqual(marks(helper, GroundMark.Form.SPOT).size(), 1, "lights"))
                .thenIdle(15).thenExecute(() -> unhurt(helper, crawler, "before the light is hot"))
                .thenWaitUntil(() -> helper.assertTrue(crawler.getHealth() < STURDY, "no flare")).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void whoKeepsLeavingTheLightIsNeverBurnt(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 2.5, 4.5);
        CrawlCreature glass = onlyAbilities(spawn(helper, FIRE, Rank.ELITE, 7, 4));
        helper.onEachTick(() -> marks(helper, GroundMark.Form.SPOT).stream()
                .filter(light -> light.position().distanceTo(crawler.position()) < 1.2)
                .forEach(light -> move(helper, crawler, 2.5, light.getZ() < helper.absoluteVec(new Vec3(0, 0, 4.5)).z ? 7.5 : 1.5)));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(glass, AbilityKind.FINALE_BURNING_GLASS), "no light"))
                .thenWaitUntil(() -> helper.assertFalse(does(glass, AbilityKind.FINALE_BURNING_GLASS), "still shining"))
                .thenExecute(() -> unhurt(helper, crawler, "outside the light")).thenSucceed();
    }

    private static CrawlCreature prompter(GameTestHelper helper) {
        CrawlCreature prompter = onlyAbilities(spawn(helper, FIRE, Rank.SHAMAN, 7, 6));
        prompter.getAttribute(Attributes.MAX_HEALTH).setBaseValue(STURDY);
        prompter.setHealth(STURDY);
        return prompter;
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aHandedCandleGoesOffInTheHandsThatHoldIt(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        prompter(helper);
        float[] before = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertFalse(candles(crawler).isEmpty(), "no candle"))
                .thenIdle(90).thenExecute(() -> {
                    helper.assertFalse(candles(crawler).isEmpty(), "gone too soon");
                    before[0] = crawler.getHealth();
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(candles(crawler).isEmpty(), "still burning");
                    helper.assertTrue(before[0] - crawler.getHealth() > 5, "only " + (before[0] - crawler.getHealth()));
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aBlowPassesTheCandleOnAndItGoesOffOverThere(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        CrawlCreature prompter = prompter(helper);
        float[] before = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertFalse(candles(crawler).isEmpty(), "no candle"))
                .thenIdle(10).thenExecute(() -> {
                    hurt(prompter, blade(crawler), 5);
                    crawler.getAbilities().invulnerable = true;
                    before[0] = prompter.getHealth();
                })
                .thenIdle(2).thenExecute(() -> {
                    helper.assertTrue(candles(crawler).isEmpty(), "the crawler still holds it");
                    helper.assertFalse(candles(prompter).isEmpty(), "the prompter does not hold it");
                })
                .thenWaitUntil(() -> helper.assertTrue(before[0] - prompter.getHealth() > 30, "it lost " + (before[0] - prompter.getHealth()))).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void anOldRivalKnowsOneTrickAndLearnsTheNextOne(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        CrawlCreature rival = onlyAbilities(spawn(helper, CHAMPIONS, Rank.ELITE, 6, 4));
        DamageSource shot = crawler.damageSources().arrow(new Arrow(
                EntityTypes.ARROW, helper.getLevel()), crawler);
        helper.startSequence().thenExecuteAfter(1, () -> hurt(rival, blade(crawler), 1))
                .thenWaitUntil(() -> helper.assertTrue(performs(rival, AbilityKind.FINALE_STUDIED), "no notes"))
                .thenExecute(() -> {
                    float known = hurt(rival, blade(crawler), 20);
                    float fresh = hurt(rival, shot, 20);
                    helper.assertTrue(known > 0 && fresh > known * 3, "known " + known + ", new " + fresh);
                    float learnt = hurt(rival, shot, 20);
                    float forgotten = hurt(rival, blade(crawler), 20);
                    helper.assertTrue(forgotten > learnt * 3, "learnt " + learnt + ", forgotten " + forgotten);
                }).thenSucceed();
    }

    private static CrawlCreature inTheCorner(GameTestHelper helper, ServerPlayer crawler) {
        CrawlCreature ally = onlyAbilities(spawn(helper, CHAMPIONS, Rank.ELITE, 2, 1));
        hurt(ally, blade(crawler), 100);
        return ally;
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aThrownTowelPullsAnAllyBackAndMendsIt(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 7.5);
        CrawlCreature ally = inTheCorner(helper, crawler);
        CrawlCreature coach = onlyAbilities(spawn(helper, CHAMPIONS, Rank.SHAMAN, 7, 1));
        float before = ally.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(ally.distanceTo(coach) < 3, "still " + ally.distanceTo(coach) + " away");
            helper.assertTrue(ally.getHealth() > before + 15, "mended only to " + ally.getHealth());
        });
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void hittingTheCoachTearsTheTowel(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 7.5);
        inTheCorner(helper, crawler);
        CrawlCreature coach = onlyAbilities(spawn(helper, CHAMPIONS, Rank.SHAMAN, 7, 1));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(performs(coach, AbilityKind.FINALE_TOWEL), "no towel"))
                .thenExecute(() -> hurt(coach, blade(crawler), 30))
                .thenIdle(3).thenExecute(() -> helper.assertFalse(does(coach, AbilityKind.FINALE_TOWEL), "the towel holds")).thenSucceed();
    }

    private static ChampionCreature downed(GameTestHelper helper, ServerPlayer crawler) {
        ChampionCreature kid = (ChampionCreature) onlyAbilities(spawn(helper, CHAMPIONS, Rank.GRUNT, 6, 4));
        helper.startSequence().thenExecuteAfter(1, () -> {
            hurt(kid, blade(crawler), 500);
            helper.assertTrue(kid.isAlive() && kid.isDown(), "it does not fall");
        });
        return kid;
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aComebackKidGetsUpOnceAtTheCountOfThree(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        ChampionCreature kid = downed(helper, crawler);
        helper.startSequence().thenIdle(50).thenExecute(() -> helper.assertTrue(kid.isDown(), "up too soon"))
                .thenWaitUntil(() -> helper.assertFalse(kid.isDown(), "still down"))
                .thenExecute(() -> {
                    helper.assertValueEqual(kid.getHealth(), kid.getMaxHealth() / 2, "health after the count");
                    hurt(kid, blade(crawler), 500);
                    helper.assertFalse(kid.isAlive(), "it gets up twice");
                }).thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void blowsDoNothingToAFallenComebackKidButStandingOnItDoes(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        ChampionCreature kid = downed(helper, crawler);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            helper.assertValueEqual(hurt(kid, blade(crawler), 500), 0.0F, "harm on the floor");
            stand(crawler, kid.position().add(1, 0, 0));
        }).thenIdle(20).thenExecute(() -> helper.assertTrue(kid.isAlive(), "pinned too soon"))
                .thenWaitUntil(() -> helper.assertFalse(kid.isAlive(), "never pinned"))
                .thenExecute(() -> helper.assertTrue(marks(helper, GroundMark.Form.REFUGE).isEmpty(), "the mark stays")).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void pinningAComebackKidIsNoBlowThatHiresIt(GameTestHelper helper) {
        FloorArena arena = CallingGameTests.called(helper, "questionable_employer");
        ServerPlayer crawler = arena.crawler();
        crawler.getInventory().clearContent();
        crawler.getInventory().add(new ItemStack(NpcTypes.COIN.get(), 7));
        CrawlCreature pattern = spawn(helper, CHAMPIONS, Rank.GRUNT, 6, 4);
        ChampionCreature kid = (ChampionCreature) pattern.getType().create(arena.level(), EntitySpawnReason.COMMAND);
        pattern.discard();
        arena.place(kid, 8.5, 6.5);
        CallingGameTests.awake(helper, arena)
                .thenExecute(() -> {
                    hurt(kid, blade(crawler), 500);
                    helper.assertTrue(kid.isDown(), "it does not fall");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    crawler.setShiftKeyDown(true);
                    stand(crawler, kid.position().add(1, 0, 0));
                })
                .thenWaitUntil(() -> helper.assertFalse(kid.isAlive(), "never pinned"))
                .thenExecute(() -> helper.assertValueEqual(crawler.getInventory().countItem(NpcTypes.COIN.get()), 7, "coins left"))
                .thenSucceed();
    }

    @CrawlGameTest(maxTicks = PATIENCE)
    static void aFallenComebackKidCannotBeDraggedOffItsMark(GameTestHelper helper) {
        ServerPlayer crawler = sturdy(helper, 1.5, 4.5);
        ChampionCreature kid = downed(helper, crawler);
        helper.startSequence().thenIdle(5).thenExecute(() -> kid.teleportTo(kid.getX() - 2, kid.getY(), kid.getZ())).thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(kid.position(), marks(helper, GroundMark.Form.REFUGE).getFirst().position(),
                        "where it lies")).thenSucceed();
    }
}
