package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface LastingAbility extends WeaponAbility {
    record Mark(double power, double reach, double seconds) implements LastingAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }
    }

    record Settle(double power, double reach, double marked) implements LastingAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, marked);
        }
    }

    record Perform(double power, double reach, double heal) implements LastingAbility {
        public static final Shove SHOVE = new Shove(1.1, 0.35);
        private static final double HEAVY_BLOW = 2.5;
        private static final double LEADING_BLOW = 2;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, heal);
        }

        public double heavy() {
            return power * HEAVY_BLOW;
        }

        public double leading() {
            return power * LEADING_BLOW;
        }
    }

    record Vanish(double power, double seconds) implements LastingAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, seconds);
        }
    }

    record Bind(double reach, double seconds, double share, int most) implements LastingAbility {
        public static final int FEWEST = 2;
        public static final double LENGTH = 24;

        @Override
        public List<Double> figures() {
            return List.of(reach, seconds, share, (double) most);
        }

        public double passedOn(double damage) {
            return damage * share / 100;
        }
    }

    record Postpone(double seconds, double share, double forgives) implements LastingAbility {
        private static final double LAST_HEALTH = 1;

        @Override
        public List<Double> figures() {
            return List.of(seconds, share, forgives);
        }

        public double bill(double owed, int kills, double health) {
            return Math.max(0, Math.min(owed * share / 100 - kills * forgives, health - LAST_HEALTH));
        }
    }
}
