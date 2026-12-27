package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DataFileHostLineSource;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Creature;
import dev.crawlmode.engine.faction.Creatures;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.StringReader;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BossesTest {
    private static Factions factions() {
        return Factions.load(List.of(FloorFile.FACTIONS.of(FloorSpec.ALL.getFirst())));
    }

    private static final String VALID = """
            boss marble_goblins entity=minecraft:ravager name="Goblin Warlord" health=120 damage=9 tier=gold reveals=true bar=green signature=column_drop head=minecraft:iron_helmet
            phase marble_goblins from=100 ability=column_drop ability=keg_toss
            phase marble_goblins from=40 ability=column_drop summon=warlord_runt summon=warlord_runt guarded=true pace=130
            boss brass_constructs entity=minecraft:iron_golem name="The Clockwork Colossus" health=150 damage=10 tier=radiant bar=yellow signature=overload
            phase brass_constructs from=100 ability=overload
            phase brass_constructs from=50 ability=overload
            boss sour_llamas entity=minecraft:vindicator name="Llama Overlord" health=110 damage=11 tier=gold bar=pink signature=rampage
            phase sour_llamas from=100 ability=rampage
            phase sour_llamas from=50 ability=rampage
            """;

    private static void rejects(String text, String fragment) {
        DataFormatException e = assertThrows(DataFormatException.class, () -> Bosses.load(new StringReader(text), factions()));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    private static Factions everyFaction() {
        return Factions.shipped();
    }

    private static Bosses everyBoss() {
        return Bosses.shipped(everyFaction());
    }

    @Test
    void readsThePhasesOfAFight() throws Exception {
        BossDef warlord = Bosses.load(new StringReader(VALID), factions()).of("marble_goblins");
        BossPhase second = warlord.phases().get(1);

        assertEquals("column_drop", warlord.signature().id());
        assertEquals(BossBar.GREEN, warlord.bar());
        assertEquals(List.of("column_drop", "keg_toss"), warlord.phases().getFirst().attacks().stream().map(Ability::id).toList());
        assertEquals(0.4, second.from());
        assertEquals(List.of("warlord_runt", "warlord_runt"), second.summons());
        assertTrue(second.guarded());
        assertEquals(1.3, second.pace());
    }

    @Test
    void rejectsAFightThatIsNotOne() {
        rejects(VALID.replace("phase sour_llamas from=50 ability=rampage\n", ""), "at least 2 phases");
        rejects(VALID.replace("phase sour_llamas from=50", "phase sour_llamas from=100"), "less health");
        rejects(VALID.replace("phase sour_llamas from=100", "phase sour_llamas from=90"), "from=100");
        rejects(VALID.replace("ability=rampage", "ability=sour_spit"), "no phase uses the signature");
        rejects(VALID.replace("summon=warlord_runt", "summon=nobody"), "unknown offshoot 'nobody'");
        rejects(VALID.replace("ability=keg_toss", "ability=nothing"), "line 2: unknown ability");
    }

    @Test
    void rejectsASignatureThatIsSharedOrTooSudden() {
        rejects(VALID.replace("rampage", "overload"), "shares its signature");
        rejects(VALID.replace("ability=keg_toss", "ability=overload"), "signature attack of brass_constructs");
        rejects(VALID.replace("rampage", "sour_spit"), "at least 20 ticks");
    }

    @Test
    void onlyALaterPhaseMayQuoteTheSignatureOfAnEarlierFloor() {
        String lines = Stream.of(FloorSpec.ALL.getFirst(), FloorSpec.last()).map(FloorFile.BOSSES::of).map(DataFile::text)
                .collect(Collectors.joining("\n"));
        Factions both = Factions.load(List.of(FloorFile.FACTIONS.of(FloorSpec.ALL.getFirst()), FloorFile.FACTIONS.of(FloorSpec.last())));
        String quote = " ability=column_drop";
        String first = "phase finale_champions from=100";
        String later = "phase finale_champions from=40";

        Bosses.load(new StringReader(lines.replace(later, later + quote)), both);

        DataFormatException e = assertThrows(DataFormatException.class,
                () -> Bosses.load(new StringReader(lines.replace(first, first + quote)), both));
        assertTrue(e.getMessage().contains("signature attack of marble_goblins"), e.getMessage());
    }

    @Test
    void everyShippedBossHasAReachForEverySpotOfItsRoomInEveryPhase() {
        for (BossDef boss : everyBoss().all()) {
            for (BossPhase phase : boss.phases()) {
                assertTrue(phase.attacks().stream().anyMatch(attack -> attack.kind().isAttack()
                        && (attack.maxRange() == 0 || attack.maxRange() >= 12)), boss.name() + " from " + phase.from());
            }
        }
    }

    @Test
    void everyShippedBossIsACreatureOfItsOwnLargerThanItsFaction() {
        Creatures creatures = Creatures.shipped();
        for (BossDef boss : everyBoss().all()) {
            Creature body = creatures.creature(boss.entity().substring("crawlmode:".length())).orElseThrow();
            assertTrue(body.keepsToItsLair(), boss.name());
            for (var mob : boss.factions().stream().flatMap(id -> everyFaction().faction(id).mobs().values().stream()).toList()) {
                Creature follower = creatures.creature(mob.entity().substring("crawlmode:".length())).orElseThrow();
                assertTrue(body.width() * body.height() > 1.3 * follower.width() * follower.height(), boss.name() + " and " + mob.name());
            }
        }
    }

    @Test
    void theHostHasAWordForEveryMomentOfEveryFight() {
        HostLineSource host = DataFileHostLineSource.shipped(bound -> 0);
        for (BossDef boss : everyBoss().all()) {
            for (BossMoment moment : BossMoment.values()) {
                assertTrue(host.lineFor(moment.topic(boss.id())).isPresent(), moment.topic(boss.id()));
            }
        }
    }

    @Test
    void everyBossOutclassesTheElitesOfItsFactionAndPaysWell() {
        for (var faction : everyFaction().all()) {
            BossDef boss = everyBoss().of(faction.id());
            assertTrue(boss.health() > faction.mob(Rank.ELITE).health(), boss.name());
            assertTrue(boss.tier().compareTo(Bosses.LEAST_TIER) >= 0, boss.name());
        }
    }

    @Test
    void parsesBossFields() throws Exception {
        BossDef b = Bosses.load(new StringReader(VALID), factions()).of("marble_goblins");
        assertEquals("Goblin Warlord", b.name());
        assertEquals("minecraft:ravager", b.entity());
        assertEquals(120, b.health());
        assertEquals(LootTier.GOLD, b.tier());
        assertTrue(b.revealsStairwell());
        assertEquals(1, b.gear().size());
        assertFalse(Bosses.load(new StringReader(VALID), factions()).of("sour_llamas").revealsStairwell());
    }

    @Test
    void aTrophyLineNamesWhatTheBossLeavesToItsKiller() throws Exception {
        Bosses bosses = Bosses.load(new StringReader(VALID + "trophy sour_llamas crawlmode:cutting_remark\n"), factions());

        assertEquals(List.of("crawlmode:cutting_remark"), bosses.of("sour_llamas").trophies());
        assertEquals(List.of(), bosses.of("marble_goblins").trophies());
    }

    @Test
    void everyBossOfTheFirstThreeFloorsLeavesAWeaponNoOtherBossHas() {
        List<String> trophies = Stream.of(1, 2, 3).flatMap(floor -> everyFaction().forFloor(floor).stream())
                .map(faction -> everyBoss().of(faction.id()).trophies()).peek(own -> assertEquals(1, own.size()))
                .flatMap(List::stream).toList();

        assertEquals(9, Set.copyOf(trophies).size());
    }

    @Test
    void rejectsATrophyThatIsIncompleteRepeatedOrOfNobody() {
        rejects(VALID + "trophy sour_llamas\n", "line 10: expected 'trophy <faction> <item>'");
        rejects(VALID + "trophy sour_llamas mod:a\ntrophy sour_llamas mod:a\n", "line 11: 'mod:a' is a trophy already");
        rejects("trophy sour_llamas mod:a\n" + VALID, "line 1: a trophy of 'sour_llamas' needs its 'boss' line above");
    }

    @Test
    void rejectsAFactionWithoutABoss() {
        String text = VALID.lines().skip(3).reduce("", (a, b) -> a + b + "\n");
        assertThrows(DataFormatException.class, () -> Bosses.load(new StringReader(text), factions()));
    }

    @Test
    void rejectsAFloorWhereNoBossRevealsAStairwell() {
        String text = VALID.replace(" reveals=true", "");
        assertThrows(DataFormatException.class, () -> Bosses.load(new StringReader(text), factions()));
    }

    @Test
    void rejectsAFloorWhereMostBossesRevealAStairwell() {
        String text = VALID.replace("tier=radiant", "tier=radiant reveals=true");
        assertThrows(DataFormatException.class, () -> Bosses.load(new StringReader(text), factions()));
    }

    @Test
    void rejectsLowTiersAndUnknownFactions() {
        assertThrows(DataFormatException.class,
                () -> Bosses.load(new StringReader(VALID.replace("tier=radiant", "tier=copper")), factions()));
        assertThrows(DataFormatException.class,
                () -> Bosses.load(new StringReader(VALID + "boss nobody entity=minecraft:ravager name=X health=1 damage=1 tier=gold\n"),
                        factions()));
    }
}
