package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.floorgen.ArrivalGuard;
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
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class SpawnPlanner {
    public static final int MOBS_PER_ROOM = 3;
    private static final int MOST_MOVED_INTO_A_ROOM = 3;
    private static final int MOST_IN_A_ROOM = 8;
    private static final int ELITES_IN_A_SEAT = 3;
    private static final int SHAMANS_IN_A_SEAT = 1;

    private SpawnPlanner() {}

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Set<CellPos> lairs, Function<String, Body> bodies, long seed) {
        return lairs.contains(cell.pos()) ? List.of() : forCell(cell, areas, bodies, seed);
    }

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Set<CellPos> lairs, ArrivalGuard guard,
            Function<String, Body> bodies, long seed) {
        return forCell(cell, areas, lairs, guard, MOBS_PER_ROOM, bodies, seed);
    }

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Set<CellPos> lairs, ArrivalGuard guard, int perRoom,
            Function<String, Body> bodies, long seed) {
        return lairs.contains(cell.pos()) || guard.keepsFree(cell.pos()) ? List.of()
                : forCell(cell, areas, bodies, seed, perRoom + movedInto(cell, lairs, guard, perRoom),
                        spot -> !guard.isSeenFrom(spot.x(), spot.z()));
    }

    public static double abundance(Set<CellPos> lairs, ArrivalGuard guard, int perRoom) {
        List<Cell> homes = guard.layout().cells().stream()
                .filter(cell -> housesMonsters(cell) && !lairs.contains(cell.pos())).toList();
        int stocked = homes.stream().filter(cell -> !guard.keepsFree(cell.pos()))
                .mapToInt(cell -> perRoom + movedInto(cell, lairs, guard, perRoom)).sum();
        return homes.isEmpty() ? 1 : (double) stocked / (MOBS_PER_ROOM * homes.size());
    }

    private static int movedInto(Cell cell, Set<CellPos> lairs, ArrivalGuard guard, int perRoom) {
        List<Cell> homes = guard.layout().cells().stream()
                .filter(other -> other.area() == cell.area() && housesMonsters(other) && !lairs.contains(other.pos())).toList();
        List<Cell> left = homes.stream().filter(home -> !guard.keepsFree(home.pos())).toList();
        int number = left.indexOf(cell);
        int moved = perRoom * (homes.size() - left.size());
        int most = Math.min(MOST_MOVED_INTO_A_ROOM, MOST_IN_A_ROOM - perRoom);
        return number < 0 ? 0 : Math.min(most, moved / left.size() + (number < moved % left.size() ? 1 : 0));
    }

    private static boolean housesMonsters(Cell cell) {
        return cell.area() >= 1 && cell.template().stairwellMarker().isEmpty() && cell.template().role() != FloorTemplate.Role.VILLAGE;
    }

    private record Weighted(MobDef mob, int weight) {}

    private static List<Weighted> poolOf(int area, FactionAreas areas) {
        return areas.domainOf(area)
                .map(domain -> areas.vassalsOf(domain).stream()
                        .flatMap(faction -> Stream.of(new Weighted(faction.mob(Rank.ELITE), ELITES_IN_A_SEAT),
                                new Weighted(faction.mob(Rank.SHAMAN), SHAMANS_IN_A_SEAT)))
                        .toList())
                .orElseGet(() -> areas.factionOf(area)
                        .map(faction -> Stream.of(Rank.values()).map(faction::mob).map(mob -> new Weighted(mob, mob.weight())).toList())
                        .orElse(List.of()));
    }

    public static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Function<String, Body> bodies, long seed) {
        return forCell(cell, areas, bodies, seed, MOBS_PER_ROOM, spot -> true);
    }

    private static List<PlannedSpawn> forCell(Cell cell, FactionAreas areas, Function<String, Body> bodies, long seed, int monsters,
            Predicate<StandingRoom.Spot> allowed) {
        if (!housesMonsters(cell)) {
            return List.of();
        }
        List<Weighted> pool = poolOf(cell.area(), areas);
        if (pool.isEmpty()) {
            return List.of();
        }
        Random rnd = new Random(seed * 31 + cell.pos().x() * 7919L + cell.pos().z() * 104729L);
        int total = pool.stream().mapToInt(Weighted::weight).sum();
        List<PlannedSpawn> out = new ArrayList<>();
        for (int i = 0; i < monsters; i++) {
            int at = rnd.nextInt(total);
            MobDef pick = null;
            for (Weighted candidate : pool) {
                if (at < candidate.weight()) {
                    pick = candidate.mob();
                    break;
                }
                at -= candidate.weight();
            }
            List<StandingRoom.Spot> spots = StandingRoom.in(cell, bodies.apply(pick.entity())).stream().filter(allowed).toList();
            if (!spots.isEmpty()) {
                StandingRoom.Spot spot = spots.get(rnd.nextInt(spots.size()));
                out.add(new PlannedSpawn(pick, spot.x(), FloorLayout.FLOOR_Y + 1, spot.z()));
            }
        }
        return out;
    }
}
