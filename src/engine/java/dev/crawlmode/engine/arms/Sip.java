package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface Sip {
    List<Double> figures();

    sealed interface Lasting extends Sip {
        double seconds();

        default double secondsWithAftermath() {
            return seconds();
        }
    }

    record Health(double percent) implements Sip {
        @Override
        public List<Double> figures() {
            return List.of(percent);
        }
    }

    record Mana(double percent) implements Sip {
        @Override
        public List<Double> figures() {
            return List.of(percent);
        }
    }

    record Courage(double seconds, double each, double most, double reach) implements Lasting {
        public double times(int monstersNearby) {
            return 1 + Math.min(most, each * monstersNearby) / 100;
        }

        @Override
        public List<Double> figures() {
            return List.of(seconds, each, most, reach);
        }
    }

    record Shrink(double seconds, double size, double faster) implements Lasting {
        @Override
        public List<Double> figures() {
            return List.of(seconds, size, faster);
        }
    }

    record Breath(double seconds, double power, double reach, double every) implements Lasting {
        @Override
        public List<Double> figures() {
            return List.of(seconds, power, reach, every);
        }
    }

    record Statue(double seconds, double softer) implements Lasting {
        public double taken(double damage) {
            return damage * (1 - softer / 100);
        }

        @Override
        public List<Double> figures() {
            return List.of(seconds, softer);
        }
    }

    record Rush(double seconds, double swings, double steps, double crash) implements Lasting {
        @Override
        public double secondsWithAftermath() {
            return seconds + crash;
        }

        @Override
        public List<Double> figures() {
            return List.of(seconds, swings, steps, crash);
        }
    }

    record Climb(double seconds, double speed) implements Lasting {
        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }
    }

    static double restored(double percent, double current, double most) {
        return Math.max(0, Math.min(most * percent / 100, most - current));
    }
}
