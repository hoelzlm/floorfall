package dev.crawlmode.engine.works;

import dev.crawlmode.engine.faction.Ability;
import java.util.List;

public record Press(int windup, int active, double radius) {
    public static final int SLAMS = 3;
    public static final int LOCKS = 12;
    public static final int LAG = 8;

    public static Press of(Ability ability) {
        return new Press(ability.windup(), ability.active(), ability.radius());
    }

    public int fallsAt(int slam) {
        return switch (slam) {
            case 0 -> windup;
            case 1 -> windup + (active - 1) * 3 / 5;
            default -> windup + active - 1;
        };
    }

    public int locksAt(int slam) {
        return fallsAt(slam) - LOCKS;
    }

    public int markedAt(int slam) {
        return slam == 0 ? 0 : fallsAt(slam - 1) + 1;
    }

    public <T> T followed(List<T> walked, int tick) {
        return walked.get(Math.max(0, Math.min(walked.size() - 1, tick - LAG)));
    }

    public boolean crushes(double pressX, double pressZ, double atX, double atZ, double reach) {
        return Math.hypot(atX - pressX, atZ - pressZ) <= radius + reach;
    }
}
