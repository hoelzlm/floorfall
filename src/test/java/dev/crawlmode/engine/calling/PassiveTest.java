package dev.crawlmode.engine.calling;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PassiveTest {
    @Test
    void aCannonballLandsHarderTheFurtherItFellUpToAPoint() {
        Passive.Cannonball ball = new Passive.Cannonball(1, 3, 4, 18);
        assertEquals(0, ball.slam(1));
        assertEquals(12, ball.slam(4));
        assertEquals(18, ball.slam(50));
    }

    @Test
    void aBurstGrowsWithTheHealthOfTheDead() {
        Passive.ChainBurst burst = new Passive.ChainBurst(0.5, 8, 24, 4);
        assertEquals(8, burst.burst(10));
        assertEquals(20, burst.burst(40));
        assertEquals(24, burst.burst(400));
    }

    @Test
    void defianceHealsOnlyTheBadlyHurt() {
        Passive.Defiance defiance = new Passive.Defiance(0.4, 0.5);
        assertEquals(5, defiance.healed(0.4, 10));
        assertEquals(0, defiance.healed(0.41, 10));
    }

    @Test
    void sneakingKeepsAnUnseenCrawlerHiddenEvenCloser() {
        Passive.Unseen unseen = new Passive.Unseen(5, 2, 3);
        assertEquals(5, unseen.noticedWithin(false));
        assertEquals(2, unseen.noticedWithin(true));
    }

    @Test
    void anEaterIsNeverTooFullForAnotherBite() {
        Passive.Belch belch = new Passive.Belch(9, 5, 3);
        assertEquals(19, belch.appetite(20));
        assertEquals(7, belch.appetite(7));
    }
}
