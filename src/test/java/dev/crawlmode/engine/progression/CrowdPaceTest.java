package dev.crawlmode.engine.progression;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.floorgen.ArrivalGuard;
import dev.crawlmode.engine.floorgen.ArrivalPlanner;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import dev.crawlmode.engine.scale.CrawlSize;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CrowdPaceTest {
    private static final double SHARE_OF_MONSTERS_KILLED = 0.6;
    private static final int LEVELS_OF_LUCK = 2;
    private static final int LEVELS_OF_LUCK_IN_ONE_WORLD = 3;
    private static final int WORLDS = 3;
    private static final Factions FACTIONS = Factions.shipped();

    private record Crowd(int crawlers, int inEachAct) {
        int acts() {
            return crawlers / inEachAct;
        }
    }

    private static final List<Crowd> CROWDS = List.of(new Crowd(3, 1), new Crowd(3, 3), new Crowd(5, 5), new Crowd(10, 10),
            new Crowd(10, 2), new Crowd(10, 1));

    private record Cleared(int level, int monsters) {}

    private static Cleared clear(FloorSpec spec, long world, Crowd crowd) {
        CrawlSize size = new CrawlSize();
        size.begin(IntStream.range(0, crowd.crawlers()).mapToObj(n -> new UUID(0, n)).toList());
        long seed = spec.seedFor(world);
        FloorLayout layout = FloorLayout.generate(seed, TemplateLibrary.shipped(spec), spec);
        FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(spec.floor()), layout.areaCount());
        ArrivalGuard guard = new ArrivalGuard(layout, ArrivalPlanner.plan(layout, Set.of()).subList(0, crowd.acts()));
        PlayedFloor played = PlayedFloor.of(areas);
        Function<Cell, Stream<PlannedSpawn>> spawns =
                cell -> SpawnPlanner.forCell(cell, areas, Set.of(), guard, size.monstersPerRoom(), Bodies::of, seed).stream();
        List<PlannedSpawn> monsters = layout.cells().stream().filter(played::clears).flatMap(spawns).toList();
        int onTheWholeFloor = (int) layout.cells().stream().flatMap(spawns).count();
        double worth = size.killWorth(Set.of(), crowd.inEachAct(), SpawnPlanner.abundance(Set.of(), guard, size.monstersPerRoom()));
        Progression progression = new Progression(ProgressionRules.load(new StringReader(ProgressionRulesTest.shippedText())));
        UUID crawler = new UUID(0, 1);
        progression.begin(crawler);
        progression.raiseTo(crawler, spec.fromLevel());
        if (spec.floor() == 1) {
            List.of(LootTier.COPPER, LootTier.COPPER, LootTier.SILVER, LootTier.SILVER, LootTier.SILVER, LootTier.SILVER,
                    LootTier.GOLD, LootTier.GOLD).forEach(tier -> progression.achieved(crawler, tier));
        }
        int reached = Math.min(monsters.size(), onTheWholeFloor / crowd.acts());
        int killed = (int) Math.round(reached * SHARE_OF_MONSTERS_KILLED);
        monsters.stream().limit(killed).forEach(spawn -> progression.mobKilled(crawler, spawn.mob().rank(), spec.floor(), worth));
        if (crowd.acts() <= 3) {
            played.killBosses(progression, crawler, spec.floor());
        } else {
            played.killOneBoss(progression, crawler, spec.floor());
        }
        progression.descended(crawler, spec.floor());
        return new Cleared(progression.sheet(crawler).orElseThrow().level(), reached);
    }

    @Test
    void crowdsOfEveryShapeLeaveAFloorAtAboutItsLevel() {
        List<String> off = new ArrayList<>();
        StringBuilder table = new StringBuilder("floor | alone");
        CROWDS.forEach(crowd -> table.append(" | ").append(crowd.crawlers()).append(" in ").append(crowd.acts()));
        for (FloorSpec spec : FloorSpec.ALL) {
            table.append(String.format(Locale.ROOT, "%n%d (to %d)", spec.floor(), spec.toLevel()));
            for (Crowd crowd : List.of(new Crowd(1, 1), CROWDS.get(0), CROWDS.get(1), CROWDS.get(2), CROWDS.get(3), CROWDS.get(4),
                    CROWDS.get(5))) {
                int level = 0;
                int monsters = 0;
                for (long world = 0; world < WORLDS; world++) {
                    Cleared cleared = clear(spec, world, crowd);
                    level += cleared.level();
                    monsters += cleared.monsters();
                    if (Math.abs(cleared.level() - spec.toLevel()) > LEVELS_OF_LUCK_IN_ONE_WORLD) {
                        off.add("Floor " + spec.floor() + " " + crowd + " world " + world + ": " + cleared.level());
                    }
                }
                if (Math.abs(level / (double) WORLDS - spec.toLevel()) > LEVELS_OF_LUCK) {
                    off.add("Floor " + spec.floor() + " " + crowd + " on average: " + level / (double) WORLDS);
                }
                table.append(String.format(Locale.ROOT, " | L%d, %d", level / WORLDS, monsters / WORLDS));
            }
        }
        System.out.println(table);
        assertTrue(off.isEmpty(), table + "\n" + off);
    }
}
