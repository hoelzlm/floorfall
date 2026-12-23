package dev.crawlmode.engine.arms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public final class Aim {
    private static final double CONE_COSINE = Math.cos(Math.toRadians(35));

    private Aim() {}

    public static List<Integer> chain(List<Point> targets, int first, double jump, int most) {
        List<Integer> path = new ArrayList<>(List.of(first));
        while (path.size() < most) {
            Point from = targets.get(path.getLast());
            Optional<Integer> next = IntStream.range(0, targets.size()).boxed()
                    .filter(i -> !path.contains(i) && targets.get(i).distanceTo(from) <= jump)
                    .min(Comparator.comparingDouble(i -> targets.get(i).distanceTo(from)));
            if (next.isEmpty()) {
                break;
            }
            path.add(next.get());
        }
        return List.copyOf(path);
    }

    public static boolean inCone(Point eye, Point look, Point target, double reach) {
        Point towards = target.minus(eye);
        double distance = towards.length();
        return distance <= reach && towards.dot(look) >= CONE_COSINE * distance * look.length();
    }
}
