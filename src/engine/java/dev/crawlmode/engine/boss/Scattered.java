package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;

public final class Scattered {
    private Scattered() {}

    public static List<StandingRoom.Spot> reachable(Set<StandingRoom.Spot> open, StandingRoom.Spot from) {
        Optional<StandingRoom.Spot> start = open.stream().min(Comparator
                .comparingDouble((StandingRoom.Spot spot) -> Math.hypot(spot.x() - from.x(), spot.z() - from.z()))
                .thenComparingInt(StandingRoom.Spot::x).thenComparingInt(StandingRoom.Spot::z));
        Set<StandingRoom.Spot> found = new LinkedHashSet<>();
        Deque<StandingRoom.Spot> edge = new ArrayDeque<>(start.stream().toList());
        while (!edge.isEmpty()) {
            StandingRoom.Spot spot = edge.poll();
            if (open.contains(spot) && found.add(spot)) {
                edge.add(new StandingRoom.Spot(spot.x() + 1, spot.z()));
                edge.add(new StandingRoom.Spot(spot.x() - 1, spot.z()));
                edge.add(new StandingRoom.Spot(spot.x(), spot.z() + 1));
                edge.add(new StandingRoom.Spot(spot.x(), spot.z() - 1));
            }
        }
        return List.copyOf(found);
    }

    public static List<StandingRoom.Spot> over(List<StandingRoom.Spot> open, int count, double apart, IntUnaryOperator random) {
        List<StandingRoom.Spot> left = new ArrayList<>(open);
        List<StandingRoom.Spot> chosen = new ArrayList<>();
        while (chosen.size() < count && !left.isEmpty()) {
            StandingRoom.Spot next = left.remove(random.applyAsInt(left.size()));
            if (chosen.stream().allMatch(spot -> Math.hypot(spot.x() - next.x(), spot.z() - next.z()) >= apart)) {
                chosen.add(next);
            }
        }
        return chosen;
    }
}
