package dev.crawlmode.engine.marble;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public record PrivateView(List<Lane> beams, int windup, int active) {
    private static final int WALL = 1;
    private static final int TRIES = 40;

    public PrivateView {
        beams = List.copyOf(beams);
    }

    public static PrivateView of(Ability ability, Lair lair, double targetX, double targetZ, IntUnaryOperator random) {
        List<Lane> beams = new ArrayList<>();
        double half = ability.radius();
        boolean alongX = random.applyAsInt(2) == 0;
        for (int frame = 0; frame < ability.specials().count(); frame++) {
            boolean runsAlongX = alongX ^ frame % 2 == 1;
            int low = (runsAlongX ? lair.minZ() : lair.minX()) + WALL;
            int high = (runsAlongX ? lair.maxZ() : lair.maxX()) - WALL;
            double across = frame == 0 ? clamp(runsAlongX ? targetZ : targetX, low + half, high - half)
                    : apart(beams, runsAlongX, low + half, high - half, half, random);
            beams.add(beam(lair, runsAlongX, random.applyAsInt(2) == 0, across, half));
        }
        return new PrivateView(beams, ability.windup(), ability.active());
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    private static double apart(List<Lane> beams, boolean alongX, double low, double high, double half, IntUnaryOperator random) {
        double best = low;
        double farthest = -1;
        for (int attempt = 0; attempt < TRIES; attempt++) {
            double across = low + random.applyAsInt((int) (high - low) + 1);
            double nearest = beams.stream().filter(beam -> (beam.towardsZ() == 0) == alongX)
                    .mapToDouble(beam -> Math.abs((alongX ? beam.z() : beam.x()) - across)).min().orElse(high - low);
            if (nearest >= half * 2) {
                return across;
            }
            if (nearest > farthest) {
                farthest = nearest;
                best = across;
            }
        }
        return best;
    }

    private static Lane beam(Lair lair, boolean alongX, boolean back, double across, double half) {
        double from = (alongX ? back ? lair.maxX() - WALL : lair.minX() + WALL : back ? lair.maxZ() - WALL : lair.minZ() + WALL);
        double length = (alongX ? lair.maxX() - lair.minX() : lair.maxZ() - lair.minZ()) - 2 * WALL;
        int way = back ? -1 : 1;
        return new Lane(alongX ? from : across, alongX ? across : from, alongX ? way : 0, alongX ? 0 : way, length, half);
    }

    public int shownAt(int frame) {
        return frame * windup / (beams.size() + 1);
    }

    public int firesAt(int frame) {
        return windup + frame * active / beams.size();
    }
}
