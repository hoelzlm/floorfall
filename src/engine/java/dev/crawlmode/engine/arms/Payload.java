package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import java.util.List;

public sealed interface Payload {
    List<Double> figures();

    default boolean throwsBack() {
        return true;
    }

    record Blast(double fuseSeconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }

    record Burn(double seconds) implements Payload {
        public static final int ABLAZE_SECONDS = 3;

        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }
    }

    record Smoke(double seconds) implements Payload {
        public static final double BLIND_SECONDS = 1.5;

        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }
    }

    record Mine(double trigger, double armSeconds, double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(trigger, armSeconds, seconds);
        }
    }

    record Implode(double fuseSeconds) implements Payload {
        public static final double PULL_SPEED = 0.28;
        private static final double PULL_SECONDS = 0.75;

        public boolean pullsAt(int tick) {
            return tick >= Clock.ticks(fuseSeconds) - Clock.ticks(PULL_SECONDS);
        }

        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }
}
