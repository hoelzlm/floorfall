package dev.crawlmode.engine.audience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CrateLandingTest {
    private static final CrateLanding LANDING = AudienceRulesTest.shipped().crateLanding();
    private static final int WORLDS = 5;
    private static final int FEET = FloorLayout.FLOOR_Y + 1;

    private record World(FloorLayout layout, Set<CellPos> bossCells) implements CrateLanding.Ground {
        @Override
        public boolean isSolid(int x, int y, int z) {
            return layout.blockAt(x, y, z).isPresent();
        }

        @Override
        public boolean isFree(int x, int y, int z) {
            return !isSolid(x, y, z);
        }

        Optional<CrateLanding.Spot> choose(int x, int y, int z, Random random) {
            return choose(new CrateLanding.Stance(x, y, z, 0, 0), random);
        }

        Optional<CrateLanding.Spot> choose(CrateLanding.Stance crawler, Random random) {
            return LANDING.choose(layout, bossCells, this, crawler, random::nextInt);
        }
    }

    private static World world(FloorSpec spec, long worldSeed) {
        long seed = spec.seedFor(worldSeed);
        FloorLayout layout = FloorLayout.generate(seed,
                TemplateLibrary.parse(DataFile.read(spec.templatesResource()).text()), spec);
        Factions factions = Factions.load(new StringReader(FloorSpec.readFactionData("factions")));
        Bosses bosses = Bosses.load(new StringReader(FloorSpec.readFactionData("bosses")), factions);
        FactionAreas areas = FactionAreas.assign(factions.forFloor(spec.floor()), layout.areaCount());
        List<BossPlacement> placements = BossPlan.generate(layout, areas, factions.forFloor(spec.floor()), bosses, Bodies::of, seed)
                .placements();
        return new World(layout, placements.stream().map(p -> CellPos.containing(p.x(), p.z())).collect(Collectors.toSet()));
    }

    private static int[] standingPlace(World world, CellPos cell) {
        for (int y = FEET; y < FEET + 3; y++) {
            for (int offset = 0; offset < FloorTemplate.SIZE * FloorTemplate.SIZE; offset++) {
                int x = cell.originX() + (offset + 8) % FloorTemplate.SIZE;
                int z = cell.originZ() + (offset / FloorTemplate.SIZE + 8) % FloorTemplate.SIZE;
                if (world.isSolid(x, y - 1, z) && world.isFree(x, y, z) && world.isFree(x, y + 1, z)) {
                    return new int[] {x, y, z};
                }
            }
        }
        throw new AssertionError("nowhere to stand in " + cell);
    }

    @Test
    void crateLandsOnFreeGroundOfTheFloorAndNeverInABossRoomOrStairwell() {
        Random random = new Random(43);
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < WORLDS; seed++) {
                World world = world(spec, seed);
                Set<CellPos> stairwells = world.layout().stairwells().stream().map(w -> w.cell()).collect(Collectors.toSet());
                for (Cell cell : world.layout().cells()) {
                    int[] at = standingPlace(world, cell.pos());
                    world.choose(at[0], at[1], at[2], random).ifPresent(spot -> {
                        CellPos landed = CellPos.containing(spot.x(), spot.z());
                        assertTrue(world.layout().cell(landed).isPresent(), "off the Floor");
                        assertFalse(world.bossCells().contains(landed), "in a Boss room");
                        assertFalse(stairwells.contains(landed), "in a Stairwell room");
                        assertTrue(world.isSolid(spot.x(), spot.y() - 1, spot.z()), "no ground");
                        for (int up = 0; up <= spot.fall(); up++) {
                            assertTrue(world.isFree(spot.x(), spot.y() + up, spot.z()), "in a wall");
                        }
                    });
                }
            }
        }
    }

    @Test
    void everyOrdinaryRoomHasAPlaceForACrate() {
        Random random = new Random(43);
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < WORLDS; seed++) {
                World world = world(spec, seed);
                for (Cell cell : world.layout().cells()) {
                    if (cell.template().role() == FloorTemplate.Role.STAIRWELL_ROOM || world.bossCells().contains(cell.pos())) {
                        continue;
                    }
                    int[] at = standingPlace(world, cell.pos());
                    assertTrue(world.choose(at[0], at[1], at[2], random).isPresent(),
                            "Floor " + spec.floor() + " " + cell.template().name());
                }
            }
        }
    }

    @Test
    void crateNeverLandsBehindAWallTheCrawlerCannotWalkAround() {
        World open = world(FloorSpec.ALL.getFirst(), 1);
        CrateLanding.Ground cage = new CrateLanding.Ground() {
            private boolean wall(int x, int z) {
                return Math.max(Math.abs(x - 8), Math.abs(z - 8)) == 2;
            }

            @Override
            public boolean isSolid(int x, int y, int z) {
                return y < FEET || wall(x, z);
            }

            @Override
            public boolean isFree(int x, int y, int z) {
                return !isSolid(x, y, z);
            }
        };
        assertEquals(Optional.empty(), LANDING.choose(open.layout(), Set.of(), cage,
                new CrateLanding.Stance(8, FEET, 8, 0, 0), bound -> 0));
    }

    @Test
    void crateKeepsAFewStepsAway() {
        World world = world(FloorSpec.ALL.getFirst(), 1);
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            CrateLanding.Spot spot = world.choose(8, FEET, 8, random).orElseThrow();
            int steps = Math.abs(spot.x() - 8) + Math.abs(spot.z() - 8);
            assertTrue(steps >= 3 && steps <= 9, "steps " + steps);
        }
    }

    @Test
    void crateLandsWhereTheCrawlerIsLooking() {
        World world = world(FloorSpec.ALL.getFirst(), 1);
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            CrateLanding.Spot spot = world.choose(new CrateLanding.Stance(8, FEET, 8, 0, -1), random).orElseThrow();
            assertTrue(spot.z() < 8 && Math.abs(spot.x() - 8) <= 8 - spot.z(), "out of view at " + spot);
        }
    }

    @Test
    void crateLandsOutOfViewWhenTheCrawlerFacesAWall() {
        World world = world(FloorSpec.ALL.getFirst(), 1);
        CrateLanding.Ground wallAhead = new CrateLanding.Ground() {
            @Override
            public boolean isSolid(int x, int y, int z) {
                return z < 8 || world.isSolid(x, y, z);
            }

            @Override
            public boolean isFree(int x, int y, int z) {
                return !isSolid(x, y, z);
            }
        };
        assertNotEquals(Optional.empty(), LANDING.choose(world.layout(), Set.of(), wallAhead,
                new CrateLanding.Stance(8, FEET, 8, 0, -1), bound -> 0));
    }

    @Test
    void aJumpingCrawlerGetsACrateToo() {
        World world = world(FloorSpec.ALL.getFirst(), 1);
        assertNotEquals(Optional.empty(), world.choose(8, FEET + 1, 8, new Random(1)));
    }
}
