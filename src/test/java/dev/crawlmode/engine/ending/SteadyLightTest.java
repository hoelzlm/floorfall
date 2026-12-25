package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SteadyLightTest {
    private static final int A_SECOND = 20;
    private static final double SEEN = 0.05;
    private static final double SOFT = 0.09;

    private record Light(String name, ToDoubleFunction<Show> of) {
        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Light> lights() {
        return Stream.of(new Light("sky", show -> Quake.skyLight(show, false)), new Light("lamps", show -> Quake.lampLight(show, 0, false)),
                new Light("both", show -> Quake.skyLight(show, false) + Quake.lampLight(show, 0, false)));
    }

    private static List<List<Show>> wholeShows() {
        List<Show> floor = new ArrayList<>(run(Scene.CRUMBLING, Endings.CRUMBLING_TICKS));
        floor.addAll(run(Scene.FALL, Endings.FALL_TICKS));
        return List.of(run(Scene.UPHEAVAL, Endings.UPHEAVAL_TICKS), run(Scene.UPHEAVAL, Endings.SHORT_UPHEAVAL_TICKS), floor);
    }

    private static List<Show> run(Scene scene, long lasts) {
        return LongStream.rangeClosed(0, lasts).mapToObj(passed -> new Show(scene, 1, lasts - passed, lasts)).toList();
    }

    private static List<Integer> turns(double[] light) {
        List<Integer> turns = new ArrayList<>();
        double low = light[0];
        double high = light[0];
        int way = 0;
        for (int tick = 0; tick < light.length; tick++) {
            low = Math.min(low, light[tick]);
            high = Math.max(high, light[tick]);
            if (way >= 0 && light[tick] <= high - SEEN || way <= 0 && light[tick] >= low + SEEN) {
                way = light[tick] <= high - SEEN && way >= 0 ? -1 : 1;
                turns.add(tick);
                low = light[tick];
                high = light[tick];
            }
        }
        return turns;
    }

    @ParameterizedTest
    @MethodSource("lights")
    void noSecondHoldsMoreThanTwoFlashes(Light light) {
        for (List<Show> show : wholeShows()) {
            List<Integer> turns = turns(show.stream().mapToDouble(light.of()).toArray());
            for (int first : turns) {
                long within = turns.stream().filter(turn -> turn >= first && turn < first + A_SECOND).count();
                assertTrue(within <= 4, show.getFirst() + ": " + within + " changes of light in the second from tick " + first);
            }
        }
    }

    @ParameterizedTest
    @MethodSource("lights")
    void theLightChangesSoftly(Light light) {
        for (List<Show> show : wholeShows()) {
            for (int tick = 1; tick < show.size(); tick++) {
                double step = Math.abs(light.of().applyAsDouble(show.get(tick)) - light.of().applyAsDouble(show.get(tick - 1)));
                assertTrue(step <= SOFT, show.get(tick) + " jumps by " + step);
            }
        }
    }

    @Test
    void withFlashesHiddenTheLightOnlyEverGrowsDarker() {
        for (List<Show> show : wholeShows()) {
            for (int tick = 1; tick < show.size(); tick++) {
                assertTrue(Quake.skyLight(show.get(tick), true) <= Quake.skyLight(show.get(tick - 1), true) + 1e-9);
                assertTrue(Quake.lampLight(show.get(tick), 0, true) <= Quake.lampLight(show.get(tick - 1), 0, true) + 1e-9);
            }
        }
    }
}
