package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import java.util.List;

public sealed interface TrickAbility extends WeaponAbility {
    record Bowl(double power, double reach, double pins) implements TrickAbility {
        public static final Shove SHOVE = new Shove(1.8, 0.3);
        public static final Shove PIN_SHOVE = new Shove(0.6, 0.35);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, pins);
        }
    }

    record Verdict(double power, double reach, double below) implements TrickAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, below);
        }

        public boolean isFinal(double healthShare, boolean boss) {
            return !boss && healthShare <= below / 100;
        }
    }

    record Hush(double power, double reach, double seconds) implements TrickAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }
    }

    record Updraft(double power, double reach, double seconds) implements TrickAbility {
        public static final double LIFT = 0.95;
        public static final Shove SHOVE = new Shove(0.9, 0.2);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }
    }

    record Swap(double power, double reach) implements TrickAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Dispatch(double power, double reach) implements TrickAbility {
        public static final double HALF_WIDTH = 1.4;
        public static final Shove SHOVE = new Shove(1.3, 0.35);

        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Engulf(double power, double reach, double width, double seconds) implements TrickAbility {
        public static final int SLOWNESS_LEVEL = 5;
        private static final double PULL_PER_BLOCK = 0.2;
        private static final double LIFT = 0.25;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, width, seconds);
        }

        public Shove pull(double distance) {
            return new Shove(Math.min(distance, width) * PULL_PER_BLOCK, LIFT);
        }
    }

    record Recoil(double power, double reach, double kick) implements TrickAbility {
        public static final double LIFT = 0.35;
        public static final Shove SHOVE = new Shove(0.7, 0.2);
        private static final double SHARE_LOST_AT_THE_END = 0.75;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, damageAt(reach));
        }

        public double damageAt(double distance) {
            return power * (1 - SHARE_LOST_AT_THE_END * Math.clamp(distance / reach, 0, 1));
        }
    }

    record Chord(double power, double reach, double beat, double slack) implements TrickAbility {
        public static final int WRONG = 0;
        public static final int NOTES = 3;
        public static final Shove SHOVE = new Shove(0.9, 0.45);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, beat);
        }

        public int note(int before, long ticksSince) {
            if (before == WRONG || endsWith(before) || ticksSince > Clock.ticks(beat + slack)) {
                return 1;
            }
            return ticksSince < Clock.ticks(beat - slack) ? WRONG : before + 1;
        }

        public boolean endsWith(int note) {
            return note == WRONG || note == NOTES;
        }

        public double damage(int note) {
            return power * note / NOTES;
        }

        public double radius(int note) {
            return reach * note / NOTES;
        }
    }
}
