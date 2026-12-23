package dev.crawlmode.engine.progression;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgressionPaceTest {
    private static final UUID CRAWLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final double SHARE_OF_MONSTERS_KILLED = 0.6;
    private static final int WORLDS = 20;

    private static List<PlannedSpawn> monstersOn(FloorSpec spec, long worldSeed) {
        try (InputStream in = ProgressionPaceTest.class.getResourceAsStream(spec.templatesResource())) {
            long seed = spec.seedFor(worldSeed);
            FloorLayout layout = FloorLayout.generate(seed,
                    TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)), spec);
            Factions factions = Factions.load(new StringReader(FloorSpec.readFactionData("factions")));
            FactionAreas areas = FactionAreas.assign(factions.forFloor(spec.floor()), layout.areaCount());
            return layout.cells().stream().flatMap(cell -> SpawnPlanner.forCell(cell, areas, Bodies::of, seed).stream()).toList();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static void clear(Progression progression, FloorSpec spec, long worldSeed) {
        List<PlannedSpawn> monsters = monstersOn(spec, worldSeed);
        monsters.stream().limit(Math.round(monsters.size() * SHARE_OF_MONSTERS_KILLED))
                .forEach(spawn -> progression.mobKilled(CRAWLER, spawn.mob().rank(), spec.floor()));
        for (int boss = 0; boss < 2; boss++) {
            progression.mobKilled(CRAWLER, Rank.ELITE, spec.floor());
            progression.bossKilled(CRAWLER, LootTier.GOLD, spec.floor());
        }
    }

    private static int level(Progression progression) {
        return progression.sheet(CRAWLER).orElseThrow().level();
    }

    @Test
    void clearingMostOfAFloorReachesTheIntendedLevels() {
        for (long world = 0; world < WORLDS; world++) {
            Progression progression = new Progression(
                    ProgressionRules.load(new StringReader(ProgressionRulesTest.shippedText())));
            progression.begin(CRAWLER);
            List.of(LootTier.COPPER, LootTier.COPPER, LootTier.SILVER, LootTier.SILVER, LootTier.SILVER,
                    LootTier.SILVER, LootTier.GOLD, LootTier.GOLD).forEach(tier -> progression.achieved(CRAWLER, tier));
            clear(progression, FloorSpec.ALL.get(0), world);
            progression.descended(CRAWLER, 1);
            int afterFloorOne = level(progression);
            clear(progression, FloorSpec.ALL.get(1), world);
            progression.descended(CRAWLER, 2);
            int afterFloorTwo = level(progression);
            clear(progression, FloorSpec.ALL.get(2), world);
            int beforeTheWin = level(progression);
            String levels = "world " + world + ": " + afterFloorOne + ", " + afterFloorTwo + ", " + beforeTheWin;
            assertTrue(afterFloorOne >= 8 && afterFloorOne <= 10, levels);
            assertTrue(afterFloorTwo >= 18 && afterFloorTwo <= 20, levels);
            assertTrue(beforeTheWin >= 25 && beforeTheWin <= 30, levels);
        }
    }
}
