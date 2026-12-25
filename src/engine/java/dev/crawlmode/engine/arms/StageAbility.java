package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface StageAbility extends WeaponAbility {
    record Replay(double reach, double seconds, double share) implements StageAbility {
        private static final double WHOLE = 100;

        @Override
        public List<Double> figures() {
            return List.of(reach, seconds, share);
        }

        public double again(double dealt) {
            return dealt * share / WHOLE;
        }
    }

    record Front(double power, double reach, double seconds) implements StageAbility {
        public static final double FALLS_FOR = 0.6;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }

        public double halfWidth() {
            return reach;
        }
    }
}
