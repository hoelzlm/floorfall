package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.space.Body;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StandingRoom {
    public record Spot(int x, int z) {}

    private static final double CENTRE = 0.5;
    private static final int INNERMOST = 1;
    private static final int OUTERMOST = FloorTemplate.SIZE - 2;

    private StandingRoom() {}

    public static List<Spot> in(Cell cell, Body body) {
        Set<Spot> open = new HashSet<>();
        for (int z = INNERMOST; z <= OUTERMOST; z++) {
            for (int x = INNERMOST; x <= OUTERMOST; x++) {
                if (fits(cell, body, x, z)) {
                    open.add(new Spot(x, z));
                }
            }
        }
        Set<Spot> largest = Set.of();
        while (!open.isEmpty()) {
            Set<Spot> region = takeRegion(open);
            if (region.size() > largest.size()) {
                largest = region;
            }
        }
        return largest.stream().sorted((one, other) -> one.z() == other.z() ? one.x() - other.x() : one.z() - other.z())
                .map(spot -> new Spot(cell.pos().originX() + spot.x(), cell.pos().originZ() + spot.z())).toList();
    }

    private static boolean fits(Cell cell, Body body, int x, int z) {
        double half = body.width() / 2;
        int west = (int) Math.floor(x + CENTRE - half);
        int east = (int) Math.ceil(x + CENTRE + half) - 1;
        int north = (int) Math.floor(z + CENTRE - half);
        int south = (int) Math.ceil(z + CENTRE + half) - 1;
        if (west < INNERMOST || north < INNERMOST || east > OUTERMOST || south > OUTERMOST) {
            return false;
        }
        for (int row = north; row <= south; row++) {
            for (int column = west; column <= east; column++) {
                if (cell.template().blockAt(column, 0, row, cell.open()).isEmpty() && !cell.template().isTide(column, 0, row)) {
                    return false;
                }
                for (int y = 1; y <= Math.ceil(body.height()); y++) {
                    if (cell.template().blockAt(column, y, row, cell.open()).isPresent()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static Set<Spot> takeRegion(Set<Spot> open) {
        Set<Spot> region = new HashSet<>();
        Deque<Spot> edge = new ArrayDeque<>(List.of(open.iterator().next()));
        while (!edge.isEmpty()) {
            Spot spot = edge.pop();
            if (open.remove(spot)) {
                region.add(spot);
                for (Side side : Side.values()) {
                    edge.push(new Spot(spot.x() + side.dx, spot.z() + side.dz));
                }
            }
        }
        return region;
    }
}
