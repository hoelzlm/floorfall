package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import org.junit.jupiter.api.Test;

class ExplosiveEffectsTest {
    @Test
    void aGroupHugPullsOnlyShortlyBeforeItGoesOff() {
        Payload.Implode hug = new Payload.Implode(1.5);

        assertFalse(hug.pullsAt(14));
        assertTrue(hug.pullsAt(15));
        assertTrue(hug.pullsAt(30));
    }

    @Test
    void fireAndSmokeThrowNobodyBack() {
        assertTrue(new Payload.Blast(2).throwsBack());
        assertTrue(new Payload.Mine(2, 1.5, 90).throwsBack());
        assertTrue(new Payload.Implode(1.5).throwsBack());
        assertFalse(new Payload.Burn(6).throwsBack());
        assertFalse(new Payload.Smoke(8).throwsBack());
    }

    @Test
    void theFamilyFliesApartEvenlyAndGoesOffOneAfterTheOther() {
        Payload.Cluster family = new Payload.Cluster(1.2, 4);

        Vector sum = family.flight(0).plus(family.flight(1)).plus(family.flight(2)).plus(family.flight(3));
        assertEquals(0, sum.x(), 1e-9);
        assertEquals(0, sum.z(), 1e-9);
        assertTrue(sum.y() > 0);
        assertTrue(family.piece(1).fuseSeconds() > family.piece(0).fuseSeconds());
    }

    @Test
    void whatWaitsForACueCannotGoOffInTheHand() {
        Payload.Cue cue = new Payload.Cue(90, 3);

        assertFalse(cue.isArmed(9));
        assertTrue(cue.isArmed(10));
    }

    @Test
    void aFlashBlindsOnlyWhoLooksAtIt() {
        Payload.Flash flash = new Payload.Flash(1.2, 3.5);
        Vector eye = new Vector(0, 0, 0);
        Vector ahead = new Vector(0, 0, 1);

        assertTrue(flash.blinds(eye, ahead, new Vector(1, 0, 5)));
        assertFalse(flash.blinds(eye, ahead, new Vector(5, 0, 1)));
        assertFalse(flash.blinds(eye, ahead, new Vector(0, 0, -5)));
    }

    @Test
    void therapyHealsPerMonsterButNeverEndlessly() {
        Payload.Heal heal = new Payload.Heal(2, 10);

        assertEquals(0, heal.given(0), 1e-9);
        assertEquals(6, heal.given(3), 1e-9);
        assertEquals(10, heal.given(40), 1e-9);
    }

    @Test
    void rubberWeaponsHitSofterAndThoseOfABossOnlyALittle() {
        Payload.Disarm props = new Payload.Disarm(7, 60, 20);

        assertEquals(4, props.blow(10, false), 1e-9);
        assertEquals(8, props.blow(10, true), 1e-9);
    }
}
