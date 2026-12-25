package dev.crawlmode.engine.audience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class AudienceTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID CRATE = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;
    private static final HostLineSource HOST = topic -> Optional.of(new HostLine(topic, topic + " {viewers} {sponsor}"));
    private static final String RULES = """
            start | 100
            moment | kill | 10
            moment | new-weapon | 30
            moment | explosion-kill | 40
            moment | spell-kill | 50
            moment | close-call | 60
            moment | own-blast | 70
            moment | close-kill | 80
            moment | multi-kill | 90
            moment | silly | 200
            moment | boss-kill | 1000
            low-health | 0.25
            multi-kill | 3 | 4
            repeat | 0.5 | 20
            boredom | 60 | 0.1
            rising | 5
            chatter | 50 | 10
            crate | 3 | 9 | 3 | 12
            milestone | 1000 | copper
            milestone | 2000 | gold
            sponsor | boom | Boom Co. | FF0000 | explosion-kill own-blast | minecraft:tnt | 2
            sponsor | feast | Feast Inc. | 00FF00 | boss-kill | minecraft:cake | 1
            sponsor | laugh | Laugh Ltd. | 0000FF | silly | minecraft:feather | 1
            """;

    private long now;
    private int floor = 1;
    private double growth;
    private boolean onAFloor = true;
    private final Audience audience = new Audience(AudienceRules.load(new StringReader(RULES)), () -> now, new Stage() {
        @Override
        public int floor(UUID crawler) {
            return floor;
        }

        @Override
        public double growth(UUID crawler) {
            return growth;
        }

        @Override
        public boolean canReceiveCrate(UUID crawler) {
            return onAFloor;
        }
    });

    AudienceTest() {
        audience.begin(ANA);
    }

    private long viewers() {
        return audience.view(ANA).orElseThrow().viewers();
    }

    private long wonBy(Runnable deed) {
        long before = viewers();
        deed.run();
        return viewers() - before;
    }

    private List<Effect> pass(int ticks) {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            now++;
            effects.addAll(audience.tick(Set.of(ANA)));
        }
        return effects;
    }

    private void kill() {
        audience.killed(ANA, KillStyle.WEAPON, 1);
    }

    private List<String> said(List<Effect> others) {
        return audience.updates(HOST, others).stream()
                .flatMap(e -> e instanceof Effect.HostSays s ? List.of(s.line().topic()).stream() : List.<String>of().stream())
                .toList();
    }

    private List<String> said() {
        return said(List.of());
    }

    @Test
    void everyCrawlerBeginsWithTheSameFewViewers() {
        assertEquals(100, viewers());
        assertEquals(Optional.empty(), audience.view(BEN));
    }

    @Test
    void aPlainKillWinsAFewViewers() {
        assertEquals(10, wonBy(this::kill));
    }

    @Test
    void aKillAtLowHealthWinsMore() {
        assertEquals(10 + 80, wonBy(() -> audience.killed(ANA, KillStyle.WEAPON, 0.25)));
    }

    @Test
    void explosionsAndSpellsWinMore() {
        assertEquals(10 + 40, wonBy(() -> audience.killed(ANA, KillStyle.EXPLOSION, 1)));
        now += 100 * SECOND;
        assertEquals(10 + 50, wonBy(() -> audience.killed(ANA, KillStyle.SPELL, 1)));
    }

    @Test
    void theThirdKillWithinSecondsIsAMultiKill() {
        assertEquals(10 + 5, wonBy(() -> {
            kill();
            kill();
        }));
        assertTrue(wonBy(this::kill) >= 90);
    }

    @Test
    void threeSlowKillsAreNoMultiKill() {
        long won = wonBy(() -> IntStream.range(0, 3).forEach(i -> {
            kill();
            now += 100 * SECOND;
        }));
        assertEquals(30, won);
    }

    @Test
    void theFirstKillWithEachWeaponWinsViewers() {
        assertEquals(30, wonBy(() -> audience.killedWith(ANA, "axe")));
        now += 100 * SECOND;
        assertEquals(0, wonBy(() -> audience.killedWith(ANA, "axe")));
        assertEquals(30, wonBy(() -> audience.killedWith(ANA, "bow")));
    }

    @Test
    void bossesAndSillinessWinCrowds() {
        assertEquals(1000, wonBy(() -> audience.bossKilled(ANA)));
        assertEquals(200, wonBy(() -> audience.silly(ANA)));
    }

    @Test
    void aHitThatLeavesLittleHealthIsACloseCallAndADeadlyOneIsNot() {
        assertEquals(0, wonBy(() -> audience.hurt(ANA, 0.5, false)));
        assertEquals(60, wonBy(() -> audience.hurt(ANA, 0.2, false)));
        assertEquals(0, wonBy(() -> audience.hurt(ANA, 0, false)));
    }

    @Test
    void blowingYourselfUpWinsViewers() {
        assertEquals(70, wonBy(() -> audience.hurt(ANA, 0.9, true)));
    }

    @Test
    void theSameTrickAgainIsWorthLessUntilItIsForgotten() {
        assertEquals(200, wonBy(() -> audience.silly(ANA)));
        assertEquals(100, wonBy(() -> audience.silly(ANA)));
        now += 40 * SECOND;
        assertEquals(200, wonBy(() -> audience.silly(ANA)));
    }

    @Test
    void presenceRaisesGains() {
        growth = 0.5;
        assertEquals(1500, wonBy(() -> audience.bossKilled(ANA)));
    }

    @Test
    void deeperFloorsAreBiggerShows() {
        floor = 2;
        assertEquals(1000 * FloorSpec.nearest(2).audienceFactor(), wonBy(() -> audience.bossKilled(ANA)));
    }

    @Test
    void viewersLeaveWhenNothingHappensButNeverBelowTheStart() {
        audience.bossKilled(ANA);
        pass(MINUTE);
        assertEquals(1100, viewers());
        pass(MINUTE);
        assertEquals(990, viewers(), 2);
        pass(60 * MINUTE);
        assertEquals(100, viewers());
    }

    @Test
    void aMomentStopsTheBoredom() {
        audience.bossKilled(ANA);
        pass(MINUTE - SECOND);
        kill();
        pass(MINUTE - SECOND);
        assertEquals(1110, viewers());
    }

    @Test
    void nobodyLeavesWhileTheCrawlerIsOffline() {
        audience.bossKilled(ANA);
        for (int i = 0; i < 10 * MINUTE; i++) {
            now++;
            audience.tick(Set.of());
        }
        pass(SECOND);
        assertEquals(1100, viewers());
    }

    @Test
    void theTrendRisesAfterAGainThenSettlesThenFalls() {
        kill();
        assertEquals(Trend.RISING, audience.view(ANA).orElseThrow().trend());
        pass(6 * SECOND);
        assertEquals(Trend.STEADY, audience.view(ANA).orElseThrow().trend());
        audience.bossKilled(ANA);
        pass(2 * MINUTE);
        assertEquals(Trend.FALLING, audience.view(ANA).orElseThrow().trend());
    }

    @Test
    void aMilestoneBringsOneCrateFromTheSponsorWhoseTasteWonMost() {
        audience.silly(ANA);
        audience.bossKilled(ANA);
        List<Effect> effects = pass(SECOND);
        Effect.DropSponsorCrate drop = (Effect.DropSponsorCrate) effects.getFirst();
        assertEquals("feast", drop.gift().sponsor().id());
        assertEquals(LootTier.COPPER, drop.gift().tier());
        assertEquals(1, effects.size());
    }

    @Test
    void aCrateThatFoundNoRoomIsTriedAgainUntilItDropped() {
        audience.bossKilled(ANA);
        assertEquals(3, pass(3 * SECOND).size());
        audience.crateDropped(ANA, CRATE);
        assertEquals(List.of(), pass(3 * SECOND));
    }

    @Test
    void crateWaitsWhileTheCrawlerIsNotOnAFloor() {
        onAFloor = false;
        audience.bossKilled(ANA);
        assertEquals(List.of(), pass(3 * SECOND));
        onAFloor = true;
        assertEquals(1, pass(SECOND).size());
    }

    @Test
    void aMilestoneCountsOnlyOnce() {
        audience.bossKilled(ANA);
        pass(SECOND);
        audience.crateDropped(ANA, CRATE);
        pass(10 * MINUTE);
        assertTrue(viewers() < 1000);
        audience.bossKilled(ANA);
        assertEquals(List.of(), pass(SECOND));
    }

    @Test
    void theNextGiftComesFromAnotherSponsorWhenTheShowChanged() {
        audience.bossKilled(ANA);
        pass(SECOND);
        audience.crateDropped(ANA, CRATE);
        for (int i = 0; i < 5; i++) {
            audience.silly(ANA);
            now += 100 * SECOND;
        }
        Effect.DropSponsorCrate drop = (Effect.DropSponsorCrate) pass(SECOND).getFirst();
        assertEquals("laugh", drop.gift().sponsor().id());
        assertEquals(LootTier.GOLD, drop.gift().tier());
        assertEquals(List.of("Feast Inc.", "Laugh Ltd."),
                audience.view(ANA).orElseThrow().backers().stream().map(AudienceView.Backer::brand).toList());
    }

    @Test
    void onlyTheAddresseeOpensACrateAndOnlyOnce() {
        audience.begin(BEN);
        audience.bossKilled(ANA);
        audience.crateDropped(ANA, CRATE);
        assertEquals(Optional.empty(), audience.open(BEN, CRATE));
        assertEquals("feast", audience.open(ANA, CRATE).orElseThrow().sponsor().id());
        assertEquals(Optional.empty(), audience.open(ANA, CRATE));
    }

    @Test
    void theHostNamesViewersAndSponsorAtAMilestone() {
        audience.bossKilled(ANA);
        assertTrue(audience.updates(HOST, List.of()).contains(new Effect.HostSays(ANA,
                new HostLine("audience.milestone", "audience.milestone 1.1K Feast Inc."))));
    }

    @Test
    void theHostSpeaksOfTheBiggestMomentOnly() {
        audience.killed(ANA, KillStyle.EXPLOSION, 0.1);
        assertEquals(List.of("audience.close-kill"), said());
    }

    @Test
    void audienceLinesKeepTheirDistance() {
        audience.silly(ANA);
        assertEquals(List.of("audience.silly"), said());
        now += 49 * SECOND;
        audience.silly(ANA);
        assertEquals(List.of(), said());
        now += SECOND;
        audience.silly(ANA);
        assertEquals(List.of("audience.silly"), said());
    }

    @Test
    void theAudienceIsQuietWithAndShortlyAfterAnyOtherHostLine() {
        List<Effect> warning = List.of(new Effect.HostSays(ANA, new HostLine("timer-1m", "One minute!")));
        audience.silly(ANA);
        assertEquals(List.of(), said(warning));
        now += 9 * SECOND;
        audience.silly(ANA);
        assertEquals(List.of(), said());
        now += SECOND;
        audience.silly(ANA);
        assertEquals(List.of("audience.silly"), said());
    }

    @Test
    void aMomentNotSpokenOfIsNotSavedForLater() {
        audience.silly(ANA);
        said();
        audience.bossKilled(ANA);
        said();
        now += 100 * SECOND;
        assertEquals(List.of(), said());
    }

    @Test
    void boredomIsMentionedOnceUntilSomethingHappens() {
        audience.bossKilled(ANA);
        said();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 10 * MINUTE; i++) {
            pass(1);
            lines.addAll(said());
        }
        assertEquals(List.of("audience.bored"), lines);
    }

    @Test
    void theCountIsShownOnlyWhenItChanged() {
        assertTrue(audience.updates(HOST, List.of()).getFirst() instanceof Effect.ShowAudience);
        assertEquals(List.of(), audience.updates(HOST, List.of()));
        audience.showAgain(ANA);
        assertEquals(1, audience.updates(HOST, List.of()).size());
    }

    @Test
    void theEndTakesTheViewersAway() {
        audience.updates(HOST, List.of());
        audience.end(ANA);
        assertEquals(List.of(new Effect.ClearAudience(ANA)), audience.updates(HOST, List.of()));
        assertEquals(Optional.empty(), audience.view(ANA));
        audience.begin(ANA);
        assertEquals(100, viewers());
    }

    @Test
    void momentsOfSomeoneOutsideTheCrawlAreIgnored() {
        audience.silly(BEN);
        audience.killed(BEN, KillStyle.WEAPON, 1);
        assertEquals(Optional.empty(), audience.view(BEN));
    }

    @Test
    void bigCountsAreShortened() {
        assertEquals(List.of("999", "1K", "1.2K", "74K", "1.5M", "12M"), List.of(999L, 1000L, 1250L, 74_900L, 1_500_000L,
                12_345_678L).stream().map(AudienceView::count).toList());
    }
}
