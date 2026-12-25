package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.audience.Audience;
import dev.crawlmode.engine.audience.AudienceRules;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.audience.Moment;
import dev.crawlmode.engine.audience.Stage;
import dev.crawlmode.engine.content.DataFile;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class HouseTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private boolean inTheHouse = true;
    private long now;
    private final Audience audience = new Audience(AudienceRules.load(new StringReader(
            DataFile.read("/data/crawlmode/audience/audience.txt").text())), () -> now, new Stage() {
        @Override
        public int floor(UUID crawler) {
            return 9;
        }

        @Override
        public double growth(UUID crawler) {
            return 0;
        }

        @Override
        public boolean canReceiveCrate(UUID crawler) {
            return false;
        }

        @Override
        public boolean playsToAHouse(UUID crawler) {
            return inTheHouse;
        }
    });

    HouseTest() {
        audience.begin(ANA);
        reactions();
    }

    private List<Reaction> reactions() {
        return audience.updates(topic -> Optional.empty(), List.of()).stream()
                .flatMap(effect -> effect instanceof Effect.HouseReacts house ? Stream.of(house.reaction()) : Stream.empty()).toList();
    }

    @Test
    void theHouseAnswersEveryMomentWithTheStrongestReaction() {
        audience.killed(ANA, KillStyle.WEAPON, 1);
        assertEquals(List.of(Reaction.APPLAUSE), reactions());
        audience.hurt(ANA, 0.1, false);
        assertEquals(List.of(Reaction.GASP), reactions());
        audience.killed(ANA, KillStyle.WEAPON, 0.1);
        assertEquals(List.of(Reaction.OVATION), reactions());
        assertEquals(List.of(), reactions());
    }

    @Test
    void theHouseBooesWhoeverBoresIt() {
        audience.bossKilled(ANA);
        assertEquals(List.of(Reaction.OVATION), reactions());
        for (int second = 0; second < 90; second++) {
            now += Clock.TICKS_PER_SECOND;
            audience.tick(Set.of(ANA));
        }
        assertEquals(List.of(Reaction.BOO), reactions());
    }

    @Test
    void whereNobodySitsNobodyReacts() {
        inTheHouse = false;
        audience.bossKilled(ANA);
        assertEquals(List.of(), reactions());
    }

    @Test
    void onlyAnOvationThrowsRoses() {
        assertTrue(Reaction.OVATION.throwsRoses());
        assertFalse(Reaction.APPLAUSE.throwsRoses());
        assertEquals(Reaction.LAUGHTER, Reaction.to(Moment.OWN_BLAST));
    }
}
