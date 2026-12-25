package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import java.util.List;

public sealed interface HeldAbility extends WeaponAbility {
    double seconds();

    default boolean alwaysCoolsDown() {
        return true;
    }

    default double walkingSpeed() {
        return 0.6;
    }

    default int holdTicks() {
        return Clock.ticks(seconds());
    }

    record Brace(double power, double reach, double seconds, double length) implements HeldAbility {
        public static final int PAUSE_TICKS = 15;
        public static final Shove SHOVE = new Shove(0.8, 0.25);

        @Override
        public double walkingSpeed() {
            return 0.25;
        }

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds, length);
        }
    }

    record Parry(double power, double seconds, double returns, double most, double stun) implements HeldAbility {
        public static final int SLOWNESS_LEVEL = 6;
        public static final int WEAKNESS_LEVEL = 3;
        private static final int GOOD_PARRY_COOLS_DOWN_FASTER = 2;

        @Override
        public List<Double> figures() {
            return List.of(power, seconds, returns, most, stun);
        }

        public double blow(double damage) {
            return Math.clamp(damage * returns, power, most);
        }

        public int cooldownTicks(int ordinary, boolean parried) {
            return parried ? ordinary / GOOD_PARRY_COOLS_DOWN_FASTER : ordinary;
        }
    }

    record Evict(double power, double reach, double crash) implements HeldAbility {
        public static final Shove SHOVE = new Shove(1.4, 0.3);
        private static final double AS_LONG_AS_WANTED = 3600;

        @Override
        public double seconds() {
            return AS_LONG_AS_WANTED;
        }

        @Override
        public boolean alwaysCoolsDown() {
            return false;
        }

        @Override
        public List<Double> figures() {
            return List.of(power, reach, crash);
        }
    }

    record Beam(double power, double reach, double seconds, double rise) implements HeldAbility {
        public static final int EVERY_TICKS = 10;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds, 100 * rise);
        }

        public double blow(int streak) {
            return power * (1 + rise * streak);
        }
    }

    record YoYo(double power, double reach, double seconds) implements HeldAbility {
        public static final int PAUSE_TICKS = 10;
        public static final double SPEED = 0.9;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }
    }
}
