package dev.crawlmode.engine.calling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import org.junit.jupiter.api.Test;

class PassiveTest {
    @Test
    void aCannonballLandsHarderTheFurtherItFellUpToAPoint() {
        Passive.Cannonball ball = new Passive.Cannonball(1, 0.85, 3, 4, 18, 0);
        assertEquals(0, ball.slam(1));
        assertEquals(12, ball.slam(4));
        assertEquals(18, ball.slam(50));
    }

    @Test
    void aBurstGrowsWithTheHealthOfTheDead() {
        Passive.ChainBurst burst = new Passive.ChainBurst(0.5, 8, 24, 4, 0.6, 0);
        assertEquals(8, burst.burst(10));
        assertEquals(20, burst.burst(40));
        assertEquals(24, burst.burst(400));
    }

    @Test
    void defianceHealsOnlyTheBadlyHurt() {
        Passive.Defiance defiance = new Passive.Defiance(0.4, 0.5, 0);
        assertEquals(5, defiance.healed(0.4, 10));
        assertEquals(0, defiance.healed(0.41, 10));
    }

    @Test
    void sneakingKeepsAnUnseenCrawlerHiddenEvenCloser() {
        Passive.Unseen unseen = new Passive.Unseen(5, 2, 3, 0);
        assertEquals(5, unseen.noticedWithin(false));
        assertEquals(2, unseen.noticedWithin(true));
    }

    @Test
    void anEaterIsNeverTooFullForAnotherBite() {
        Passive.Belch belch = new Passive.Belch(9, 5, 3, 0, 0);
        assertEquals(19, belch.appetite(20));
        assertEquals(7, belch.appetite(7));
    }

    @Test
    void aBadInfluenceHurtsMoreOnlyWhenBadlyHurt() {
        Passive.Defiance rage = new Passive.Defiance(0.5, 0, 0.6);
        assertEquals(1.6, rage.times(0.5));
        assertEquals(1, rage.times(0.6));
        assertEquals(0, rage.healed(0.1, 10));
    }

    @Test
    void aFlashoverPaysForTheFireThatIsLeftButNoMoreThanOneFire() {
        Passive.Wildfire fire = new Passive.Wildfire(5, 6, 2.5, false, 3, 3);
        assertEquals(6, fire.flashed(40));
        assertEquals(15, fire.flashed(4000));
    }

    @Test
    void blowsInMidAirStackUpToFour() {
        Passive.Swoop swoop = new Passive.Swoop(1.3, 0.7, 0.25, 0);
        assertEquals(1.3, swoop.times(0));
        assertEquals(1.8, swoop.times(2));
        assertEquals(2.05, swoop.times(40));
    }

    @Test
    void aShieldSavesUpToItsLimit() {
        Passive.Bulwark shield = new Passive.Bulwark(30, 5, 0, 0);
        assertEquals(12, shield.saved(5, 7));
        assertEquals(30, shield.saved(28, 7));
    }

    @Test
    void moreViewersThrowMoreThingsUpToALimit() {
        Passive.Crowd crowd = new Passive.Crowd(4, 50_000, 4, 5, 12, 0, 0);
        assertEquals(1, crowd.things(0));
        assertEquals(3, crowd.things(100_000));
        assertEquals(4, crowd.things(90_000_000));
    }

    @Test
    void theFourthDifferentWeaponInARowIsTheFinale() {
        Passive.Variety variety = new Passive.Variety(0.5, 3, 6, false, 4);
        assertEquals(1, variety.times(0));
        assertEquals(2.5, variety.times(9));
        assertFalse(variety.isFinale(2));
        assertTrue(variety.isFinale(3));
        assertFalse(new Passive.Variety(0.5, 3, 6, false, 0).isFinale(3));
    }

    @Test
    void theLessArmourTheSoonerTheNextSidestep() {
        Passive.Sidestep dancer = new Passive.Sidestep(13, 2.25, false, false);
        assertEquals(260, dancer.ticks(0));
        assertEquals(80, dancer.ticks(4));
    }

    @Test
    void nobodyMaySidestepAllTheTime() {
        assertThrows(DataFormatException.class, () -> PassiveLine.parse("sidestep every=8 each=2"));
    }
}
