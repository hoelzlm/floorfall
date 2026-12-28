package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.space.Body;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

public final class BossPlan {
    private static final int ATTEMPTS = 100;
    private static final int ROOMY_SPOTS = 48;

    private final List<BossPlacement> placements;

    private BossPlan(List<BossPlacement> placements) {
        this.placements = placements;
    }

    public static BossPlan generate(FloorLayout layout, FactionAreas areas, List<Faction> factions, Bosses bosses,
            Function<String, Body> bodies, long seed) {
        Random rnd = new Random(seed * 0x9E3779B97F4A7C15L + 0xB055);
        List<List<Cell>> roomsPerFaction = new ArrayList<>();
        List<List<Integer>> areasPerFaction = new ArrayList<>();
        for (Faction f : factions) {
            List<Integer> owned = new ArrayList<>();
            for (int a = 1; a < layout.areaCount(); a++) {
                if (areas.factionOf(a).map(x -> x.id().equals(f.id())).orElse(false)) {
                    owned.add(a);
                }
            }
            areasPerFaction.add(owned);
            List<Cell> rooms = new ArrayList<>();
            for (Cell c : layout.cells()) {
                if (owned.contains(c.area()) && c.template().role() == FloorTemplate.Role.ROOM) {
                    rooms.add(c);
                }
            }
            roomsPerFaction.add(rooms);
        }

        int[] chosenArea = new int[factions.size()];
        boolean solved = false;
        for (int attempt = 0; attempt < ATTEMPTS && !solved; attempt++) {
            for (int i = 0; i < factions.size(); i++) {
                List<Integer> owned = areasPerFaction.get(i);
                chosenArea[i] = owned.get(rnd.nextInt(owned.size()));
            }
            solved = solvable(layout, areas, factions, chosenArea);
        }
        if (!solved) {
            for (int i = 0; i < factions.size(); i++) {
                chosenArea[i] = areasPerFaction.get(i).get(0);
            }
        }

        List<Stairwell> candidates = new ArrayList<>();
        for (Stairwell w : layout.stairwells()) {
            if (layout.cell(w.cell()).orElseThrow().area() > 0) {
                candidates.add(w);
            }
        }
        List<BossPlacement> out = new ArrayList<>();
        for (int i = 0; i < factions.size(); i++) {
            BossDef def = bosses.of(factions.get(i).id());
            List<Cell> rooms = new ArrayList<>();
            for (Cell c : roomsPerFaction.get(i)) {
                if (c.area() == chosenArea[i]) {
                    rooms.add(c);
                }
            }
            StandingRoom.Spot spot = spotFor(def, bodies.apply(def.entity()), rooms, rnd);
            Optional<Stairwell> reveals = def.revealsStairwell()
                    ? Optional.of(candidates.get(rnd.nextInt(candidates.size()))) : Optional.empty();
            out.add(new BossPlacement(def, chosenArea[i], spot.x(), FloorLayout.FLOOR_Y + 1, spot.z(), reveals));
        }
        for (Domain domain : areas.domains()) {
            int seat = areas.seatOf(domain);
            BossDef def = bosses.of(domain.id());
            List<Cell> rooms = layout.cells().stream()
                    .filter(cell -> cell.area() == seat && cell.template().role() == FloorTemplate.Role.ROOM).toList();
            StandingRoom.Spot spot = roomiestSpot(def, bodies.apply(def.entity()), rooms, rnd);
            List<Stairwell> revealed = out.stream().flatMap(placed -> placed.reveals().stream()).toList();
            List<Stairwell> hidden = candidates.stream().filter(well -> !revealed.contains(well)).toList();
            List<Stairwell> from = hidden.isEmpty() ? candidates : hidden;
            out.add(new BossPlacement(def, seat, spot.x(), FloorLayout.FLOOR_Y + 1, spot.z(),
                    Optional.of(from.get(rnd.nextInt(from.size())))));
        }
        return new BossPlan(List.copyOf(out));
    }

    private static StandingRoom.Spot spotFor(BossDef def, Body body, List<Cell> rooms, Random rnd) {
        List<List<StandingRoom.Spot>> lairs = rooms.stream().map(room -> StandingRoom.in(room, body))
                .sorted(Comparator.comparingInt((List<StandingRoom.Spot> spots) -> spots.size()).reversed()).toList();
        int roomiest = lairs.isEmpty() ? 0 : lairs.getFirst().size();
        if (roomiest == 0) {
            throw new IllegalStateException("no room of its area fits " + def.name());
        }
        List<List<StandingRoom.Spot>> roomy = lairs.stream()
                .filter(spots -> spots.size() >= Math.min(roomiest, ROOMY_SPOTS)).toList();
        List<StandingRoom.Spot> spots = roomy.get(rnd.nextInt(roomy.size()));
        return spots.get(rnd.nextInt(spots.size()));
    }

    private static StandingRoom.Spot roomiestSpot(BossDef def, Body body, List<Cell> rooms, Random rnd) {
        List<StandingRoom.Spot> spots = rooms.stream().map(room -> StandingRoom.in(room, body))
                .max(Comparator.comparingInt((List<StandingRoom.Spot> found) -> found.size())).orElse(List.of());
        if (spots.isEmpty()) {
            throw new IllegalStateException("no room of its Seat fits " + def.name());
        }
        return spots.get(rnd.nextInt(spots.size()));
    }

    private static boolean solvable(FloorLayout layout, FactionAreas areas, List<Faction> factions, int[] bossArea) {
        Set<String> dead = new HashSet<>();
        boolean progress = true;
        while (progress) {
            progress = false;
            Set<Integer> reachable = Reachability.areas(layout, areas, dead);
            for (int i = 0; i < factions.size(); i++) {
                if (!dead.contains(factions.get(i).id()) && reachable.contains(bossArea[i])) {
                    dead.add(factions.get(i).id());
                    progress = true;
                }
            }
        }
        return dead.size() == factions.size();
    }

    public List<BossPlacement> placements() {
        return placements;
    }

    public List<BossPlacement> placementsIn(CellPos cell) {
        return placements.stream()
                .filter(p -> Math.floorDiv(p.x(), 16) == cell.x() && Math.floorDiv(p.z(), 16) == cell.z())
                .toList();
    }

    public Optional<BossPlacement> of(String id) {
        return placements.stream().filter(p -> p.def().id().equals(id)).findFirst();
    }
}
