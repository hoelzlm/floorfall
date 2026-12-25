package dev.crawlmode.engine.ending;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.Stairwell;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RuinPlan {
    public record Room(CellPos cell, int openSides, boolean stairwell) {}

    public record Being(double x, double z) {}

    public static final RuinPlan NONE = new RuinPlan(List.of());
    private static final double CENTRE = 7.5;
    private static final double HALF_A_LANE = 3;
    private static final double SIGHT = 40;
    private static final double SIGHT_WIDTH = 2.2;
    private static final int CALM_MARGIN = 3;
    private static final int CLOSE = 1;
    private static final double MEETS = 16;

    private final List<Room> rooms;
    private final List<CellPos> stairwells;
    private final Map<CellPos, Room> byCell = new HashMap<>();
    private final Map<CellPos, Integer> steps = new HashMap<>();

    public RuinPlan(List<Room> rooms) {
        this.rooms = List.copyOf(rooms);
        this.stairwells = rooms.stream().filter(Room::stairwell).map(Room::cell).toList();
        rooms.forEach(room -> byCell.put(room.cell(), room));
        countSteps();
    }

    public static RuinPlan of(FloorLayout layout) {
        Set<CellPos> wells = new HashSet<>(layout.stairwells().stream().map(Stairwell::cell).toList());
        List<Room> rooms = new ArrayList<>();
        for (Cell cell : layout.cells()) {
            int open = 0;
            for (Side side : cell.open()) {
                open |= 1 << side.ordinal();
            }
            rooms.add(new Room(cell.pos(), open, wells.contains(cell.pos())));
        }
        return new RuinPlan(rooms);
    }

    public List<Room> rooms() {
        return rooms;
    }

    public boolean isCalm(double x, double z) {
        return stairwells.stream().anyMatch(well -> well.distanceFromMiddle(x, z) < FloorTemplate.SIZE / 2.0 + CALM_MARGIN);
    }

    public boolean keepsTheGround(int x, int z) {
        Room room = byCell.get(CellPos.containing(x, z));
        if (room == null || isCalm(x + 0.5, z + 0.5)) {
            return true;
        }
        double fromX = Math.floorMod(x, FloorTemplate.SIZE) - CENTRE;
        double fromZ = Math.floorMod(z, FloorTemplate.SIZE) - CENTRE;
        if (Math.abs(fromX) <= HALF_A_LANE && Math.abs(fromZ) <= HALF_A_LANE) {
            return true;
        }
        for (Side side : Side.values()) {
            boolean ahead = fromX * side.dx + fromZ * side.dz > 0;
            boolean inTheLane = Math.abs(side.dx == 0 ? fromX : fromZ) <= HALF_A_LANE;
            if ((room.openSides() & 1 << side.ordinal()) != 0 && ahead && inTheLane) {
                return true;
            }
        }
        return false;
    }

    public boolean mayDrop(CellPos cell, double crawlerX, double crawlerZ, double away) {
        CellPos crawler = CellPos.containing((int) Math.floor(crawlerX), (int) Math.floor(crawlerZ));
        if (!byCell.containsKey(cell) || cell.distanceFromMiddle(crawlerX, crawlerZ) < FloorTemplate.SIZE / 2.0 + away) {
            return false;
        }
        return stairwells.stream().noneMatch(well -> areClose(cell, well)) && stepsToAStairwell(cell) > stepsToAStairwell(crawler);
    }

    public static boolean isMetIn(CellPos cell, double crawlerX, double crawlerZ, List<Being> beings) {
        return beings.stream().anyMatch(being -> CellPos.containing((int) Math.floor(being.x()), (int) Math.floor(being.z())).equals(cell)
                && Math.hypot(being.x() - crawlerX, being.z() - crawlerZ) < MEETS);
    }

    private static boolean areClose(CellPos one, CellPos other) {
        return Math.max(Math.abs(one.x() - other.x()), Math.abs(one.z() - other.z())) <= CLOSE;
    }

    public int stepsToAStairwell(CellPos cell) {
        return steps.getOrDefault(cell, Integer.MAX_VALUE);
    }

    public boolean hidesAStairwell(double eyeX, double eyeZ, double x, double z) {
        return stairwells.stream().anyMatch(well -> {
            double toX = well.middleX() - eyeX;
            double toZ = well.middleZ() - eyeZ;
            double length = Math.hypot(toX, toZ);
            if (length > SIGHT || length < 1) {
                return false;
            }
            double along = ((x - eyeX) * toX + (z - eyeZ) * toZ) / length;
            double beside = Math.abs((x - eyeX) * toZ - (z - eyeZ) * toX) / length;
            return along > 0 && along < length && beside < SIGHT_WIDTH;
        });
    }

    private void countSteps() {
        Deque<CellPos> next = new ArrayDeque<>();
        stairwells.forEach(well -> {
            steps.put(well, 0);
            next.add(well);
        });
        while (!next.isEmpty()) {
            CellPos at = next.poll();
            for (Side side : Side.values()) {
                CellPos beside = new CellPos(at.x() + side.dx, at.z() + side.dz);
                if ((byCell.get(at).openSides() & 1 << side.ordinal()) != 0 && byCell.containsKey(beside) && !steps.containsKey(beside)) {
                    steps.put(beside, steps.get(at) + 1);
                    next.add(beside);
                }
            }
        }
    }
}
