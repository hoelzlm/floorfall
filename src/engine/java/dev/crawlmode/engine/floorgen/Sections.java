package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

record Sections(List<CellPos> centres, List<Link> links) {
    static final int LATTICE = 7;
    private static final int FREE_BESIDE_THE_START = 2;
    private static final int FEWEST_WITH_A_GATE = 4;

    record Link(int parent, Side side) {}

    static Sections grow(int areas, Random rnd) {
        List<CellPos> centres = new ArrayList<>(List.of(new CellPos(0, 0)));
        List<Link> links = new ArrayList<>();
        while (centres.size() < areas) {
            Link link = new Link(rnd.nextInt(centres.size()), Side.values()[rnd.nextInt(4)]);
            CellPos from = centres.get(link.parent());
            CellPos centre = new CellPos(from.x() + link.side().dx * LATTICE, from.z() + link.side().dz * LATTICE);
            if (!centres.contains(centre) && leavesEnough(links, link, areas)) {
                centres.add(centre);
                links.add(link);
            }
        }
        return new Sections(List.copyOf(centres), List.copyOf(links));
    }

    private static boolean leavesEnough(List<Link> links, Link next, int areas) {
        int free = (int) links.stream().filter(link -> link.parent() == 0).count() + (next.parent() == 0 ? 1 : 0);
        int gated = links.size() + 1 - free;
        int missing = Math.max(0, FREE_BESIDE_THE_START - free) + (areas >= FEWEST_WITH_A_GATE ? Math.max(0, 1 - gated) : 0);
        return missing <= Math.max(0, areas - 2 - links.size());
    }
}
