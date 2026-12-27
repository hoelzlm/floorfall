package dev.crawlmode.engine.rail;

import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import java.util.function.IntUnaryOperator;

public record BaggageClaim(List<StandingRoom.Spot> circles, double radius, int first) {
    private static final double GAP = 0.5;

    public BaggageClaim {
        circles = List.copyOf(circles);
        if (circles.isEmpty() || circles.size() > LuggageTag.values().length) {
            throw new IllegalArgumentException("a claim needs one to " + LuggageTag.values().length + " circles");
        }
    }

    public static BaggageClaim of(List<StandingRoom.Spot> open, int count, double radius, IntUnaryOperator random) {
        int wanted = Math.min(Math.min(count, LuggageTag.values().length), open.size());
        double apart = 2 * radius + GAP;
        List<StandingRoom.Spot> circles = Scattered.over(open, wanted, apart, random);
        while (circles.size() < wanted && apart > 1) {
            apart -= GAP;
            circles = Scattered.over(open, wanted, apart, random);
        }
        return new BaggageClaim(circles, radius, random.applyAsInt(circles.size()));
    }

    public LuggageTag tagOf(int crawler) {
        return LuggageTag.values()[(first + crawler) % circles.size()];
    }

    public boolean keeps(LuggageTag tag, double x, double z, double reach) {
        StandingRoom.Spot circle = circles.get(tag.ordinal());
        return Math.hypot(x - circle.x() - 0.5, z - circle.z() - 0.5) <= radius + reach;
    }
}
