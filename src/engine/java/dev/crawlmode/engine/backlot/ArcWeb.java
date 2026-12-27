package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public record ArcWeb(List<Rod> rods, double halfWidth) {
    public static final double RING = 5.8;
    private static final double APART = 2.5;

    public record Rod(double x, double z) {}

    public record Spot(double x, double z) {}

    public ArcWeb {
        if (rods.size() < 3 || halfWidth <= 0) {
            throw new IllegalArgumentException("a web needs three rods and arcs of some width");
        }
        rods = List.copyOf(rods);
    }

    public static ArcWeb raise(Lair lair, int count, double halfWidth, double turn) {
        return new ArcWeb(IntStream.range(0, count)
                .mapToDouble(rod -> turn + rod * 2 * Math.PI / count)
                .mapToObj(angle -> new Rod(lair.centreX() + Math.cos(angle) * RING, lair.centreZ() + Math.sin(angle) * RING))
                .toList(), halfWidth);
    }

    public List<Lane> arcs() {
        List<Lane> arcs = new ArrayList<>();
        for (int from = 0; from < rods.size(); from++) {
            for (int to = from + 1; to < rods.size(); to++) {
                Rod one = rods.get(from);
                Rod other = rods.get(to);
                arcs.add(Lane.towards(one.x(), one.z(), other.x(), other.z(), Math.hypot(other.x() - one.x(), other.z() - one.z()), halfWidth));
            }
        }
        return arcs;
    }

    public boolean strikes(double x, double z, double reach) {
        return arcs().stream().anyMatch(arc -> arc.covers(x, z, reach));
    }

    public List<Spot> meshes(List<Spot> open, double x, double z, double reach, int count) {
        List<Spot> safe = open.stream().filter(spot -> !strikes(spot.x(), spot.z(), reach))
                .sorted(Comparator.comparingDouble(spot -> Math.hypot(spot.x() - x, spot.z() - z)))
                .toList();
        List<Spot> chosen = new ArrayList<>();
        for (Spot spot : safe) {
            if (chosen.size() < count && chosen.stream().allMatch(other -> Math.hypot(other.x() - spot.x(), other.z() - spot.z()) >= APART)) {
                chosen.add(spot);
            }
        }
        return chosen;
    }
}
