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
    private static final double ELBOW_ROOM = 2;
    private static final int MIDDLE = FloorTemplate.SIZE / 2;
    private static final double CLEAR_OF_A_LAIR = 8;
    private static final int JOINED_TO_A_LAIR = 0;
    private static final int WALLED_OFF_FROM_A_LAIR = 1;
    private static final int AWAY_FROM_EVERY_LAIR = 2;

    private record Candidate(Cell cell, List<SpawnPoint> spots, int shelter) {
        Optional<Candidate> clearOf(List<SpawnPoint> slots) {
            List<SpawnPoint> clear = spots.stream().filter(spot -> gap(spot, slots) >= APART).toList();
            return clear.isEmpty() ? Optional.empty() : Optional.of(new Candidate(cell, clear, shelter));
        }

        SpawnPoint spot() {
            return spots.getFirst();
        }
    }

    private ArrivalPlanner() {}

    public static List<SpawnPoint> plan(FloorLayout layout, Set<CellPos> lairs, Set<CellPos> doors) {
        Set<CellPos> free = withoutAGate(layout);
        List<Candidate> candidates = new ArrayList<>(layout.cells().stream()
                .filter(cell -> free.contains(cell.pos()) && !lairs.contains(cell.pos()) && !doors.contains(cell.pos())
                        && !cell.pos().equals(SpawnPoint.ARRIVAL_CELL) && isCalm(cell.template()))
                .map(cell -> new Candidate(cell, spotsIn(cell).stream().filter(spot -> isClearOf(spot, lairs)).toList(),
                        shelter(cell, lairs)))
                .filter(found -> !found.spots().isEmpty()).toList());
        List<SpawnPoint> slots = new ArrayList<>(List.of(layout.spawn()));
        for (int section = 1; section < layout.areaCount() && slots.size() < SLOTS; section++) {
            int area = section;
            candidates.stream().filter(found -> found.cell().area() == area).flatMap(found -> found.clearOf(slots).stream())
                    .max(Comparator.comparingInt(Candidate::shelter)
                            .thenComparing(ArrivalPlanner::isVillage)
                            .thenComparing(Comparator.comparingInt((Candidate found) -> found.cell().open().size()).reversed())
                            .thenComparingDouble(found -> gap(found.spot(), slots)))
                    .ifPresent(found -> take(found, candidates, slots));
        }
        while (slots.size() < SLOTS && !candidates.isEmpty()) {
            take(candidates.stream().max(Comparator.comparing((Candidate found) -> found.cell().area() >= 0)
                    .thenComparingInt(Candidate::shelter)
                    .thenComparingDouble(found -> gap(found.spot(), slots))
                    .thenComparing(ArrivalPlanner::isVillage)).orElseThrow(), candidates, slots);
        }
        return List.copyOf(slots);
    }

    private static boolean isClearOf(SpawnPoint spot, Set<CellPos> lairs) {
        return lairs.stream().allMatch(lair -> {
            double across = Math.max(0, Math.max(lair.originX() - spot.x(), spot.x() + 1 - lair.originX() - FloorTemplate.SIZE));
            double along = Math.max(0, Math.max(lair.originZ() - spot.z(), spot.z() + 1 - lair.originZ() - FloorTemplate.SIZE));
            return Math.hypot(across, along) >= CLEAR_OF_A_LAIR;
        });
    }

    private static int shelter(Cell cell, Set<CellPos> lairs) {
        if (cell.open().stream().anyMatch(side -> lairs.contains(cell.pos().next(side)))) {
            return JOINED_TO_A_LAIR;
        }
        boolean beside = lairs.stream().anyMatch(lair -> Math.abs(lair.x() - cell.pos().x()) <= 1
                && Math.abs(lair.z() - cell.pos().z()) <= 1);
        return beside ? WALLED_OFF_FROM_A_LAIR : AWAY_FROM_EVERY_LAIR;
    }

    public static List<SpawnPoint> placesAround(FloorLayout layout, SpawnPoint slot) {
        Cell cell = layout.cell(slot.cell()).orElseThrow();
        List<SpawnPoint> free = StandingRoom.in(cell, CRAWLER).stream().filter(spot -> isGoodGround(cell, spot.x(), spot.z()))
                .map(ArrivalPlanner::on).filter(spot -> !spot.equals(slot)).sorted(Comparator.comparingDouble(spot -> spot.distanceTo(slot))).toList();
        List<SpawnPoint> places = new ArrayList<>(List.of(slot));
        for (double apart : new double[] {ELBOW_ROOM, 1}) {
            for (SpawnPoint spot : free) {
                if (places.size() < SLOTS && gap(spot, places) >= apart) {
                    places.add(spot);
                }
            }
        }
        return List.copyOf(places);
    }

    private static SpawnPoint on(StandingRoom.Spot spot) {
        return new SpawnPoint(spot.x(), FloorLayout.FLOOR_Y + 1, spot.z());
    }

    static Set<CellPos> withoutAGate(FloorLayout layout) {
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
        return slots.stream().mapToDouble(slot -> slot.distanceTo(spot)).min().orElseThrow();
    }

    private static boolean isCalm(FloorTemplate template) {
        return template.role() != FloorTemplate.Role.STAIRWELL_ROOM && template.track().isEmpty() && template.heaters().isEmpty()
                && template.tide().isEmpty() && template.otherScene().isEmpty()
                && template.props(Prop.FOOTLIGHT_FIRST).isEmpty() && template.props(Prop.FOOTLIGHT_SECOND).isEmpty();
    }

    private static List<SpawnPoint> spotsIn(Cell cell) {
        Set<StandingRoom.Spot> room = new HashSet<>(StandingRoom.in(cell, CRAWLER));
        return room.stream().filter(spot -> isRoomy(cell, room, spot))
                .sorted(Comparator.comparingInt((StandingRoom.Spot spot) -> Math.max(Math.abs(spot.x() - cell.pos().originX() - MIDDLE),
                                Math.abs(spot.z() - cell.pos().originZ() - MIDDLE)))
                        .thenComparingInt(StandingRoom.Spot::z).thenComparingInt(StandingRoom.Spot::x))
                .map(ArrivalPlanner::on).toList();
    }

    private static boolean isRoomy(Cell cell, Set<StandingRoom.Spot> room, StandingRoom.Spot spot) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = spot.x() + dx;
                int z = spot.z() + dz;
                if (!room.contains(new StandingRoom.Spot(x, z)) || !isGoodGround(cell, x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isGoodGround(Cell cell, int blockX, int blockZ) {
        int x = blockX - cell.pos().originX();
        int z = blockZ - cell.pos().originZ();
        return !KeptFree.isBesideATrader(cell, x, z)
                && cell.template().blockAt(x, 0, z, cell.open()).filter(ground -> !ground.isWater() && !ground.isHarmful()).isPresent();
    }
}
