package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface Payload {
    List<Double> figures();

    record Blast(double fuseSeconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }

    record Burn(double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }
    }

    record Smoke(double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }
    }

    record Mine(double trigger, double armSeconds, double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(trigger, armSeconds, seconds);
        }
    }

    record Implode(double fuseSeconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }
}
