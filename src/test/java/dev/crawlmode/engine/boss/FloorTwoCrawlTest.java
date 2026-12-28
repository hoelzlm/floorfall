package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootSource;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FloorTwoCrawlTest {
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final FloorSpec SPEC = FloorSpec.forFloor(2).orElseThrow();
    private static final TemplateLibrary LIBRARY = library();

    private static TemplateLibrary library() {
        return TemplateLibrary.shipped(SPEC);
    }

    @Test
    void floorTwoFactionsHaveEveryRankAndABoss() {
        List<Faction> two = FACTIONS.forFloor(2);
        assertTrue(two.stream().map(Faction::id).toList().containsAll(List.of("mash_grubs", "dune_dingoes", "rust_wasps")));
        for (Faction f : two) {
            for (Rank rank : List.of(Rank.GRUNT, Rank.ELITE, Rank.SHAMAN)) {
                assertNotNull(f.mob(rank), f.id() + " " + rank);
            }
            assertTrue(f.mob(Rank.GRUNT).weight() > f.mob(Rank.ELITE).weight());
            assertTrue(f.mob(Rank.ELITE).weight() > f.mob(Rank.SHAMAN).weight());
            assertTrue(BOSSES.of(f.id()).health() > f.mob(Rank.ELITE).health());
        }
        long revealing = two.stream().filter(f -> BOSSES.of(f.id()).revealsStairwell()).count();
        assertTrue(revealing >= 1 && revealing * 2 < two.size());
    }

    @Test
    void floorOneDataIsUntouchedByTheFloorTwoFiles() {
        assertTrue(FACTIONS.forFloor(1).stream().noneMatch(FACTIONS.forFloor(2)::contains));
    }

    @Test
    void floorTwoBossesSitGatedBehindTheirFactionsAndEveryAreaHasAFaction() {
        for (long seed = 0; seed < 40; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(2), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(2), BOSSES, Bodies::of, seed);
            assertEquals(FACTIONS.forFloor(2).size() + areas.domains().size(), plan.placements().size());
            BossEncounter encounter = new BossEncounter(layout, areas, plan);
            for (Gate g : layout.gates()) {
                assertTrue(encounter.isGateClosed(g));
            }
            BossPlacement first = plan.placements().get(0);
            var kill = encounter.onBossKilled(first.def().id(), UUID.randomUUID()).orElseThrow();
            assertEquals(LootSource.BOSS_KILL, kill.loot().orElseThrow().source());
        }
    }

    @Test
    void floorTwoMobsSpawnOnlyOutsideTheStartAreaAndBelongToFloorTwoFactions() {
        FloorLayout layout = FloorLayout.generate(3, LIBRARY, SPEC);
        FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(2), layout.areaCount());
        boolean any = false;
        for (var cell : layout.cells()) {
            var spawns = SpawnPlanner.forCell(cell, areas, Bodies::of, 3);
            if (cell.area() <= 0) {
                assertTrue(spawns.isEmpty());
            }
            for (var s : spawns) {
                any = true;
                assertTrue(FACTIONS.forFloor(2).stream().anyMatch(f -> f.id().equals(s.mob().factionId())));
            }
        }
        assertTrue(any);
        assertFalse(layout.stairwells().isEmpty());
    }
}
