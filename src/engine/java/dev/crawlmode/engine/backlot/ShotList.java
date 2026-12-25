package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public record ShotList(List<Integer> shots) {
    public static final int TICKS_APART = 24;
    private static final int QUARTERS = 4;
    private static final int ROOM_TO_STAND = 4;

    public static ShotList of(List<Integer> roomInEachQuarter, IntUnaryOperator random) {
        List<Integer> spare = new ArrayList<>();
        for (int quarter = 0; quarter < QUARTERS; quarter++) {
            if (roomInEachQuarter.get(quarter) >= ROOM_TO_STAND) {
                spare.add(quarter);
            }
        }
        List<Integer> left = new ArrayList<>(List.of(0, 1, 2, 3));
        left.remove(spare.isEmpty() ? Integer.valueOf(0) : spare.get(random.applyAsInt(spare.size())));
        List<Integer> shots = new ArrayList<>();
        while (!left.isEmpty()) {
            shots.add(left.remove(random.applyAsInt(left.size())));
        }
        return new ShotList(List.copyOf(shots));
    }

    public static int quarter(Lair lair, double x, double z) {
        return (x >= lair.centreX() ? 1 : 0) + (z >= lair.centreZ() ? 2 : 0);
    }

    public static Lane frame(Lair lair, int quarter) {
        double half = (lair.maxX() - lair.minX()) / 4.0;
        double x = quarter % 2 == 0 ? lair.centreX() - half : lair.centreX() + half;
        double z = quarter < 2 ? lair.centreZ() - 2 * half : lair.centreZ();
        return new Lane(x, z, 0, 1, 2 * half, half);
    }

    public boolean isShown(int shot, int tick, int windup) {
        return tick == shot * (windup / shots.size());
    }

    public int shotAt(int ticksSinceTheFirst) {
        return ticksSinceTheFirst % TICKS_APART == 0 && ticksSinceTheFirst / TICKS_APART < shots.size() ? ticksSinceTheFirst / TICKS_APART : -1;
    }
}
