package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import dev.crawlmode.engine.space.Body;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

class BossSpotTest {
    private static final int SEEDS = 300;
    private static final Factions FACTIONS = Factions.load(new StringReader(FloorSpec.readFactionData("factions")));
    private static final Bosses BOSSES = Bosses.load(new StringReader(FloorSpec.readFactionData("bosses")), FACTIONS);

    private static TemplateLibrary library(FloorSpec spec) {
        try (var in = BossSpotTest.class.getResourceAsStream(spec.templatesResource())) {
            return TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void onEveryFloor(int seeds, BiConsumer<FloorSpec, FloorLayout> check) {
        for (FloorSpec spec : FloorSpec.ALL) {
            TemplateLibrary library = library(spec);
            for (long seed = 0; seed < seeds; seed++) {
                check.accept(spec, FloorLayout.generate(seed, library, spec));
            }
        }
    }

    private static FactionAreas areas(FloorSpec spec, FloorLayout layout) {
        return FactionAreas.assign(FACTIONS.forFloor(spec.floor()), layout.areaCount());
    }

    private static boolean touchesABlock(FloorLayout layout, Body body, int x, int y, int z) {
        double half = body.width() / 2;
        for (int bx = (int) Math.floor(x + 0.5 - half); bx < x + 0.5 + half; bx++) {
            for (int bz = (int) Math.floor(z + 0.5 - half); bz < z + 0.5 + half; bz++) {
                for (int by = y; by < y + body.height(); by++) {
                    if (layout.blockAt(bx, by, bz).isPresent()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void aBossOfItsRealSizeStandsClearOfEveryBlock() {
        List<String> stuck = new ArrayList<>();
        onEveryFloor(SEEDS, (spec, layout) -> {
            for (BossPlacement p : BossPlan.generate(layout, areas(spec, layout), FACTIONS.forFloor(spec.floor()), BOSSES,
                    Bodies::of, 17).placements()) {
                if (touchesABlock(layout, Bodies.of(p.def().entity()), p.x(), p.y(), p.z())) {
                    stuck.add("floor " + spec.floor() + " " + p.def().name() + " at " + p.x() + " " + p.z());
                }
            }
        });
        assertEquals(List.of(), stuck);
    }

    @Test
    void aFactionMobOfItsRealSizeStandsClearOfEveryBlock() {
        List<String> stuck = new ArrayList<>();
        onEveryFloor(SEEDS / 10, (spec, layout) -> {
            for (Cell cell : layout.cells()) {
                for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, areas(spec, layout), Bodies::of, 5)) {
                    if (touchesABlock(layout, Bodies.of(spawn.mob().entity()), spawn.x(), spawn.y(), spawn.z())) {
                        stuck.add("floor " + spec.floor() + " " + spawn.mob().name() + " at " + spawn.x() + " " + spawn.z());
                    }
                }
            }
        });
        assertEquals(List.of(), stuck);
    }

    @Test
    void everyRoomHoldsEveryBossOfItsFloor() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (FloorTemplate room : library(spec).rooms()) {
                Cell cell = new Cell(new CellPos(0, 0), 1, Set.of(Side.values()), room);
                FACTIONS.forFloor(spec.floor()).forEach(faction -> assertFalse(
                        StandingRoom.in(cell, Bodies.of(BOSSES.of(faction.id()).entity())).isEmpty(), room.name() + " " + faction.name()));
            }
        }
    }

    @Test
    void aWalledOffCornerIsNotPartOfARoom() {
        FloorTemplate watch = library(FloorSpec.forFloor(3).orElseThrow()).rooms().stream()
                .filter(room -> room.name().equals("ruin_watch")).findFirst().orElseThrow();
        List<StandingRoom.Spot> spots = StandingRoom.in(new Cell(new CellPos(0, 0), 1, Set.of(), watch), new Body(0.6, 1.8));
        assertFalse(spots.contains(new StandingRoom.Spot(12, 2)));
    }
}
