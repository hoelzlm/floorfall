package dev.crawlmode.engine.homing;

import dev.crawlmode.engine.space.Vector;
import java.util.Comparator;
import java.util.List;

public record Homing(double degreesPerBlock, double coneDegrees, double reach) {
    private static final double STANDSTILL = 1e-6;

    public Homing {
        if (degreesPerBlock <= 0) {
            throw new IllegalArgumentException("degreesPerBlock must be above 0");
        }
        if (coneDegrees <= 0 || coneDegrees > 90) {
            throw new IllegalArgumentException("coneDegrees must be above 0 and at most 90");
        }
        if (reach <= 0) {
            throw new IllegalArgumentException("reach must be above 0");
        }
    }

    public Vector steer(Vector position, Vector velocity, List<Vector> targets) {
        double speed = velocity.length();
        if (speed < STANDSTILL) {
            return velocity;
        }
        Vector ahead = velocity.times(1 / speed);
        return targets.stream()
                .map(target -> target.minus(position))
                .filter(way -> way.length() > STANDSTILL && way.length() <= reach)
                .map(way -> way.times(1 / way.length()))
                .filter(way -> angle(ahead, way) <= Math.toRadians(coneDegrees))
                .min(Comparator.comparingDouble(way -> angle(ahead, way)))
                .map(way -> turn(ahead, way, Math.toRadians(degreesPerBlock * speed)).times(speed))
                .orElse(velocity);
    }

    private static double angle(Vector ahead, Vector way) {
        return Math.acos(Math.clamp(ahead.dot(way), -1, 1));
    }

    private static Vector turn(Vector ahead, Vector way, double most) {
        if (angle(ahead, way) <= most) {
            return way;
        }
        Vector aside = way.minus(ahead.times(ahead.dot(way)));
        return ahead.times(Math.cos(most)).plus(aside.times(Math.sin(most) / aside.length()));
    }
}
