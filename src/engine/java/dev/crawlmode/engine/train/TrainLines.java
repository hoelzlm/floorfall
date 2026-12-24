package dev.crawlmode.engine.train;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.Track;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TrainLines {
    private TrainLines() {}

    public static List<TrainLine> through(Collection<Cell> cells, Set<CellPos> lairs) {
        Map<CellPos, Cell> tracks = new HashMap<>();
        cells.stream().filter(cell -> cell.template().track().isPresent() && !lairs.contains(cell.pos()))
                .forEach(cell -> tracks.put(cell.pos(), cell));
        List<TrainLine> lines = new ArrayList<>();
        tracks.values().stream().sorted(Comparator.comparingInt((Cell cell) -> cell.pos().x()).thenComparingInt(cell -> cell.pos().z())).forEach(cell -> {
            Track track = trackOf(cell);
            if (!leadsOn(tracks, cell, track.towards().opposite())) {
                lines.add(from(tracks, cell, track));
            }
        });
        return List.copyOf(lines);
    }

    private static TrainLine from(Map<CellPos, Cell> tracks, Cell first, Track track) {
        List<CellPos> run = new ArrayList<>(List.of(first.pos()));
        for (Cell cell = first; leadsOn(tracks, cell, track.towards()); cell = tracks.get(run.getLast())) {
            run.add(next(cell.pos(), track.towards()));
        }
        boolean east = track.towards() == Side.EAST;
        return new TrainLine(track.towards(), first.pos().originX() + (east ? 0 : track.middle()), first.pos().originZ() + (east ? track.middle() : 0),
                run.size() * FloorTemplate.SIZE, track.halfWidth(), List.copyOf(run));
    }

    private static boolean leadsOn(Map<CellPos, Cell> tracks, Cell cell, Side side) {
        Cell next = tracks.get(next(cell.pos(), side));
        return next != null && cell.open().contains(side) && next.open().contains(side.opposite())
                && trackOf(next).equals(trackOf(cell));
    }

    private static Track trackOf(Cell cell) {
        return cell.template().track().orElseThrow();
    }

    private static CellPos next(CellPos pos, Side side) {
        return new CellPos(pos.x() + side.dx, pos.z() + side.dz);
    }
}
