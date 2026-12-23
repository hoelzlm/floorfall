package dev.crawlmode.engine.arms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public final class Aim {
    private static final double CONE_COSINE = Math.cos(Math.toRadians(35));
    private static final double SIGHT_COSINE = Math.cos(Math.toRadians(12));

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
        return eye.distanceTo(target) <= reach && cosine(eye, look, target) >= CONE_COSINE;
    }

    public static OptionalInt sighted(Point eye, Point look, List<Point> targets, double reach) {
        return IntStream.range(0, targets.size())
                .filter(i -> eye.distanceTo(targets.get(i)) <= reach && cosine(eye, look, targets.get(i)) >= SIGHT_COSINE)
                .boxed()
                .max(Comparator.comparingDouble(i -> cosine(eye, look, targets.get(i))))
                .map(OptionalInt::of)
                .orElseGet(OptionalInt::empty);
    }

    private static double cosine(Point eye, Point look, Point target) {
        Point towards = target.minus(eye);
        double lengths = towards.length() * look.length();
        return lengths == 0 ? 1 : towards.dot(look) / lengths;
    }
}
