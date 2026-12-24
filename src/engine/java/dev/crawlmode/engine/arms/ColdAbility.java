package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.cold.Snowball;
import java.util.List;

public sealed interface ColdAbility extends WeaponAbility {
    record Mince(double power, double reach, double last) implements ColdAbility {
        public static final int CHOPS = 3;
        public static final int TICKS_BETWEEN = 7;
        public static final double HALF_WIDTH = 1.6;
        public static final Shove SHOVE = new Shove(0.5, 0.35);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, last);
        }

        public double damage(int chop) {
            return isLast(chop) ? last : power;
        }

        public boolean isLast(int chop) {
            return chop == CHOPS - 1;
        }

        public boolean falls(int chop, double ahead, double aside) {
            double row = reach / CHOPS;
            return Math.abs(aside) <= HALF_WIDTH && ahead > chop * row && ahead <= (chop + 1) * row;
        }
    }

    record RollUp(double power, double reach, double grows) implements ColdAbility {
        public static final double SPEED = 0.55;
        public static final double FULL_RADIUS = 1.3;
        public static final Shove SHOVE = new Shove(0.8, 0.3);

        @Override
        public List<Double> figures() {
            return List.of(power, reach, grows);
        }

        public double damage(double rolled) {
            return power + grows * Math.min(rolled, reach);
        }

        public Snowball ball() {
            return new Snowball(reach, FULL_RADIUS);
        }
    }

    record DropOff(double power, double reach, double radius, double stun) implements ColdAbility {
        public static final int FALLS_FOR = 18;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, radius, stun);
        }
    }
}
