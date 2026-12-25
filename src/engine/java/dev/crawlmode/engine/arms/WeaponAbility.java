package dev.crawlmode.engine.arms;

import java.util.List;

public sealed interface WeaponAbility permits WeaponAbility.Slam, WeaponAbility.Lunge, WeaponAbility.Reap, WeaponAbility.Vent,
        WeaponAbility.Chain, WeaponAbility.Frost, WeaponAbility.Hook, WeaponAbility.Boomerang, WeaponAbility.Scatter, WeaponAbility.Ricochet,
        HeldAbility, TrickAbility, LastingAbility, ColdAbility, GardenAbility, StageAbility, FinaleAbility {
    List<Double> figures();

    record Slam(double power, double reach) implements WeaponAbility {
        public static final Shove SHOVE = new Shove(0.9, 0.45);

        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Lunge(double power, double reach) implements WeaponAbility {
        public static final double MARGIN = 0.7;

        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Reap(double power, double reach, double heal, int most) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, heal, (double) most);
        }

        public double healed(int struck) {
            return heal * Math.min(struck, most);
        }
    }

    record Vent(double power, double reach, int most) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, (double) most);
        }

        public int afterHit(int grudges) {
            return Math.min(grudges + 1, most);
        }

        public double blow(int grudges) {
            return power * Math.min(grudges, most);
        }
    }

    record Chain(double power, double reach, double jump, int most) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, jump, (double) most);
        }
    }

    record Frost(double power, double reach, double seconds) implements WeaponAbility {
        public static final int SLOWNESS_LEVEL = 4;

        @Override
        public List<Double> figures() {
            return List.of(power, reach, seconds);
        }
    }

    record Hook(double power, double reach) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Boomerang(double power, double reach) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach);
        }
    }

    record Ricochet(double power, double reach, int bounces, double gain) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, gain, (double) bounces);
        }

        public double powerAfter(int walls) {
            return power + gain * Math.min(walls, bounces);
        }
    }

    record Scatter(double power, double reach, int pieces) implements WeaponAbility {
        @Override
        public List<Double> figures() {
            return List.of(power, reach, (double) pieces);
        }
    }
}
