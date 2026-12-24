package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbilityRoutineTest {
    private static final String SIGHTS = " particle=minecraft:smoke sound=minecraft:entity.tnt.primed";
    private static final Ability SPIT = ability("spit shoot cooldown=60 windup=10 range=3-12 damage=3 speed=1 look=acid");
    private static final Ability CHARGE = ability("charge charge cooldown=100 windup=10 active=8 range=3-12 damage=6 speed=0.8");
    private static final Ability DETONATE = ability("detonate detonate cooldown=100 windup=30 range=0-3 below=50 damage=9 radius=3");
    private static final Ability HEAL = ability("mend heal cooldown=60 windup=10 radius=12 effect=minecraft:regeneration:1:60");
    private static final Ability RALLY = ability("cry rally cooldown=60 windup=10 radius=12 effect=minecraft:strength:1:60");

    private static final Ability HATCH = ability("cocoon hatch cooldown=1 windup=40 into=reaver after=200");
    private static final Ability BROOD = ability("lay brood cooldown=20 windup=10 into=grubling count=2 uses=3");

    private static final class Scene implements Surroundings {
        private boolean target = true;
        private boolean sight = true;
        private double distance = 6;
        private double health = 1;
        private boolean ally;
        private boolean woundedAlly;

        @Override
        public boolean hasTarget() {
            return target;
        }

        @Override
        public boolean seesTarget() {
            return sight;
        }

        @Override
        public double targetDistance() {
            return distance;
        }

        @Override
        public double healthShare() {
            return health;
        }

        @Override
        public boolean allyWithin(double radius, boolean onlyWounded) {
            return onlyWounded ? woundedAlly : ally || woundedAlly;
        }
    }

    private final Scene scene = new Scene();

    private static Ability ability(String text) {
        return Ability.parse(OptionLine.parse("ability " + text + SIGHTS));
    }

    private static AbilityRoutine routine(Ability... abilities) {
        return new AbilityRoutine(List.of(abilities), bound -> 0);
    }

    private List<AbilityStep> run(AbilityRoutine routine, int ticks) {
        List<AbilityStep> steps = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            steps.add(routine.tick(scene));
        }
        return steps;
    }

    private static List<Integer> strikes(List<AbilityStep> steps) {
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i) instanceof AbilityStep.Strike) {
                at.add(i);
            }
        }
        return at;
    }

    @Test
    void anAttackIsShownForItsWholeWindupBeforeItStrikes() {
        List<AbilityStep> steps = run(routine(SPIT), 30);

        int first = steps.indexOf(new AbilityStep.WindUp(SPIT, true));
        assertEquals(List.of(first + 10), strikes(steps));
        assertEquals(9, steps.stream().filter(new AbilityStep.WindUp(SPIT, false)::equals).count());
    }

    @Test
    void aHushedMonsterBreaksOffItsWindupAndUsesNothingForAWhile() {
        AbilityRoutine routine = routine(SPIT);
        run(routine, 8);
        assertTrue(routine.isWindingUp());

        routine.hush(40);

        assertTrue(run(routine, 40).stream().allMatch(new AbilityStep.Rest()::equals));
        assertFalse(strikes(run(routine, 150)).isEmpty());
    }

    @Test
    void anAbilityRestsForItsCooldownBetweenStrikes() {
        List<Integer> strikes = strikes(run(routine(SPIT), 300));

        assertTrue(strikes.size() >= 3, strikes.toString());
        for (int i = 1; i < strikes.size(); i++) {
            assertTrue(strikes.get(i) - strikes.get(i - 1) >= 60, strikes.toString());
        }
    }

    @Test
    void anAttackNeedsATargetInRangeAndInSight() {
        scene.distance = 13;
        assertEquals(List.of(), strikes(run(routine(SPIT), 100)));
        scene.distance = 2;
        assertEquals(List.of(), strikes(run(routine(SPIT), 100)));
        scene.distance = 6;
        scene.sight = false;
        assertEquals(List.of(), strikes(run(routine(SPIT), 100)));
        scene.sight = true;
        scene.target = false;
        assertEquals(List.of(), strikes(run(routine(SPIT), 100)));
    }

    @Test
    void losingTheTargetStopsAnAttackThatHasNotStruck() {
        AbilityRoutine routine = routine(SPIT);
        run(routine, 8);
        scene.target = false;

        assertEquals(List.of(), strikes(run(routine, 20)));
    }

    @Test
    void aChargeGoesOnForItsActiveTicks() {
        List<AbilityStep> steps = run(routine(CHARGE), 40);

        int strike = strikes(steps).get(0);
        assertEquals(7, steps.stream().filter(new AbilityStep.Sustain(CHARGE)::equals).count());
        assertEquals(new AbilityStep.Rest(), steps.get(strike + 8));
    }

    @Test
    void aDetonationWaitsUntilTheCreatureIsHurt() {
        scene.distance = 1;
        assertEquals(List.of(), strikes(run(routine(DETONATE), 100)));

        scene.health = 0.5;
        assertEquals(1, strikes(run(routine(DETONATE), 60)).size());
    }

    @Test
    void aLitDetonationGoesOffEvenWhenTheTargetIsGone() {
        scene.distance = 1;
        scene.health = 0.3;
        AbilityRoutine routine = routine(DETONATE);
        run(routine, 10);
        scene.target = false;

        assertEquals(1, strikes(run(routine, 40)).size());
    }

    @Test
    void healingNeedsAWoundedAllyButNoTarget() {
        scene.target = false;
        scene.ally = true;
        assertEquals(List.of(), strikes(run(routine(HEAL), 50)));

        scene.woundedAlly = true;
        assertEquals(1, strikes(run(routine(HEAL), 50)).size());
    }

    @Test
    void aRallyNeedsAFightAndAnAlly() {
        assertEquals(List.of(), strikes(run(routine(RALLY), 50)));
        scene.ally = true;
        scene.target = false;
        assertEquals(List.of(), strikes(run(routine(RALLY), 50)));
        scene.target = true;
        assertEquals(1, strikes(run(routine(RALLY), 50)).size());
    }

    @Test
    void theFirstReadyAbilityOfTheListGoesFirstAndTheNextOneWaitsForABreather() {
        List<AbilityStep> steps = run(routine(SPIT, CHARGE), 60);
        List<Integer> strikes = strikes(steps);

        assertEquals(new AbilityStep.Strike(SPIT), steps.get(strikes.get(0)));
        assertEquals(new AbilityStep.Strike(CHARGE), steps.get(strikes.get(1)));
        assertTrue(strikes.get(1) - strikes.get(0) >= AbilityRoutine.BREATHER + CHARGE.windup(), strikes.toString());
    }

    @Test
    void aFreshCreatureDoesNotStrikeInUnisonWithItsPack() {
        List<AbilityStep> late = run(new AbilityRoutine(List.of(SPIT), bound -> bound - 1), 80);

        assertTrue(strikes(late).get(0) >= SPIT.cooldown() - 1, late.toString());
    }

    @Test
    void aCreatureHatchesOnceItHasLivedLongEnoughAfterMeetingACrawler() {
        scene.target = false;
        AbilityRoutine routine = routine(HATCH);
        assertEquals(List.of(), strikes(run(routine, 400)));

        scene.target = true;
        run(routine, 1);
        scene.target = false;
        assertEquals(List.of(), strikes(run(routine, 200)));
        assertEquals(1, strikes(run(routine, 60)).size());
    }

    @Test
    void aBroodComesOnlyAsOftenAsTheDataAllows() {
        assertEquals(3, strikes(run(routine(BROOD), 1000)).size());
    }

    @Test
    void usesBeforeAReloadStillCount() {
        AbilityRoutine reloaded = new AbilityRoutine(List.of(BROOD), bound -> 0, ability -> 2);

        assertEquals(1, strikes(run(reloaded, 1000)).size());
    }

    @Test
    void enoughHarmBreaksAnAbilityThatCanBeBrokenAndHushesItsOwner() {
        Ability song = ability("song crescendo cooldown=20 windup=40 range=0-12 damage=9 radius=12 breaks=10 stun=30");
        AbilityRoutine routine = routine(song);
        run(routine, 5);
        assertTrue(routine.isWindingUp());

        assertFalse(routine.press(6));
        assertTrue(routine.press(4));

        assertTrue(routine.current().isEmpty());
        assertTrue(run(routine, 30).stream().allMatch(AbilityStep.Rest.class::isInstance));
        assertFalse(routine(SPIT).press(100));
    }
}
