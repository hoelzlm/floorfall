package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface GardenAbility extends WeaponAbility {
    record Rally(double power, double reach, double grows, double seconds) implements GardenAbility {
        public static final double MARGIN = 0.7;
        private static final double LONGEST = 24;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, grows, seconds);
        }

        public double length(List<Double> distances) {
            double length = reach;
            for (double distance : distances.stream().sorted().toList()) {
                if (distance > length) {
                    break;
                }
                length = Math.min(length + grows, LONGEST);
            }
            return length;
        }

        public double longest() {
            return LONGEST;
        }
    }

    record Jar(double power, double reach, double seconds, double shards) implements GardenAbility {
        public static final int SLOWNESS_LEVEL = 10;
        public static final int WEAKNESS_LEVEL = 10;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds, shards);
        }
    }
}
