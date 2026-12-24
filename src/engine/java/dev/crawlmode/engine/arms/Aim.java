package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.space.Vector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public final class Aim {
    private static final double CONE_COSINE = Math.cos(Math.toRadians(35));

    private Aim() {}

    public static List<Integer> chain(List<Vector> targets, int first, double jump, int most) {
        List<Integer> path = new ArrayList<>(List.of(first));
        while (path.size() < most) {
            Vector from = targets.get(path.getLast());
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

    public static boolean inCone(Vector eye, Vector look, Vector target, double reach) {
        return eye.distanceTo(target) <= reach && cosine(eye, look, target) >= CONE_COSINE;
    }

    public static OptionalInt sighted(Vector eye, Vector look, List<Vector> targets, double reach, double degrees) {
        double cone = Math.cos(Math.toRadians(degrees));
        return IntStream.range(0, targets.size())
                .filter(i -> eye.distanceTo(targets.get(i)) <= reach && cosine(eye, look, targets.get(i)) >= cone)
                .boxed()
                .max(Comparator.comparingDouble(i -> cosine(eye, look, targets.get(i))))
                .map(OptionalInt::of)
                .orElseGet(OptionalInt::empty);
    }

    public static boolean sees(Vector eye, Vector look, Vector target, double degrees) {
        return cosine(eye, look, target) >= Math.cos(Math.toRadians(degrees));
    }

    private static double cosine(Vector eye, Vector look, Vector target) {
        Vector towards = target.minus(eye);
        double lengths = towards.length() * look.length();
        return lengths == 0 ? 1 : towards.dot(look) / lengths;
    }
}
