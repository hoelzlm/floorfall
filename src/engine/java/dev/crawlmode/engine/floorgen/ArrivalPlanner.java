package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.space.Body;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class ArrivalPlanner {
    public static final int SLOTS = 10;
    public static final int APART = 112;
    private static final Body CRAWLER = new Body(0.6, 1.8);
    private static final int MIDDLE = FloorTemplate.SIZE / 2;

    private record Candidate(Cell cell, List<SpawnPoint> spots) {
        Optional<Candidate> clearOf(List<SpawnPoint> slots) {
            List<SpawnPoint> clear = spots.stream().filter(spot -> gap(spot, slots) >= APART).toList();
            return clear.isEmpty() ? Optional.empty() : Optional.of(new Candidate(cell, clear));
        }

        SpawnPoint spot() {
            return spots.getFirst();
        }
    }

    private ArrivalPlanner() {}

    public static List<SpawnPoint> plan(FloorLayout layout, Set<CellPos> taken) {
        Set<CellPos> free = withoutAGate(layout);
        List<Candidate> candidates = new ArrayList<>(layout.cells().stream()
                .filter(cell -> free.contains(cell.pos()) && !taken.contains(cell.pos()) && !cell.pos().equals(SpawnPoint.ARRIVAL_CELL)
                        && isCalm(cell.template()))
                .map(cell -> new Candidate(cell, spotsIn(cell))).filter(found -> !found.spots().isEmpty()).toList());
        List<SpawnPoint> slots = new ArrayList<>(List.of(layout.spawn()));
        for (int section = 1; section < layout.areaCount(); section++) {
            int area = section;
            candidates.stream().filter(found -> found.cell().area() == area).flatMap(found -> found.clearOf(slots).stream())
                    .max(Comparator.comparing(ArrivalPlanner::isVillage)
                            .thenComparing(Comparator.comparingInt((Candidate found) -> found.cell().open().size()).reversed())
                            .thenComparingDouble(found -> gap(found.spot(), slots)))
                    .ifPresent(found -> take(found, candidates, slots));
        }
        while (slots.size() < SLOTS && !candidates.isEmpty()) {
            take(candidates.stream().max(Comparator.comparing((Candidate found) -> found.cell().area() >= 0)
                    .thenComparingDouble(found -> gap(found.spot(), slots))
                    .thenComparing(ArrivalPlanner::isVillage)).orElseThrow(), candidates, slots);
        }
        return List.copyOf(slots);
    }

    private static Set<CellPos> withoutAGate(FloorLayout layout) {
        Set<CellPos> gates = layout.gates().stream().map(Gate::cell).collect(Collectors.toSet());
        Set<CellPos> reached = new HashSet<>();
        Deque<CellPos> edge = new ArrayDeque<>(List.of(SpawnPoint.ARRIVAL_CELL));
        while (!edge.isEmpty()) {
            CellPos at = edge.pop();
            if (!gates.contains(at) && reached.add(at)) {
                layout.cell(at).orElseThrow().open().forEach(side -> edge.push(at.next(side)));
            }
        }
        return reached;
    }

    private static void take(Candidate found, List<Candidate> candidates, List<SpawnPoint> slots) {
        candidates.removeIf(other -> other.cell().equals(found.cell()));
        slots.add(found.spot());
    }

    private static boolean isVillage(Candidate found) {
        return found.cell().template().role() == FloorTemplate.Role.VILLAGE;
    }

    private static double gap(SpawnPoint spot, List<SpawnPoint> slots) {
        return slots.stream().mapToDouble(slot -> Math.hypot(slot.x() - spot.x(), slot.z() - spot.z())).min().orElseThrow();
    }

    private static boolean isCalm(FloorTemplate template) {
        return template.role() != FloorTemplate.Role.STAIRWELL_ROOM && template.track().isEmpty() && template.heaters().isEmpty()
                && template.tide().isEmpty() && template.otherScene().isEmpty()
                && template.props(Prop.FOOTLIGHT_FIRST).isEmpty() && template.props(Prop.FOOTLIGHT_SECOND).isEmpty();
    }

    static boolean isFit(Cell cell, SpawnPoint spot) {
        return isCalm(cell.template()) && isRoomy(cell, new HashSet<>(StandingRoom.in(cell, CRAWLER)), new StandingRoom.Spot(spot.x(), spot.z()));
    }

    private static List<SpawnPoint> spotsIn(Cell cell) {
        Set<StandingRoom.Spot> room = new HashSet<>(StandingRoom.in(cell, CRAWLER));
        return room.stream().filter(spot -> isRoomy(cell, room, spot))
                .sorted(Comparator.comparingInt((StandingRoom.Spot spot) -> Math.max(Math.abs(spot.x() - cell.pos().originX() - MIDDLE),
                                Math.abs(spot.z() - cell.pos().originZ() - MIDDLE)))
                        .thenComparingInt(StandingRoom.Spot::z).thenComparingInt(StandingRoom.Spot::x))
                .map(spot -> new SpawnPoint(spot.x(), FloorLayout.FLOOR_Y + 1, spot.z())).toList();
    }

    private static boolean isRoomy(Cell cell, Set<StandingRoom.Spot> room, StandingRoom.Spot spot) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = spot.x() + dx;
                int z = spot.z() + dz;
                if (!room.contains(new StandingRoom.Spot(x, z)) || !isFirm(cell, x - cell.pos().originX(), z - cell.pos().originZ())
                        || KeptFree.isBesideATrader(cell, x - cell.pos().originX(), z - cell.pos().originZ())) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isFirm(Cell cell, int x, int z) {
        return cell.template().blockAt(x, 0, z, cell.open()).filter(ground -> !ground.isWater() && !ground.isHarmful()).isPresent();
    }
}
