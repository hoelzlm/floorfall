package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.space.Vector;
import java.util.List;

public sealed interface Payload {
    List<Double> figures();

    default boolean throwsBack() {
        return true;
    }

    record Blast(double fuseSeconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }

    record Burn(double seconds) implements Payload {
        public static final int ABLAZE_SECONDS = 3;

        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }
    }

    record Smoke(double seconds) implements Payload {
        public static final double BLIND_SECONDS = 1.5;

        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }
    }

    record Mine(double trigger, double armSeconds, double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(trigger, armSeconds, seconds);
        }
    }

    record Implode(double fuseSeconds) implements Payload {
        public static final double PULL_SPEED = 0.28;
        private static final double PULL_SECONDS = 0.75;

        public boolean pullsAt(int tick) {
            return tick >= Clock.ticks(fuseSeconds) - Clock.ticks(PULL_SECONDS);
        }

        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }

    record Cling(double fuseSeconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds);
        }
    }

    record Roll(double speed, double seconds, double ram) implements Payload {
        public static final Shove ASIDE = new Shove(0.5, 0.25);

        @Override
        public List<Double> figures() {
            return List.of(speed, seconds, ram);
        }
    }

    record Cluster(double fuseSeconds, int pieces) implements Payload {
        private static final double SPEED = 0.2;
        private static final double LIFT = 0.32;
        private static final double FIRST_FUSE = 0.8;
        private static final double NEXT_FUSE = 0.15;

        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds, (double) pieces);
        }

        public Vector flight(int piece) {
            double angle = 2 * Math.PI * piece / pieces;
            return new Vector(SPEED * Math.cos(angle), LIFT, SPEED * Math.sin(angle));
        }

        public Payload.Blast piece(int piece) {
            return new Payload.Blast(FIRST_FUSE + NEXT_FUSE * piece);
        }
    }

    record Cue(double seconds, int most) implements Payload {
        private static final double ARM_SECONDS = 0.5;

        @Override
        public List<Double> figures() {
            return List.of(seconds, (double) most);
        }

        public boolean isArmed(int ticksLying) {
            return ticksLying >= Clock.ticks(ARM_SECONDS);
        }
    }

    record Flash(double fuseSeconds, double seconds) implements Payload {
        private static final double SEEN_WITHIN_DEGREES = 60;

        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds, seconds);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }

        public boolean blinds(Vector eye, Vector look, Vector flash) {
            return Aim.sees(eye, look, flash, SEEN_WITHIN_DEGREES);
        }
    }

    record Heal(double each, double most) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(each, most);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }

        public double given(int monstersHurt) {
            return Math.min(most, each * monstersHurt);
        }
    }

    record Disarm(double seconds, double share, double boss) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(seconds, share, boss);
        }

        @Override
        public boolean throwsBack() {
            return false;
        }

        public double blow(double damage, boolean byABoss) {
            return damage * (1 - (byABoss ? boss : share) / 100);
        }
    }

    record Tips(double fuseSeconds, int times) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(fuseSeconds, (double) times);
        }
    }

    record Gas(double seconds) implements Payload {
        @Override
        public List<Double> figures() {
            return List.of(seconds);
        }
    }

    record Runner(double speed, double reach, double seconds) implements Payload {
        public static final double TOUCH = 0.9;
        public static final double HOP = 0.42;

        @Override
        public List<Double> figures() {
            return List.of(speed, reach, seconds);
        }
    }
}
