package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.Clock;

public sealed interface Passive {
    record Cannonball(double throwSpeed, double power, double radius, double most) implements Passive {
        private static final double SHORTEST_FALL = 1.5;
        public static final double LIFT = 0.85;
        public static final double PUSH = 0.8;

        public double slam(double blocksFallen) {
            return blocksFallen < SHORTEST_FALL ? 0 : Math.min(most, power * blocksFallen);
        }
    }

    record ChainBurst(double share, double least, double most, double radius) implements Passive {
        public static final int FUSE_TICKS = 12;

        public double burst(double maxHealth) {
            return Math.clamp(share * maxHealth, least, most);
        }
    }

    record Encore(int mana) implements Passive {}

    record Combo(double power, int every, double seconds, double finish) implements Passive {
        public static final double PUSH = 1.5;
    }

    record Unseen(double notice, double sneaking, double surprise) implements Passive {
        public double noticedWithin(boolean isSneaking) {
            return isSneaking ? sneaking : notice;
        }
    }

    record Pack(double power, double seconds, int most) implements Passive {
        public int ticks() {
            return Clock.ticks(seconds);
        }
    }

    record Defiance(double below, double share) implements Passive {
        public double healed(double healthShare, double damageDealt) {
            return healthShare > below ? 0 : share * damageDealt;
        }
    }

    record Ricochet(int jumps, double range, double keeps) implements Passive {}

    record Showtime(int kills, double within, double radius, double seconds, double bosses)
            implements Passive {
        public int ticks() {
            return Clock.ticks(seconds);
        }
    }

    record Belch(double power, double radius, double heal) implements Passive {
        public static final double PUSH = 1.2;
        private static final int ALMOST_FULL = 19;

        public int appetite(int food) {
            return Math.min(food, ALMOST_FULL);
        }
    }
}
