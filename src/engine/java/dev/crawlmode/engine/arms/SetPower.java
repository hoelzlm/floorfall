package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import java.util.List;

public sealed interface SetPower {
    List<Double> figures();

    record Rescue(double selfBlast, int cooldownSeconds) implements SetPower {
        private static final double SECONDS_PER_MINUTE = 60;

        public double ownBlast(double damage) {
            return damage * selfBlast;
        }

        @Override
        public List<Double> figures() {
            return List.of(100 * (1 - selfBlast), cooldownSeconds / SECONDS_PER_MINUTE);
        }
    }

    record Drums(double blocks, double power, double reach) implements SetPower {
        public boolean isDue(double walked) {
            return walked >= blocks;
        }

        @Override
        public List<Double> figures() {
            return List.of(blocks, power, reach);
        }
    }

    record Couch(double seconds, double softer) implements SetPower {
        public boolean isComfortable(int ticksStill) {
            return ticksStill >= Clock.ticks(seconds);
        }

        public double taken(double damage, int ticksStill) {
            return isComfortable(ticksStill) ? damage * (1 - softer / 100) : damage;
        }

        @Override
        public List<Double> figures() {
            return List.of(seconds, softer);
        }
    }

    record Duet(int mana, double every, double share, double most) implements SetPower {
        public double charged(double charge, double spellDamage) {
            return Math.min(most, charge + spellDamage * share / 100);
        }

        @Override
        public List<Double> figures() {
            return List.of((double) mana, every, share, most);
        }
    }

    record Dive(double below, double power, double reach, int cooldownSeconds) implements SetPower {
        public boolean bursts(double health, double most) {
            return health > 0 && health < most * below / 100;
        }

        @Override
        public List<Double> figures() {
            return List.of(below, power, reach, (double) cooldownSeconds);
        }
    }
}
