package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.space.Vector;
import java.util.List;

public sealed interface Charm {
    List<Double> figures();

    record Mitt(double every) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(every);
        }
    }

    record Magnet(double reach, double speed) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(reach);
        }
    }

    record Mirror(double softer, double reach) implements Charm {
        private static final double BEHIND_COSINE = -0.2;

        public boolean isBehind(Vector look, Vector towards) {
            double lengths = Math.hypot(look.x(), look.z()) * Math.hypot(towards.x(), towards.z());
            return lengths > 0 && (look.x() * towards.x() + look.z() * towards.z()) / lengths < BEHIND_COSINE;
        }

        public double taken(double damage) {
            return damage * (1 - softer / 100);
        }

        @Override
        public List<Double> figures() {
            return List.of(softer, reach);
        }
    }

    record Squeak(double reach, double every) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(reach, every);
        }
    }

    record Warranty(double every) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(every);
        }
    }

    record Overtime(double seconds) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }
    }

    record Insurance(double share, int coins) implements Charm {
        public record Claim(int coins, double damage) {}

        public Claim settle(double damage, int coinsHeld) {
            double covered = Math.min(damage * share / 100, (double) coinsHeld / coins);
            return new Claim((int) Math.ceil(covered * coins), damage - covered);
        }

        @Override
        public List<Double> figures() {
            return List.of(share, (double) coins);
        }
    }

    record Pouch(double power, double every, double reach) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(power, every);
        }
    }

    record Peels(double every, double seconds, int most, double slip) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(every, seconds, (double) most, slip);
        }
    }

    record Straw(double times, double reach) implements Charm {
        @Override
        public List<Double> figures() {
            return List.of(times, reach);
        }
    }

    record Record(double each, double most) implements Charm {
        public double times(int killsUnhurt) {
            return 1 + Math.min(most, each * killsUnhurt) / 100;
        }

        @Override
        public List<Double> figures() {
            return List.of(each, most);
        }
    }

    record Spring(double power, double most, double lift, double every) implements Charm {
        public static final double SHORTEST_FALL = 0.8;

        public double stomp(double fallen) {
            return Math.min(most, power + fallen);
        }

        @Override
        public List<Double> figures() {
            return List.of(power, most, every);
        }
    }
}
