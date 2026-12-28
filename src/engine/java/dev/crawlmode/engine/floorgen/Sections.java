package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

record Sections(List<CellPos> centres, List<Link> links) {
    static final int LATTICE = 7;
    private static final int FREE_BESIDE_THE_START = 2;
    private static final int FREE_BESIDE_THE_START_OF_A_LARGE_FLOOR = 3;
    private static final int FEWEST_WITH_A_GATE = 4;
    static final int LARGE = 7;
    private static final int DEEPEST_OF_A_LARGE_FLOOR = 3;
    private static final int ATTEMPTS = 1000;
    private static final int REFUSED_BEFORE_LOOKING_AROUND = 64;

    record Link(int parent, Side side) {}

    static Sections grow(int areas, Random rnd) {
        return grow(areas, List.of(), rnd);
    }

    static Sections grow(int areas, List<Set<Integer>> seatParents, Random rnd) {
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            Optional<Sections> seated = growOrdinary(areas, areas - seatParents.size(), rnd)
                    .flatMap(ordinary -> seat(ordinary, areas, seatParents, rnd));
            if (seated.isPresent()) {
                return seated.get();
            }
        }
        throw new IllegalStateException("no layout of " + areas + " Sections has room for its Seats");
    }

    private static Optional<Sections> growOrdinary(int areas, int ordinary, Random rnd) {
        List<CellPos> centres = new ArrayList<>(List.of(new CellPos(0, 0)));
        List<Link> links = new ArrayList<>();
        int refused = 0;
        while (centres.size() < ordinary) {
            Link link = new Link(rnd.nextInt(centres.size()), Side.values()[rnd.nextInt(4)]);
            if (fits(centres, links, link, areas, ordinary)) {
                centres.add(beyond(centres.get(link.parent()), link.side()));
                links.add(link);
                refused = 0;
            } else if (++refused % REFUSED_BEFORE_LOOKING_AROUND == 0 && isStuck(centres, links, areas, ordinary)) {
                return Optional.empty();
            }
        }
        return Optional.of(new Sections(centres, links));
    }

    private static boolean fits(List<CellPos> centres, List<Link> links, Link link, int areas, int ordinary) {
        return !centres.contains(beyond(centres.get(link.parent()), link.side())) && isShallowEnough(links, link, areas)
                && leavesEnough(links, link, areas, ordinary);
    }

    private static boolean isStuck(List<CellPos> centres, List<Link> links, int areas, int ordinary) {
        return IntStream.range(0, centres.size()).boxed()
                .flatMap(parent -> Stream.of(Side.values()).map(side -> new Link(parent, side)))
                .noneMatch(link -> fits(centres, links, link, areas, ordinary));
    }

    private static Optional<Sections> seat(Sections ordinary, int areas, List<Set<Integer>> seatParents, Random rnd) {
        List<CellPos> centres = new ArrayList<>(ordinary.centres());
        List<Link> links = new ArrayList<>(ordinary.links());
        for (Set<Integer> parents : seatParents) {
            List<Link> open = new ArrayList<>();
            for (int parent : parents.stream().sorted().toList()) {
                for (Side side : Side.values()) {
                    Link link = new Link(parent, side);
                    if (!centres.contains(beyond(centres.get(parent), side)) && isShallowEnough(links, link, areas)) {
                        open.add(link);
                    }
                }
            }
            if (open.isEmpty()) {
                return Optional.empty();
            }
            Link link = open.get(rnd.nextInt(open.size()));
            centres.add(beyond(centres.get(link.parent()), link.side()));
            links.add(link);
        }
        return Optional.of(new Sections(List.copyOf(centres), List.copyOf(links)));
    }

    private static CellPos beyond(CellPos from, Side side) {
        return new CellPos(from.x() + side.dx * LATTICE, from.z() + side.dz * LATTICE);
    }

    private static boolean isShallowEnough(List<Link> links, Link next, int areas) {
        int depth = 1;
        for (int at = next.parent(); at > 0; at = links.get(at - 1).parent()) {
            depth++;
        }
        return areas < LARGE || depth <= DEEPEST_OF_A_LARGE_FLOOR;
    }

    private static boolean leavesEnough(List<Link> links, Link next, int areas, int ordinary) {
        int free = (int) links.stream().filter(link -> link.parent() == 0).count() + (next.parent() == 0 ? 1 : 0);
        int gated = links.size() + 1 - free;
        int wanted = areas < LARGE ? FREE_BESIDE_THE_START : FREE_BESIDE_THE_START_OF_A_LARGE_FLOOR;
        int missing = Math.max(0, wanted - free) + (areas >= FEWEST_WITH_A_GATE ? Math.max(0, 1 - gated) : 0);
        return missing <= Math.max(0, ordinary - 2 - links.size());
    }
}
