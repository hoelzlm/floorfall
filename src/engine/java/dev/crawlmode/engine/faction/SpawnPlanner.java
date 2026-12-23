package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.space.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

public final class SpawnPlanner {
    public static final int MOBS_PER_ROOM = 3;

    private SpawnPlanner() {}

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Set<CellPos> lairs, Function<String, Body> bodies, long seed) {
        return lairs.contains(cell.pos()) ? List.of() : forCell(cell, areas, bodies, seed);
    }

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Function<String, Body> bodies, long seed) {
        if (cell.area() < 1 || cell.template().stairwellMarker().isPresent()
                || cell.template().role() == FloorTemplate.Role.VILLAGE) {
            return List.of();
        }
        var faction = areas.factionOf(cell.area());
        if (faction.isEmpty()) {
            return List.of();
        }
        Random rnd = new Random(seed * 31 + cell.pos().x() * 7919L + cell.pos().z() * 104729L);
        int total = 0;
        for (Rank r : Rank.values()) {
            total += faction.get().mob(r).weight();
        }
        List<PlannedSpawn> out = new ArrayList<>();
        for (int i = 0; i < MOBS_PER_ROOM; i++) {
            int at = rnd.nextInt(total);
            MobDef pick = null;
            for (Rank r : Rank.values()) {
                MobDef m = faction.get().mob(r);
                if (at < m.weight()) {
                    pick = m;
                    break;
                }
                at -= m.weight();
            }
            List<StandingRoom.Spot> spots = StandingRoom.in(cell, bodies.apply(pick.entity()));
            if (!spots.isEmpty()) {
                StandingRoom.Spot spot = spots.get(rnd.nextInt(spots.size()));
                out.add(new PlannedSpawn(pick, spot.x(), FloorLayout.FLOOR_Y + 1, spot.z()));
            }
        }
        return out;
    }
}
