package dev.crawlmode.engine.arms;

import java.util.List;
import java.util.stream.Stream;

public record Explosive(String id, double power, double radius, double selfShare, Payload payload) {
    public static final Shove SHOVE = new Shove(0.7, 0.35);
    private static final double SHARE_LOST_AT_THE_EDGE = 0.5;

    public List<Double> figures() {
        return Stream.concat(Stream.of(power, radius), payload.figures().stream()).toList();
    }

    public double damageTo(Casualty casualty, double distance, double exposure) {
        if (distance > radius) {
            return 0;
        }
        double share = switch (casualty) {
            case MONSTER -> 1;
            case THROWER -> selfShare;
            case CRAWLER, BYSTANDER -> 0;
        };
        return power * share * exposure * (1 - SHARE_LOST_AT_THE_EDGE * distance / radius);
    }
}
