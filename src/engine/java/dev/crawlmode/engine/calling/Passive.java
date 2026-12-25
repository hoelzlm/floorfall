package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.Clock;

public sealed interface Passive {
    double BOSS_SHARE = 0.25;

    sealed interface RewardsKills extends Passive {}

    sealed interface WorksInTheWorld extends Passive {}

    record Cannonball(double throwSpeed, double lift, double power, double radius, double most, int skips)
            implements WorksInTheWorld {
        private static final double SHORTEST_FALL = 1.5;
        public static final double PUSH = 0.8;

        public double slam(double blocksFallen) {
            return blocksFallen < SHORTEST_FALL ? 0 : Math.min(most, power * blocksFallen);
        }
    }

    record ChainBurst(double share, double least, double most, double radius, double fuse, double pull)
            implements WorksInTheWorld {
        public double burst(double maxHealth) {
            return Math.clamp(share * maxHealth, least, most);
        }

        public int fuseTicks() {
            return Clock.ticks(fuse);
        }
    }

    record Encore(int mana, double cools, double after) implements RewardsKills {}

    record Combo(double power, int every, double seconds, double finish, double sweep) implements WorksInTheWorld {
        public static final double PUSH = 1.5;
    }

    record Unseen(double notice, double sneaking, double surprise, double forget) implements WorksInTheWorld {
        public double noticedWithin(boolean isSneaking) {
            return isSneaking ? sneaking : notice;
        }
    }

    record Pack(double power, double seconds, int most) implements RewardsKills {
        public int ticks() {
            return Clock.ticks(seconds);
        }
    }

    record Defiance(double below, double share, double rage) implements WorksInTheWorld {
        public double healed(double healthShare, double damageDealt) {
            return healthShare > below ? 0 : share * damageDealt;
        }

        public double times(double healthShare) {
            return healthShare > below ? 1 : 1 + rage;
        }
    }

    record Ricochet(int jumps, double range, double keeps, boolean biggest) implements WorksInTheWorld {}

    record Showtime(int kills, double within, double radius, double seconds, double bosses, boolean spellbound)
            implements RewardsKills {
        public int ticks() {
            return Clock.ticks(seconds);
        }
    }

    record Belch(double power, double radius, double heal, int hiccups, double reach) implements WorksInTheWorld {
        public static final double PUSH = 1.2;
        private static final int ALMOST_FULL = 19;

        public int appetite(int food) {
            return Math.min(food, ALMOST_FULL);
        }
    }

    record Wildfire(double burn, double every, double radius, boolean panic, double flash, double reach)
            implements WorksInTheWorld {
        public double flashed(int fireTicks) {
            return flash * Math.min(burn, (double) fireTicks / Clock.TICKS_PER_SECOND);
        }
    }

    record Swoop(double times, double bounce, double stack, double pin) implements WorksInTheWorld {
        private static final int MOST_IN_A_ROW = 4;

        public double times(int blowsBefore) {
            return times + stack * Math.min(MOST_IN_A_ROW - 1, blowsBefore);
        }
    }

    record Bulwark(double most, double reach, double beckon, double reply) implements WorksInTheWorld {
        public double saved(double before, double stopped) {
            return Math.min(most, before + stopped);
        }
    }

    record Hire(double below, int coins, double seconds, int most, boolean promoted) implements WorksInTheWorld {
        public boolean isDesperate(double healthShare) {
            return healthShare <= below;
        }
    }

    record Crowd(double every, int fans, int most, double power, double reach, double sticky, double pile)
            implements WorksInTheWorld {
        public int things(long viewers) {
            return (int) Math.min(most, 1 + viewers / fans);
        }
    }

    record Costume(double seconds, double rest, boolean everyone, boolean stays) implements WorksInTheWorld {}

    record Variety(double each, int most, double seconds, boolean quick, int finale) implements WorksInTheWorld {
        public double times(int changes) {
            return 1 + each * Math.min(most, changes);
        }

        public boolean isFinale(int changes) {
            return finale > 0 && changes >= finale - 1;
        }
    }

    record Parcel(double power, double radius, double seconds, int most, double lure, double sticky)
            implements WorksInTheWorld {}

    record Sidestep(double every, double each, boolean behind, boolean partner) implements WorksInTheWorld {
        public int ticks(int emptySlots) {
            return Clock.ticks(every - each * emptySlots);
        }
    }

    record Bottles(int count, double power, double stun, double shards, double flies) implements WorksInTheWorld {}

    record Tether(double length, double seconds, double power, int most, boolean yank) implements WorksInTheWorld {}

    record Bond(double share, double fury, double seconds, double reach, double echo) implements WorksInTheWorld {}

    record Lecture(double after, double reach, double seconds, double rude, boolean around) implements WorksInTheWorld {}

    record Donor(double per, double least, double stronger, double over, double forgives) implements WorksInTheWorld {}

    record Scenery(double every, double power, double radius, int pieces, double pin) implements WorksInTheWorld {}

    record Frost(double seconds, double shatter, double radius, boolean spreads, boolean lasts) implements WorksInTheWorld {}

    record Toss(double times, double speed, double every, int through, double pin) implements WorksInTheWorld {}

    record Grudge(double times, double heals, double seconds, int most, double softer) implements WorksInTheWorld {}

    record Gather(double radius, double pull, double every, double hold, double outward) implements WorksInTheWorld {}

    record Mop(double seconds, double slip, double bleach, double glide) implements WorksInTheWorld {}
}
