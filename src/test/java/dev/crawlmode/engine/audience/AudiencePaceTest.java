package dev.crawlmode.engine.audience;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.faction.Domains;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AudiencePaceTest {
    private static final UUID CRAWLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final int SECOND = 20;
    private static final int FIGHTS = 12;
    private static final int KILLS_IN_A_FIGHT = 5;
    private static final int SECONDS_BETWEEN_FIGHTS = 240;
    private static final int BOSSES_WITHOUT_DOMAINS = 2;

    private long now;
    private int floor = 1;
    private double presence;
    private int crates;
    private final Audience audience = new Audience(AudienceRulesTest.shipped(), () -> now, new Stage() {
        @Override
        public int floor(UUID crawler) {
            return floor;
        }

        @Override
        public double growth(UUID crawler) {
            return presence;
        }

        @Override
        public boolean canReceiveCrate(UUID crawler) {
            return true;
        }
    });

    private void pass(int seconds) {
        for (int i = 0; i < seconds; i++) {
            now += SECOND;
            if (!audience.tick(Set.of(CRAWLER)).isEmpty()) {
                UUID crate = UUID.randomUUID();
                audience.crateDropped(CRAWLER, crate);
                audience.open(CRAWLER, crate);
                crates++;
            }
        }
    }

    private static int bossesOn(int floor) {
        return Domains.shippedOn(floor).all().stream().mapToInt(domain -> domain.factions().size() + 1).max().orElse(BOSSES_WITHOUT_DOMAINS);
    }

    private void playFloor(boolean daring) {
        for (int fight = 0; fight < FIGHTS; fight++) {
            pass(SECONDS_BETWEEN_FIGHTS);
            for (int kill = 0; kill < KILLS_IN_A_FIGHT; kill++) {
                pass(8);
                audience.killed(CRAWLER, daring && kill % 2 == 0 ? KillStyle.EXPLOSION : KillStyle.WEAPON,
                        daring && kill == 4 ? 0.2 : 1);
            }
            if (daring && fight % 3 == 0) {
                audience.killedWith(CRAWLER, floor + "/" + fight);
                audience.silly(CRAWLER);
            }
        }
        for (int boss = 0; boss < bossesOn(floor); boss++) {
            pass(SECONDS_BETWEEN_FIGHTS);
            audience.bossKilled(CRAWLER);
            pass(1);
        }
    }

    private int[] cratesAfterEachFloor(boolean daring) {
        audience.begin(CRAWLER);
        int[] after = new int[FloorSpec.ALL.size()];
        for (FloorSpec spec : FloorSpec.ALL) {
            floor = spec.floor();
            playFloor(daring);
            after[spec.floor() - 1] = crates;
        }
        return after;
    }

    @Test
    void aDaringCrawlerEarnsTwoToFourCratesOnFloorOneAndAtMostTwoOnEveryLaterOne() {
        int[] after = cratesAfterEachFloor(true);
        String pace = Arrays.toString(after) + " " + audience.view(CRAWLER).orElseThrow().viewers();
        assertTrue(after[0] >= 2 && after[0] <= 4, pace);
        for (int floor = 1; floor < after.length; floor++) {
            assertTrue(after[floor] - after[floor - 1] <= 2, pace);
            assertTrue(floor < 2 || after[floor] > after[floor - 2], pace);
        }
    }

    @Test
    void aCarefulCrawlerStillMeetsASponsorOnFloorOne() {
        assertTrue(cratesAfterEachFloor(false)[0] >= 1);
    }
}
