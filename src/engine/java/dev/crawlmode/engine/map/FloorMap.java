package dev.crawlmode.engine.map;

import dev.crawlmode.engine.aids.Area;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FloorMap implements Saved<FloorMap.Snapshot> {
    public record Snapshot(int floor, List<MapSpan> revealed, List<Area> painted, Set<MapCell> shownDoors, Set<CellPos> shownTiles) {
        public Snapshot {
            shownDoors = Set.copyOf(shownDoors);
            shownTiles = Set.copyOf(shownTiles);
        }
    }

    private final int floor;
    private final Set<MapCell> revealed = new HashSet<>();
    private final List<Area> painted = new ArrayList<>();
    private final Set<MapCell> shownDoors = new HashSet<>();
    private final Set<CellPos> shownTiles = new HashSet<>();
    private MapCell lastCentre;
    private List<MapDot> shownDots = List.of();

    public FloorMap(int floor) {
        this.floor = floor;
    }

    public int floor() {
        return floor;
    }

    public Set<MapCell> revealed() {
        return Set.copyOf(revealed);
    }

    public List<MapCell> shownDoors() {
        return List.copyOf(shownDoors);
    }

    public List<Area> painted() {
        return List.copyOf(painted);
    }

    public void paint(Area area) {
        painted.add(area);
    }

    public List<MapCell> newlyVisibleDoors(Collection<MapCell> doors) {
        List<MapCell> visible = new ArrayList<>();
        for (MapCell door : doors) {
            if (revealed.contains(door) && shownDoors.add(door)) {
                visible.add(door);
            }
        }
        return visible;
    }

    public List<MapTile> newlyVisibleTiles(List<MapSpan> spans, Map<CellPos, MapTile> tiles) {
        List<MapTile> visible = new ArrayList<>();
        for (MapSpan span : spans) {
            for (int x = span.fromX(); x <= span.toX(); x = CellPos.containing(x, span.z()).originX() + FloorTemplate.SIZE) {
                CellPos pos = CellPos.containing(x, span.z());
                if (tiles.containsKey(pos) && shownTiles.add(pos)) {
                    visible.add(tiles.get(pos));
                }
            }
        }
        return visible;
    }

    public List<MapTile> shownTiles(Map<CellPos, MapTile> tiles) {
        return shownTiles.stream().map(tiles::get).toList();
    }

    public List<MapDot> shownDots() {
        return shownDots;
    }

    public boolean isRevealed(int x, int z) {
        return revealed.contains(new MapCell(x, z));
    }

    public void forgetDots() {
        shownDots = List.of();
    }

    public boolean showDots(List<MapDot> dots) {
        if (dots.equals(shownDots)) {
            return false;
        }
        shownDots = List.copyOf(dots);
        return true;
    }

    public List<MapSpan> revealAround(int x, int z, int radius) {
        MapCell centre = new MapCell(x, z);
        if (centre.equals(lastCentre)) {
            return List.of();
        }
        lastCentre = centre;
        return revealDisc(x, z, radius);
    }

    public List<MapSpan> revealDisc(int x, int z, int radius) {
        List<MapSpan> spans = new ArrayList<>();
        for (int row = z - radius; row <= z + radius; row++) {
            int dz = row - z;
            int reach = (int) Math.floor(Math.sqrt((double) radius * radius - (double) dz * dz));
            boolean open = false;
            int start = 0;
            for (int column = x - reach; column <= x + reach; column++) {
                boolean added = revealed.add(new MapCell(column, row));
                if (added && !open) {
                    open = true;
                    start = column;
                } else if (!added && open) {
                    spans.add(new MapSpan(row, start, column - 1));
                    open = false;
                }
            }
            if (open) {
                spans.add(new MapSpan(row, start, x + reach));
            }
        }
        return spans;
    }

    public List<MapSpan> revealRect(MapRect rect) {
        List<MapSpan> spans = new ArrayList<>();
        for (int row = rect.fromZ(); row <= rect.toZ(); row++) {
            boolean open = false;
            int start = 0;
            for (int column = rect.fromX(); column <= rect.toX(); column++) {
                boolean added = revealed.add(new MapCell(column, row));
                if (added && !open) {
                    open = true;
                    start = column;
                } else if (!added && open) {
                    spans.add(new MapSpan(row, start, column - 1));
                    open = false;
                }
            }
            if (open) {
                spans.add(new MapSpan(row, start, rect.toX()));
            }
        }
        return spans;
    }

    public List<MapSpan> learn(List<MapSpan> found) {
        List<MapSpan> spans = new ArrayList<>();
        for (MapSpan span : found) {
            spans.addAll(revealRect(new MapRect(span.fromX(), span.z(), span.toX(), span.z())));
        }
        return spans;
    }

    public List<MapSpan> learnFrom(FloorMap other) {
        List<MapCell> learnt = new ArrayList<>();
        for (MapCell cell : other.revealed) {
            if (revealed.add(cell)) {
                learnt.add(cell);
            }
        }
        return spansOf(learnt);
    }

    public List<Area> unpainted(List<Area> areas) {
        return areas.stream().filter(area -> !painted.contains(area)).distinct().toList();
    }

    public List<MapSpan> spans() {
        return spansOf(new ArrayList<>(revealed));
    }

    private static List<MapSpan> spansOf(List<MapCell> cells) {
        cells.sort(Comparator.comparingInt(MapCell::z).thenComparingInt(MapCell::x));
        List<MapSpan> spans = new ArrayList<>();
        int i = 0;
        while (i < cells.size()) {
            MapCell first = cells.get(i);
            int last = first.x();
            i++;
            while (i < cells.size() && cells.get(i).z() == first.z() && cells.get(i).x() == last + 1) {
                last++;
                i++;
            }
            spans.add(new MapSpan(first.z(), first.x(), last));
        }
        return spans;
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(floor, spans(), painted(), shownDoors, shownTiles);
    }

    @Override
    public void restore(Snapshot snapshot) {
        revealed.clear();
        snapshot.revealed().forEach(span -> revealRect(new MapRect(span.fromX(), span.z(), span.toX(), span.z())));
        painted.clear();
        painted.addAll(snapshot.painted());
        shownDoors.clear();
        shownDoors.addAll(snapshot.shownDoors());
        shownTiles.clear();
        shownTiles.addAll(snapshot.shownTiles());
    }
}
