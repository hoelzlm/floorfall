package dev.crawlmode.engine.floorgen;

import dev.crawlmode.engine.faction.Domains;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public final class FloorLayout {
    public static final int FLOOR_Y = 60;

    public static final int DEFAULT_AREAS = 5;
    private static final int GATE_STEP = 3;

    private final int areaCount;
    private final Map<CellPos, Cell> cells;
    private final List<Stairwell> stairwells;
    private final List<Gate> gates;

    private FloorLayout(int areaCount, Map<CellPos, Cell> cells, List<Stairwell> stairwells, List<Gate> gates) {
        this.gates = gates;
        this.areaCount = areaCount;
        this.cells = cells;
        this.stairwells = stairwells;
    }

    static FloorLayout assemble(int areaCount, Map<CellPos, Cell> cells, List<Stairwell> stairwells, List<Gate> gates) {
        return new FloorLayout(areaCount, Collections.unmodifiableMap(cells), List.copyOf(stairwells), List.copyOf(gates));
    }

    public static FloorLayout generate(long seed, TemplateLibrary library) {
        return generate(seed, library, DEFAULT_AREAS);
    }

    public static FloorLayout generate(long seed, TemplateLibrary library, int areas) {
        return generate(seed, library, areas, 5, 6);
    }

    public static FloorLayout generate(long seed, TemplateLibrary library, FloorSpec spec) {
        return generate(seed, library, spec, Domains.shippedOn(spec.floor()).seatParents(spec.areas()));
    }

    public static FloorLayout generate(long seed, TemplateLibrary library, FloorSpec spec, List<Set<Integer>> seatParents) {
        if (!library.villages().isEmpty()) {
            return VillageRuinsLayout.generate(seed, library, spec, seatParents);
        }
        return generate(seed, library, spec.areas(), spec.minStairwells(), spec.maxStairwells(), seatParents);
    }

    public static FloorLayout generate(long seed, TemplateLibrary library, int areas, int minWells, int maxWells) {
        return generate(seed, library, areas, minWells, maxWells, List.of());
    }

    private static FloorLayout generate(long seed, TemplateLibrary library, int areas, int minWells, int maxWells,
            List<Set<Integer>> seatParents) {
        Random rnd = new Random(seed);

        Sections sections = Sections.grow(areas, seatParents, rnd);
        List<CellPos> centres = sections.centres();
        List<Sections.Link> links = sections.links();

        Map<CellPos, Integer> areaOf = new LinkedHashMap<>();
        Map<CellPos, Set<Side>> open = new HashMap<>();
        for (int a = 0; a < centres.size(); a++) {
            CellPos c = centres.get(a);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    areaOf.put(new CellPos(c.x() + dx, c.z() + dz), a);
                }
            }
            connectRooms(c, open, rnd);
        }
        List<Gate> gates = new ArrayList<>();
        for (int li = 0; li < links.size(); li++) {
            Sections.Link link = links.get(li);
            Side side = link.side();
            CellPos p = centres.get(link.parent());
            if (link.parent() > 0) {
                gates.add(new Gate(li + 1, link.parent(), step(p, side, GATE_STEP), side));
            }
            CellPos prev = step(p, side, 1);
            for (int i = 2; i <= Sections.LATTICE - 1; i++) {
                CellPos next = step(p, side, i);
                if (i < Sections.LATTICE - 1) {
                    areaOf.put(next, -1);
                }
                join(open, prev, side);
                prev = next;
            }
        }

        int wellCount = minWells + rnd.nextInt(maxWells - minWells + 1);
        List<CellPos> startCandidates = new ArrayList<>();
        List<CellPos> otherCandidates = new ArrayList<>();
        for (Map.Entry<CellPos, Integer> e : areaOf.entrySet()) {
            if (e.getValue() == 0 && !e.getKey().equals(new CellPos(0, 0))) {
                startCandidates.add(e.getKey());
            } else if (e.getValue() > 0 && e.getValue() < areas - seatParents.size()) {
                otherCandidates.add(e.getKey());
            }
        }
        Collections.shuffle(startCandidates, rnd);
        Collections.shuffle(otherCandidates, rnd);
        Set<CellPos> wellCells = new HashSet<>();
        wellCells.add(startCandidates.get(0));
        wellCells.addAll(otherCandidates.subList(0, wellCount - 1));

        Map<CellPos, Cell> cells = new LinkedHashMap<>();
        List<Stairwell> wells = new ArrayList<>();
        List<FloorTemplate> rooms = library.rooms();
        List<FloorTemplate> arrivalRooms = TemplateLibrary.fittingArrival(rooms);
        List<FloorTemplate> corridors = library.corridors();
        List<FloorTemplate> wellRooms = library.stairwellRooms();
        for (Map.Entry<CellPos, Integer> e : areaOf.entrySet()) {
            CellPos pos = e.getKey();
            Set<Side> sides = open.getOrDefault(pos, EnumSet.noneOf(Side.class));
            FloorTemplate t;
            if (e.getValue() < 0) {
                t = corridors.get(rnd.nextInt(corridors.size()));
            } else if (wellCells.contains(pos)) {
                t = StairwellRooms.pick(wellRooms, sides, rnd);
                FloorTemplate.Marker m = t.stairwellMarker().orElseThrow();
                wells.add(new Stairwell(pos, pos.x() * 16 + m.x(), FLOOR_Y + m.y(), pos.z() * 16 + m.z()));
            } else if (pos.equals(SpawnPoint.ARRIVAL_CELL)) {
                t = arrivalRooms.get(rnd.nextInt(arrivalRooms.size()));
            } else {
                t = rooms.get(rnd.nextInt(rooms.size()));
            }
            cells.put(pos, new Cell(pos, e.getValue(), Collections.unmodifiableSet(EnumSet.copyOf(
                    sides.isEmpty() ? EnumSet.noneOf(Side.class) : sides)), t.lyingAlong(sides)));
        }
        return new FloorLayout(centres.size(), Collections.unmodifiableMap(cells), List.copyOf(wells), List.copyOf(gates));
    }

    public FloorLayout with(List<Entrance> entrances, FloorStyle style) {
        Map<CellPos, Cell> built = new LinkedHashMap<>(cells);
        for (Entrance entrance : entrances) {
            built.computeIfPresent(entrance.door().cell(), (pos, cell) -> new Cell(pos, cell.area(), cell.open(),
                    cell.template().with(entrance.front().blocks(entrance.door(), style))));
        }
        return assemble(areaCount, built, stairwells, gates);
    }

    private static CellPos step(CellPos p, Side side, int n) {
        return new CellPos(p.x() + side.dx * n, p.z() + side.dz * n);
    }

    private static void join(Map<CellPos, Set<Side>> open, CellPos from, Side side) {
        open.computeIfAbsent(from, k -> EnumSet.noneOf(Side.class)).add(side);
        CellPos to = new CellPos(from.x() + side.dx, from.z() + side.dz);
        open.computeIfAbsent(to, k -> EnumSet.noneOf(Side.class)).add(side.opposite());
    }

    private static void connectRooms(CellPos centre, Map<CellPos, Set<Side>> open, Random rnd) {
        record Edge(CellPos from, Side side) {}
        List<Edge> edges = new ArrayList<>();
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                CellPos p = new CellPos(centre.x() + dx, centre.z() + dz);
                if (dx < 1) {
                    edges.add(new Edge(p, Side.EAST));
                }
                if (dz < 1) {
                    edges.add(new Edge(p, Side.SOUTH));
                }
            }
        }
        Collections.shuffle(edges, rnd);
        Map<CellPos, CellPos> parent = new HashMap<>();
        int extra = 2;
        for (Edge e : edges) {
            CellPos a = root(parent, e.from());
            CellPos b = root(parent, new CellPos(e.from().x() + e.side().dx, e.from().z() + e.side().dz));
            if (!a.equals(b)) {
                parent.put(a, b);
                join(open, e.from(), e.side());
            } else if (extra > 0) {
                extra--;
                join(open, e.from(), e.side());
            }
        }
    }

    private static CellPos root(Map<CellPos, CellPos> parent, CellPos p) {
        while (parent.containsKey(p)) {
            p = parent.get(p);
        }
        return p;
    }

    public int areaCount() {
        return areaCount;
    }

    public List<Cell> cells() {
        return List.copyOf(cells.values());
    }

    public Optional<Cell> cellAt(double x, double z) {
        return cell(CellPos.containing((int) Math.floor(x), (int) Math.floor(z)));
    }

    public boolean isVillage(double x, double z) {
        return cellAt(x, z).filter(found -> found.template().role() == FloorTemplate.Role.VILLAGE).isPresent();
    }

    public Optional<Cell> cell(CellPos pos) {
        return Optional.ofNullable(cells.get(pos));
    }

    public List<Gate> gates() {
        return gates;
    }

    public List<Stairwell> stairwells() {
        return stairwells;
    }

    public boolean isStairwell(int x, int y, int z) {
        Cell cell = cells.get(CellPos.containing(x, z));
        return cell != null && cell.template().isLanding(Math.floorMod(x, 16), y - FLOOR_Y, Math.floorMod(z, 16));
    }

    public boolean isStairwellGate(int x, int y, int z) {
        Cell cell = cells.get(CellPos.containing(x, z));
        return cell != null && cell.template().isSeal(Math.floorMod(x, 16), y - FLOOR_Y, Math.floorMod(z, 16));
    }

    public SpawnPoint spawn() {
        return SpawnPoint.ARRIVAL;
    }

    public Optional<TemplateBlock> blockAt(int x, int y, int z) {
        Cell cell = cells.get(new CellPos(Math.floorDiv(x, 16), Math.floorDiv(z, 16)));
        if (cell == null) {
            return Optional.empty();
        }
        return cell.template().blockAt(Math.floorMod(x, 16), y - FLOOR_Y, Math.floorMod(z, 16), cell.open());
    }

    public boolean isGate(int x, int y, int z) {
        Cell cell = cells.get(new CellPos(Math.floorDiv(x, 16), Math.floorDiv(z, 16)));
        return cell != null && cell.template().isGate(Math.floorMod(x, 16), y - FLOOR_Y, Math.floorMod(z, 16));
    }

    public boolean isWet(int x, int y, int z) {
        Cell cell = cells.get(CellPos.containing(x, z));
        return cell != null && cell.template().isWet(Math.floorMod(x, FloorTemplate.SIZE), y - FLOOR_Y, Math.floorMod(z, FloorTemplate.SIZE));
    }

    public boolean isProtected(int x, int y, int z) {
        return blockAt(x, y, z).map(b -> !b.secret()).orElse(false) || changes(x, y, z);
    }

    public boolean changes(int x, int y, int z) {
        Cell cell = cells.get(CellPos.containing(x, z));
        return cell != null && cell.template().changes(Math.floorMod(x, FloorTemplate.SIZE), y - FLOOR_Y, Math.floorMod(z, FloorTemplate.SIZE));
    }
}
