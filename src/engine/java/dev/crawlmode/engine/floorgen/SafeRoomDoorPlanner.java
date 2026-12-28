package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.ToIntBiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class SafeRoomDoorPlanner {
    public static final int DOORS_PER_FLOOR = 4;
    private static final int DOORS_AT_ONCE = 2;
    public static final int MIN_SPACING_CELLS = 2;
    public static final int BOSS_CLEARANCE_CELLS = 1;
    public static final int BORROWED_SPACING_BLOCKS = 8;
    private static final int WIDE = 1;
    private static final int NARROW = 0;
    private static final int CLEAR_AHEAD = 2;

    private SafeRoomDoorPlanner() {}

    public static int doorsFor(int areas) {
        return Math.max(DOORS_PER_FLOOR, areas - 1);
    }

    public static List<Entrance> plan(int floor, FloorLayout layout, Set<CellPos> bossCells) {
        List<CellPos> cells = layout.cells().stream().filter(cell -> cell.template().role() != FloorTemplate.Role.STAIRWELL_ROOM
                && !cell.pos().equals(SpawnPoint.ARRIVAL_CELL)).map(Cell::pos).toList();
        int areas = layout.areaCount();
        Set<CellPos> atOnce = areas < Sections.LARGE ? Set.of() : ArrivalPlanner.withoutAGate(layout);
        return plan(floor, terrainOf(layout), cells, bossCells, new Wanted(doorsFor(areas), atOnce));
    }

    public static List<Entrance> plan(int floor, DoorTerrain terrain, List<CellPos> cells, Set<CellPos> bossCells) {
        return plan(floor, terrain, cells, bossCells, new Wanted(DOORS_PER_FLOOR, Set.of()));
    }

    private record Wanted(int doors, Set<CellPos> atOnce) {
        int ofThoseAtOnce() {
            return atOnce.isEmpty() ? 0 : DOORS_AT_ONCE;
        }

        boolean isMetBy(List<Entrance> chosen) {
            return chosen.size() >= doors && chosen.stream().filter(this::isAtOnce).count() >= ofThoseAtOnce();
        }

        boolean isAtOnce(Entrance entrance) {
            return atOnce.contains(entrance.door().cell());
        }
    }

    private static List<Entrance> plan(int floor, DoorTerrain terrain, List<CellPos> cells, Set<CellPos> bossCells, Wanted wanted) {
        List<CellPos> eligible = cells.stream().filter(c -> !nearBoss(c, bossCells)).toList();
        List<Entrance> roomy = firstSpots(floor, terrain, eligible, WIDE);
        List<Entrance> own = wanted.isMetBy(chooseByCells(roomy, MIN_SPACING_CELLS, wanted)) ? roomy : firstSpots(floor, terrain, eligible, NARROW);
        for (int spacing = MIN_SPACING_CELLS; spacing >= 1; spacing--) {
            List<Entrance> chosen = chooseByCells(own, spacing, wanted);
            if (wanted.isMetBy(chosen)) {
                return List.copyOf(chosen);
            }
        }
        Set<CellPos> taken = own.stream().map(entrance -> entrance.door().cell()).collect(Collectors.toSet());
        List<CellPos> bare = eligible.stream().filter(cell -> !taken.contains(cell)).toList();
        List<Entrance> widened = new ArrayList<>(own);
        for (CellPos cell : bare) {
            for (CellPos neighbour : eligible) {
                if (distance(cell, neighbour) == 1) {
                    widened.addAll(spots(floor, terrain, neighbour, NARROW).toList());
                }
            }
        }
        List<Entrance> chosen = choose(widened, SafeRoomDoorPlanner::blockDistance, BORROWED_SPACING_BLOCKS, wanted);
        if (wanted.isMetBy(chosen)) {
            return List.copyOf(chosen);
        }
        throw new IllegalStateException("Floor " + floor + " has no room for " + wanted.doors() + " Safe Room Doors");
    }

    public static List<Entrance> candidates(int floor, DoorTerrain terrain, CellPos cell) {
        return spots(floor, terrain, cell, NARROW).toList();
    }

    private static List<Entrance> firstSpots(int floor, DoorTerrain terrain, List<CellPos> cells, int clearBeside) {
        return cells.stream().flatMap(cell -> spots(floor, terrain, cell, clearBeside).findFirst().stream()).toList();
    }

    private static List<Entrance> chooseByCells(List<Entrance> candidates, int spacing, Wanted wanted) {
        return choose(candidates, (a, b) -> distance(a.door().cell(), b.door().cell()), spacing, wanted);
    }

    private static List<Entrance> choose(List<Entrance> candidates, ToIntBiFunction<Entrance, Entrance> distance,
            int minimum, Wanted wanted) {
        List<Entrance> first = wanted.ofThoseAtOnce() == 0 ? candidates : candidates.stream().filter(wanted::isAtOnce).toList();
        List<Entrance> most = List.of();
        for (Entrance start : first) {
            List<Entrance> chosen = chooseAround(start, candidates, distance, minimum, wanted);
            if (chosen.size() > most.size()) {
                most = chosen;
            }
            if (most.size() == wanted.doors()) {
                break;
            }
        }
        return most;
    }

    private static List<Entrance> chooseAround(Entrance first, List<Entrance> candidates, ToIntBiFunction<Entrance, Entrance> distance,
            int minimum, Wanted wanted) {
        List<Entrance> remaining = new ArrayList<>(candidates);
        List<Entrance> chosen = new ArrayList<>(List.of(first));
        remaining.remove(first);
        while (chosen.size() < wanted.doors()) {
            List<Entrance> from = chosen.size() < wanted.ofThoseAtOnce()
                    ? remaining.stream().filter(wanted::isAtOnce).toList() : remaining;
            Optional<Entrance> next = farthestFromChosen(from, chosen, distance, minimum);
            if (next.isEmpty()) {
                break;
            }
            chosen.add(next.get());
            remaining.remove(next.get());
        }
        return chosen;
    }

    private static Optional<Entrance> farthestFromChosen(List<Entrance> candidates, List<Entrance> chosen,
            ToIntBiFunction<Entrance, Entrance> distance, int minimum) {
        Entrance best = null;
        int bestGap = minimum - 1;
        for (Entrance c : candidates) {
            int gap = Integer.MAX_VALUE;
            for (Entrance d : chosen) {
                gap = Math.min(gap, distance.applyAsInt(c, d));
            }
            if (gap > bestGap) {
                best = c;
                bestGap = gap;
            }
        }
        return Optional.ofNullable(best);
    }

    private static boolean nearBoss(CellPos pos, Set<CellPos> bossCells) {
        return bossCells.stream().anyMatch(b -> distance(pos, b) <= BOSS_CLEARANCE_CELLS);
    }

    private static int distance(CellPos a, CellPos b) {
        return Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z()));
    }

    private static int blockDistance(Entrance a, Entrance b) {
        return Math.max(Math.abs(a.door().x() - b.door().x()), Math.abs(a.door().z() - b.door().z()));
    }

    private static Stream<Entrance> spots(int floor, DoorTerrain terrain, CellPos cell, int clearBeside) {
        List<DoorPos> all = new ArrayList<>();
        int y = FloorLayout.FLOOR_Y + 1;
        for (int x = 0; x < FloorTemplate.SIZE; x++) {
            for (int z = 0; z < FloorTemplate.SIZE; z++) {
                for (DoorFacing facing : DoorFacing.values()) {
                    all.add(new DoorPos(floor, cell.originX() + x, y, cell.originZ() + z, facing));
                }
            }
        }
        Collections.shuffle(all, new Random(cell.x() * 31L + cell.z()));
        List<DoorPos> backed = all.stream().filter(door -> isBacked(terrain, door, 0))
                .sorted(Comparator.comparingInt((DoorPos door) -> sight(terrain, cell, door)).reversed()).toList();
        return Front.ALL.stream().flatMap(front -> backed.stream().filter(door -> fits(terrain, cell, door, front, clearBeside)).map(door -> new Entrance(door, front)));
    }

    private static boolean isBacked(DoorTerrain t, DoorPos door, int side) {
        int x = Front.x(door, side, Front.WALL);
        int z = Front.z(door, side, Front.WALL);
        for (int up = 0; up < Front.BACKED_HEIGHT; up++) {
            if (!t.wall(x, door.y() + up, z) || t.gate(x, door.y() + up, z)) {
                return false;
            }
        }
        return true;
    }

    private static int sight(DoorTerrain t, CellPos cell, DoorPos door) {
        int out = Front.PORCH;
        while (out < FloorTemplate.SIZE && isWalkable(t, cell, Front.x(door, 0, out), door.y(), Front.z(door, 0, out))) {
            out++;
        }
        return out;
    }

    private static boolean fits(DoorTerrain t, CellPos cell, DoorPos door, Front front, int clearBeside) {
        Set<CellPos> footprint = new HashSet<>();
        for (int side = -front.half(); side <= front.half(); side++) {
            if (!isBacked(t, door, side) || !cell.equals(CellPos.containing(Front.x(door, side, Front.WALL), Front.z(door, side, Front.WALL)))) {
                return false;
            }
            for (int out = Front.HOUSE; out <= Front.PORCH; out++) {
                int x = Front.x(door, side, out);
                int z = Front.z(door, side, out);
                if (!isWalkable(t, cell, x, door.y(), z) || t.keptFree(x, z) || !isFreeUpTo(t, x, door.y(), z)) {
                    return false;
                }
                if (out == Front.HOUSE || front.standsOnTheGround(side)) {
                    footprint.add(new CellPos(x, z));
                }
            }
        }
        int beside = Math.max(clearBeside, front.half() - 1);
        for (int out = Front.PORCH + 1; out <= Front.PORCH + CLEAR_AHEAD; out++) {
            for (int side = -beside; side <= beside; side++) {
                if (!isWalkable(t, cell, Front.x(door, side, out), door.y(), Front.z(door, side, out))) {
                    return false;
                }
            }
        }
        return isDry(t, door, front) && leavesTheRoomWhole(t, cell, door.y(), footprint);
    }

    private static boolean isDry(DoorTerrain t, DoorPos door, Front front) {
        for (int side = -front.half() - 1; side <= front.half() + 1; side++) {
            for (int out = Front.WALL; out <= Front.PORCH + 1; out++) {
                for (int up = -1; up < Front.HEIGHT; up++) {
                    if (t.wet(Front.x(door, side, out), door.y() + up, Front.z(door, side, out))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isFreeUpTo(DoorTerrain t, int x, int y, int z) {
        for (int up = 0; up < Front.HEIGHT; up++) {
            if (t.solid(x, y + up, z)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWalkable(DoorTerrain t, CellPos cell, int x, int y, int z) {
        return CellPos.containing(x, z).equals(cell) && t.solid(x, y - 1, z) && !t.solid(x, y, z) && !t.solid(x, y + 1, z) && !t.stairwell(x, y, z);
    }

    private static boolean leavesTheRoomWhole(DoorTerrain t, CellPos cell, int y, Set<CellPos> footprint) {
        Set<CellPos> around = new HashSet<>();
        for (CellPos column : footprint) {
            for (Side side : Side.values()) {
                CellPos next = new CellPos(column.x() + side.dx, column.z() + side.dz);
                if (!footprint.contains(next) && isWalkable(t, cell, next.x(), y, next.z())) {
                    around.add(next);
                }
            }
        }
        Set<CellPos> reached = new HashSet<>();
        Deque<CellPos> open = new ArrayDeque<>(around.stream().limit(1).toList());
        while (!open.isEmpty()) {
            CellPos at = open.pop();
            if (reached.add(at)) {
                for (Side side : Side.values()) {
                    CellPos next = new CellPos(at.x() + side.dx, at.z() + side.dz);
                    if (!footprint.contains(next) && isWalkable(t, cell, next.x(), y, next.z())) {
                        open.push(next);
                    }
                }
            }
        }
        return reached.containsAll(around);
    }

    private static DoorTerrain terrainOf(FloorLayout layout) {
        return new DoorTerrain() {
            @Override
            public boolean solid(int x, int y, int z) {
                return layout.blockAt(x, y, z).filter(block -> !block.isWater()).isPresent() || layout.changes(x, y, z);
            }

            @Override
            public boolean wall(int x, int y, int z) {
                return layout.isProtected(x, y, z) && !layout.changes(x, y, z);
            }

            @Override
            public boolean gate(int x, int y, int z) {
                return layout.isGate(x, y, z);
            }

            @Override
            public boolean wet(int x, int y, int z) {
                return layout.isWet(x, y, z);
            }

            @Override
            public boolean stairwell(int x, int y, int z) {
                return layout.isStairwell(x, y, z);
            }

            @Override
            public boolean keptFree(int x, int z) {
                return layout.cellAt(x, z).filter(cell -> KeptFree.in(cell, Math.floorMod(x, FloorTemplate.SIZE), Math.floorMod(z, FloorTemplate.SIZE))).isPresent();
            }
        };
    }
}
