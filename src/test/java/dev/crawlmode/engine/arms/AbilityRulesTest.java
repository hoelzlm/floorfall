package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Rank;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AbilityRulesTest {
    @Test
    void aParryGivesBackAShareOfTheHitWithinItsLimits() {
        HeldAbility.Parry parry = new HeldAbility.Parry(6, 0.6, 2, 24, 2);

        assertEquals(6, parry.blow(1));
        assertEquals(10, parry.blow(5));
        assertEquals(24, parry.blow(40));
    }

    @Test
    void aGoodParryIsReadyAgainInHalfTheTime() {
        HeldAbility.Parry parry = new HeldAbility.Parry(6, 0.6, 2, 24, 2);

        assertEquals(80, parry.cooldownTicks(80, false));
        assertEquals(40, parry.cooldownTicks(80, true));
    }

    @Test
    void threeCutsWalkAheadAndTheLastIsTheDeepest() {
        ColdAbility.Mince mince = new ColdAbility.Mince(9, 7.5, 18);

        assertTrue(mince.falls(0, 2, 0) && mince.falls(1, 4, 1.5) && mince.falls(2, 7.5, -1.5));
        assertFalse(mince.falls(0, 4, 0) || mince.falls(2, 8, 0) || mince.falls(0, -1, 0) || mince.falls(1, 4, 2));
        assertEquals(9, mince.damage(1));
        assertEquals(18, mince.damage(2));
    }

    @Test
    void aSnowballGathersDamageForEveryBlockItRolls() {
        ColdAbility.RollUp rollUp = new ColdAbility.RollUp(6, 16, 0.5);

        assertEquals(6, rollUp.damage(0));
        assertEquals(10, rollUp.damage(8));
        assertEquals(14, rollUp.damage(30));
    }

    @Test
    void aMedleyPlaysNearThenFarThenForEveryone() {
        FinaleAbility.Medley medley = new FinaleAbility.Medley(12, 9, 4, 16);

        assertTrue(medley.strikes(0, 4) && medley.strikes(1, 4.1) && medley.strikes(2, 1) && medley.strikes(2, 9));
        assertFalse(medley.strikes(0, 5) || medley.strikes(1, 3) || medley.strikes(1, 9.1) || medley.strikes(2, 9.1));
        assertEquals(12, medley.damage(1));
        assertEquals(16, medley.damage(2));
    }

    @Test
    void aDanceRisesWithEveryTurnThatHitsAndAFuseBurnsLongerTheFurtherItRuns() {
        FinaleAbility.Dance dance = new FinaleAbility.Dance(6, 4, 3, 1);
        FinaleAbility.Trail trail = new FinaleAbility.Trail(20, 20, 3.5);

        assertEquals(6, dance.damage(0));
        assertEquals(9, dance.damage(3));
        assertTrue(trail.burnsFor(12) > trail.burnsFor(3));
    }

    @Test
    void theBeamHurtsMoreTheLongerItStaysOnOneMonster() {
        HeldAbility.Beam beam = new HeldAbility.Beam(2, 20, 4, 0.5);

        assertEquals(2, beam.blow(0));
        assertEquals(3, beam.blow(1));
        assertEquals(5, beam.blow(3));
    }

    @Test
    void aMonsterIsStruckAgainOnlyAfterAPause() {
        Turns turns = new Turns(15);

        assertTrue(turns.take(1, 100));
        assertTrue(turns.take(2, 101));
        assertFalse(turns.take(1, 114));
        assertTrue(turns.take(1, 115));
    }

    @Test
    void theVerdictIsFinalForAWeakMonsterButNeverForABoss() {
        TrickAbility.Verdict verdict = new TrickAbility.Verdict(9, 4, 30);

        assertTrue(verdict.isFinal(0.3, false));
        assertFalse(verdict.isFinal(0.31, false));
        assertFalse(verdict.isFinal(0.1, true));
    }

    @Test
    void aCannonHurtsLessFromFurtherAway() {
        TrickAbility.Recoil recoil = new TrickAbility.Recoil(16, 8, 1);

        assertEquals(16, recoil.damageAt(0));
        assertEquals(10, recoil.damageAt(4));
        assertEquals(4, recoil.damageAt(8));
    }

    @Test
    void notesOnTheBeatBuildTheChordAndTheThirdEndsIt() {
        TrickAbility.Chord chord = new TrickAbility.Chord(9, 6, 0.8, 0.25);

        assertEquals(1, chord.note(0, 0));
        assertEquals(2, chord.note(1, 16));
        assertEquals(2, chord.note(1, 11));
        assertEquals(3, chord.note(2, 21));
        assertEquals(1, chord.note(3, 16));
        assertEquals(3, chord.damage(1));
        assertEquals(9, chord.damage(3));
        assertEquals(2, chord.radius(1));
        assertFalse(chord.endsWith(2));
        assertTrue(chord.endsWith(3));
    }

    @Test
    void aNoteTooEarlyIsWrongAndOneTooLateStartsAgain() {
        TrickAbility.Chord chord = new TrickAbility.Chord(9, 6, 0.8, 0.25);

        assertEquals(TrickAbility.Chord.WRONG, chord.note(1, 10));
        assertEquals(1, chord.note(2, 22));
        assertTrue(chord.endsWith(TrickAbility.Chord.WRONG));
    }

    @Test
    void theBillForBorrowedTimeIsAShareLessWhatWasEarnedAndNeverKills() {
        LastingAbility.Postpone postpone = new LastingAbility.Postpone(6, 50, 3);

        assertEquals(10, postpone.bill(20, 0, 15));
        assertEquals(4, postpone.bill(20, 2, 15));
        assertEquals(0, postpone.bill(20, 5, 15));
        assertEquals(14, postpone.bill(100, 0, 15));
        assertEquals(0, postpone.bill(100, 0, 0.5));
    }

    @Test
    void theUnderstudyPlaysThePartOfWhatItKilledLast() {
        assertEquals(Role.EXTRA, Role.after(Optional.empty()));
        assertEquals(Role.EXTRA, Role.after(Optional.of(Rank.GRUNT.key())));
        assertEquals(Role.HEAVY, Role.after(Optional.of(Rank.ELITE.key())));
        assertEquals(Role.MEDIC, Role.after(Optional.of(Rank.SHAMAN.key())));
        assertEquals(Role.LEAD, Role.after(Optional.of(Bosses.RANK_KEY)));
    }

    @Test
    void everyRoleHasAKeyThatFindsIt() {
        for (Role role : Role.values()) {
            assertEquals(role, Role.of(role.key()));
        }
    }

    @Test
    void rootsGrowWithEveryMonsterTheyCatch() {
        GardenAbility.Rally rally = new GardenAbility.Rally(9, 6, 4, 2);

        assertEquals(6, rally.length(List.of()));
        assertEquals(6, rally.length(List.of(6.5)));
        assertEquals(14, rally.length(List.of(9.0, 5.0)));
        assertEquals(rally.longest(), rally.length(List.of(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0)));
    }
}
