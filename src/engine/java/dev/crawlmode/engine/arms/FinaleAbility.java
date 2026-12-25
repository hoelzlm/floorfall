package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface FinaleAbility extends WeaponAbility {
    record Medley(double power, double reach, double near, double last) implements FinaleAbility {
        public static final int NUMBERS = 3;
        public static final int TICKS_BETWEEN = 12;
        public static final Shove BOW = new Shove(0.2, 0.7);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, near, last);
        }

        public double damage(int number) {
            return isLast(number) ? last : power;
        }

        public boolean isLast(int number) {
            return number == NUMBERS - 1;
        }

        public boolean strikes(int number, double away) {
            return away <= reach && (isLast(number) || (number == 0) == (away <= near));
        }
    }

    record Dance(double power, double reach, double seconds, double rise) implements FinaleAbility {
        public static final int BEAT = 10;
        public static final Shove SHOVE = new Shove(0.35, 0.2);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds, rise);
        }

        public double damage(int beatsThatHit) {
            return power + rise * beatsThatHit;
        }
    }

    record Trail(double power, double reach, double radius) implements FinaleAbility {
        public static final double SPEED = 0.6;
        public static final Shove SHOVE = new Shove(0.9, 0.45);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, radius);
        }

        public int burnsFor(double way) {
            return (int) Math.ceil(way / SPEED);
        }
    }
}
