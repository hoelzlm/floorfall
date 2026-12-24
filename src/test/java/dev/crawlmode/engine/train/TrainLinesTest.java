package dev.crawlmode.engine.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrainLinesTest {
    private static final Set<Side> THROUGH = EnumSet.of(Side.WEST, Side.EAST);

    private static FloorTemplate template(String headers) {
        return FloorTemplate.parse("name tunnel\nrole corridor\nheight 2\npalette # minecraft:stone\n" + headers
                + "layer 0\n" + "################\n".repeat(16));
    }

    private static Cell track(int x, int z, Set<Side> open) {
        return new Cell(new CellPos(x, z), -1, open, template("turns\ntrack 6 9\n").lyingAlong(open));
    }

    @Test
    void trackCellsInARowAreOneLine() {
        List<TrainLine> lines = TrainLines.through(List.of(track(2, 0, THROUGH), track(3, 0, THROUGH), track(4, 0, THROUGH)), Set.of());

        assertEquals(List.of(new TrainLine(Side.EAST, 32, 8, 48, 2, List.of(new CellPos(2, 0), new CellPos(3, 0), new CellPos(4, 0)))), lines);
    }

    @Test
    void aLineRunsSouthThroughCellsOpenThatWay() {
        Set<Side> down = EnumSet.of(Side.NORTH, Side.SOUTH);
        List<TrainLine> lines = TrainLines.through(List.of(track(0, 1, down), track(0, 0, down)), Set.of());

        assertEquals(List.of(new TrainLine(Side.SOUTH, 8, 0, 32, 2, List.of(new CellPos(0, 0), new CellPos(0, 1)))), lines);
    }

    @Test
    void aWallACellWithoutTrackAndALairEndALine() {
        Cell plain = new Cell(new CellPos(4, 0), -1, THROUGH, template(""));
        List<Cell> cells = List.of(track(0, 0, EnumSet.of(Side.WEST)), track(1, 0, THROUGH), track(2, 0, THROUGH), track(3, 0, THROUGH), plain);

        List<TrainLine> lines = TrainLines.through(cells, Set.of(new CellPos(3, 0)));

        assertEquals(List.of(List.of(new CellPos(0, 0)), List.of(new CellPos(1, 0), new CellPos(2, 0))),
                lines.stream().map(TrainLine::cells).toList());
    }

    @Test
    void whoStandsBesideTheTrackIsSafe() {
        TrainLine line = new TrainLine(Side.EAST, 0, 8, 64, 2, List.of(new CellPos(0, 0)));

        assertTrue(line.isOnTrack(30, 8) && line.isOnTrack(30, 9.5));
        assertTrue(!line.isOnTrack(30, 11) && !line.isOnTrack(-2, 8) && !line.isOnTrack(66, 8));
        assertEquals(40, line.nearestPoint(40, 20).x(), 1e-9);
        assertEquals(64, line.nearestPoint(90, 3).x(), 1e-9);
    }
}
