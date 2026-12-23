package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityStep;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class BossFightTest {
    private static final String SIGHTS = " particle=minecraft:poof sound=minecraft:entity.ravager.roar";
    private static final Ability SWEEP = ability("sweep slam cooldown=40 windup=20 range=0-9 damage=5 radius=4");
    private static final Ability BOLT = ability("bolt shoot cooldown=40 windup=20 range=0-20 damage=5 speed=1 look=ember");
    private static final Ability WIND = ability("wind overload cooldown=40 windup=80 damage=20 radius=9 breaks=30 stun=50");
    private static final double MAX_HEALTH = 200;

    private static final class Scene implements BossScene {
        private boolean crawler = true;
        private double health = MAX_HEALTH;
        private int helpers;

        @Override
        public boolean crawlerInLair() {
            return crawler;
        }

        @Override
        public boolean hasTarget() {
            return crawler;
        }

        @Override
        public boolean seesTarget() {
            return crawler;
        }

        @Override
        public double targetDistance() {
            return 5;
        }

        @Override
        public double healthShare() {
            return health / MAX_HEALTH;
        }

        @Override
        public int helpers() {
            return helpers;
        }

        @Override
        public boolean allyWithin(double radius, boolean onlyWounded) {
            return false;
        }
    }

    private final Scene scene = new Scene();

    private static Ability ability(String text) {
        return Ability.parse(OptionLine.parse("ability " + text + SIGHTS));
    }

    private static BossPhase phase(double from, Ability... attacks) {
        return new BossPhase(from, List.of(attacks), List.of(), false, 1);
    }

    private static BossFight fight(BossPhase... phases) {
        return new BossFight(new BossDef("a", "minecraft:ravager", "A", 200, 5, LootTier.GOLD, false, BossBar.RED,
                phases[0].attacks().getFirst(), List.of(phases), Map.of()), bound -> 0);
    }

    private List<BossStep> run(BossFight fight, int ticks) {
        List<BossStep> steps = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            steps.add(fight.tick(scene));
        }
        return steps;
    }

    private void runUntil(BossFight fight, Predicate<BossStep> wanted) {
        for (int i = 0; i < 1000; i++) {
            if (wanted.test(fight.tick(scene))) {
                return;
            }
        }
        throw new AssertionError("never happened");
    }

    private BossFight begun(BossPhase... phases) {
        BossFight fight = fight(phases);
        run(fight, BossFight.ENTRANCE_TICKS + 1);
        return fight;
    }

    private void hit(BossFight fight, double damage) {
        scene.health -= fight.admit(damage, scene.health, MAX_HEALTH, scene.helpers);
    }

    private static List<String> strikes(List<BossStep> steps) {
        return steps.stream().filter(step -> step instanceof BossStep.Act(AbilityStep.Strike ignored))
                .map(step -> ((AbilityStep.Strike) ((BossStep.Act) step).step()).ability().id()).toList();
    }

    @Test
    void aBossWaitsUntilACrawlerComesInAndThenMakesItsEntrance() {
        BossFight fight = fight(phase(1, SWEEP), phase(0.5, BOLT));
        scene.crawler = false;
        assertTrue(run(fight, 300).stream().allMatch(new BossStep.Wait()::equals));
        assertFalse(fight.isAwake());

        scene.crawler = true;
        List<BossStep> steps = run(fight, BossFight.ENTRANCE_TICKS + 1);
        assertEquals(new BossStep.Enter(true), steps.getFirst());
        assertEquals(1, steps.stream().filter(new BossStep.Enter(true)::equals).count());
        assertInstanceOf(BossStep.Act.class, steps.getLast());
    }

    @Test
    void nothingHurtsItBeforeTheFightHasBegun() {
        BossFight fight = fight(phase(1, SWEEP), phase(0.5, BOLT));
        hit(fight, 50);
        run(fight, 5);
        hit(fight, 50);

        assertEquals(MAX_HEALTH, scene.health);
    }

    @Test
    void itChangesPhaseOnceItsHealthIsLowEnoughAndFightsOnWithOtherAttacks() {
        BossFight fight = begun(phase(1, SWEEP), phase(0.5, BOLT));
        assertEquals(List.of("sweep"), strikes(run(fight, 300)).stream().distinct().toList());

        hit(fight, 100);
        assertEquals(new BossStep.Change(1, true), fight.tick(scene));
        List<BossStep> after = run(fight, 300);
        assertEquals(0, after.stream().filter(new BossStep.Change(1, true)::equals).count());
        assertEquals(List.of("bolt"), strikes(after).stream().distinct().toList());
    }

    @Test
    void noHitIsHardEnoughToSkipAPhase() {
        BossFight fight = begun(phase(1, SWEEP), phase(0.6, BOLT), phase(0.3, WIND));
        hit(fight, 5000);
        assertEquals(120, scene.health, 1.0e-6);
        assertEquals(new BossStep.Change(1, true), fight.tick(scene));
        hit(fight, 5000);
        assertEquals(120, scene.health, 1.0e-6, "while it changes phase");
        run(fight, BossFight.CHANGE_TICKS);
        hit(fight, 5000);
        assertEquals(60, scene.health, 1.0e-6);
        assertEquals(new BossStep.Change(2, true), fight.tick(scene));
        run(fight, BossFight.CHANGE_TICKS);
        hit(fight, 5000);
        assertTrue(scene.health <= 0);
    }

    @Test
    void leftAloneItStartsOver() {
        BossFight fight = begun(phase(1, SWEEP), phase(0.5, BOLT));
        hit(fight, 100);
        fight.tick(scene);
        scene.crawler = false;

        assertFalse(run(fight, BossFight.PATIENCE_TICKS - 1).contains(new BossStep.Reset()));
        assertEquals(new BossStep.Reset(), fight.tick(scene));
        scene.health = MAX_HEALTH;
        assertTrue(run(fight, 300).stream().allMatch(new BossStep.Wait()::equals));
        scene.crawler = true;
        assertEquals(new BossStep.Enter(true), fight.tick(scene));
        assertEquals(1, fight.phase().from());
    }

    @Test
    void aShortStepOutOfTheRoomDoesNotEndTheFight() {
        BossFight fight = begun(phase(1, SWEEP), phase(0.5, BOLT));
        for (int i = 0; i < 5; i++) {
            scene.crawler = false;
            assertFalse(run(fight, BossFight.PATIENCE_TICKS - 1).contains(new BossStep.Reset()));
            scene.crawler = true;
            fight.tick(scene);
        }
    }

    @Test
    void aWoundedBossFoundAloneHeals() {
        BossFight fight = fight(phase(1, SWEEP), phase(0.5, BOLT));
        scene.crawler = false;
        scene.health = 90;

        assertTrue(run(fight, BossFight.PATIENCE_TICKS).contains(new BossStep.Reset()));
    }

    @Test
    void itDoesNotRepeatAnAttackWhileAnotherIsReadyAndForgetsNone() {
        List<String> strikes = strikes(run(begun(phase(1, SWEEP, BOLT, WIND), phase(0.5, BOLT)), 2000));

        assertTrue(strikes.size() > 12, strikes.toString());
        for (int i = 1; i < strikes.size(); i++) {
            assertFalse(strikes.get(i).equals(strikes.get(i - 1)), strikes.toString());
        }
        assertEquals(3, strikes.stream().distinct().count());
    }

    @Test
    void enoughDamageBreaksAnAttackThatCanBeBroken() {
        BossFight fight = begun(phase(1, WIND), phase(0.2, BOLT));
        runUntil(fight, new BossStep.Act(new AbilityStep.WindUp(WIND, true))::equals);
        hit(fight, 20);
        assertInstanceOf(BossStep.Act.class, fight.tick(scene));
        hit(fight, 20);

        List<BossStep> steps = run(fight, 51);
        assertEquals(new BossStep.Stagger(true), steps.getFirst());
        assertEquals(49, steps.stream().filter(new BossStep.Stagger(false)::equals).count());
        assertInstanceOf(BossStep.Act.class, steps.getLast());
        assertEquals(List.of(), strikes(steps));
    }

    @Test
    void damageBeforeTheWindupDoesNotCountTowardsBreakingIt() {
        BossFight fight = begun(phase(1, WIND), phase(0.1, BOLT));
        run(fight, 1);
        runUntil(fight, new BossStep.Act(new AbilityStep.Rest())::equals);
        hit(fight, 29);
        runUntil(fight, new BossStep.Act(new AbilityStep.WindUp(WIND, true))::equals);
        hit(fight, 29);

        assertInstanceOf(BossStep.Act.class, fight.tick(scene));
    }

    @Test
    void aStaggeredBossTakesMoreAndAGuardedOneLess() {
        BossFight fight = begun(new BossPhase(1, List.of(SWEEP), List.of(), true, 1), phase(0.1, BOLT));
        assertEquals(10, fight.admit(10, 200, MAX_HEALTH, 0));
        assertEquals(10 * BossFight.GUARDED_SHARE, fight.admit(10, 200, MAX_HEALTH, 2));
        fight.stagger(20);
        assertEquals(10 * BossFight.STAGGERED_SHARE, fight.admit(10, 200, MAX_HEALTH, 2));
    }
}
