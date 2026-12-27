package dev.crawlmode.engine.arcade;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;

public record EightArms(Lair lair, double x, double z, double turn, int windup, int again, double halfWidth) {
    public static final int ARMS = 8;
    public static final int WAVES = 2;
    private static final int LAST_LOOK = 4;
    private static final int TIME_TO_STEP = 20;
    private static final double BETWEEN_ARMS = 360.0 / ARMS;

    public EightArms {
        if (again - windup < TIME_TO_STEP || halfWidth <= 0) {
            throw new IllegalArgumentException("the second four arms leave a second to step aside");
        }
    }

    public static EightArms of(Ability ability, Lair lair, double x, double z, double turn) {
        return new EightArms(lair, x, z, turn, ability.windup(), ability.windup() + ability.active() - LAST_LOOK, ability.radius());
    }

    public int strikesAt(int wave) {
        return wave == 0 ? windup : again;
    }

    public List<Lane> wave(int wave) {
        List<Lane> arms = new ArrayList<>();
        for (int arm = wave; arm < ARMS; arm += WAVES) {
            double angle = Math.toRadians(turn + arm * BETWEEN_ARMS);
            double towardsX = Math.cos(angle);
            double towardsZ = Math.sin(angle);
            double length = Math.min(toWall(x, towardsX, lair.minX(), lair.maxX()), toWall(z, towardsZ, lair.minZ(), lair.maxZ()));
            arms.add(new Lane(x, z, towardsX, towardsZ, length, halfWidth));
        }
        return arms;
    }

    public boolean catches(int wave, double atX, double atZ, double reach) {
        return wave(wave).stream().anyMatch(arm -> arm.covers(atX, atZ, reach));
    }

    private static double toWall(double from, double towards, int min, int max) {
        if (Math.abs(towards) < 1.0E-6) {
            return Double.MAX_VALUE;
        }
        return Math.max(0, ((towards > 0 ? max : min) - from) / towards);
    }
}
