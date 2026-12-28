package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;

public record Counterweights(Lair lair, int lanes, int swing, double radius, boolean eastward, int first) {
    private static final double REACH = 0.2;
    private static final double WALL = 1;
    private static final double SHORTEST_STRETCH = 0.1;

    public static Counterweights of(Ability ability, Lair lair, boolean eastward, int first) {
        int swing = (int) Math.round(length(lair, eastward) / ability.speed());
        return new Counterweights(lair, ability.specials().count(), swing, ability.radius(), eastward, first);
    }

    private static double length(Lair lair, boolean eastward) {
        return (eastward ? lair.maxX() - lair.minX() : lair.maxZ() - lair.minZ()) - 2 * WALL;
    }

    public double length() {
        return length(lair, eastward);
    }

    private double spacing() {
        return ((eastward ? lair.maxZ() - lair.minZ() : lair.maxX() - lair.minX()) - 2 * WALL) / lanes;
    }

    private double across(int lane) {
        return (eastward ? lair.minZ() : lair.minX()) + WALL + (lane + 0.5) * spacing();
    }

    private double start() {
        return (eastward ? lair.minX() : lair.minZ()) + WALL;
    }

    private int phase(int lane, int tick) {
        int period = 2 * swing;
        return Math.floorMod(tick + (lane + first) % lanes * period / lanes, period);
    }

    public double along(int lane, int tick) {
        int phase = phase(lane, tick);
        return start() + length() * (phase <= swing ? phase : 2 * swing - phase) / swing;
    }

    public boolean outward(int lane, int tick) {
        return phase(lane, tick) < swing;
    }

    public int crossing(int lane, int tick) {
        return Math.floorDiv(tick + (lane + first) % lanes * 2 * swing / lanes, swing);
    }

    public double bagX(int lane, int tick) {
        return eastward ? along(lane, tick) : across(lane);
    }

    public double bagZ(int lane, int tick) {
        return eastward ? across(lane) : along(lane, tick);
    }

    public boolean hits(int lane, int tick, double x, double z) {
        double aside = (eastward ? z : x) - across(lane);
        return aside >= -spacing() / 2 && aside < spacing() / 2 && Math.hypot(x - bagX(lane, tick), z - bagZ(lane, tick)) <= radius + REACH;
    }

    public Lane ahead(int lane, int tick) {
        return stretch(lane, tick, outward(lane, tick));
    }

    public Lane behind(int lane, int tick) {
        return stretch(lane, tick, !outward(lane, tick));
    }

    private Lane stretch(int lane, int tick, boolean towardsTheFarEnd) {
        double at = along(lane, tick);
        double sign = towardsTheFarEnd ? 1 : -1;
        double reach = Math.max(SHORTEST_STRETCH, towardsTheFarEnd ? start() + length() - at : at - start());
        double halfWidth = Math.min(radius, spacing() / 2);
        return eastward ? new Lane(at, across(lane), sign, 0, reach, halfWidth) : new Lane(across(lane), at, 0, sign, reach, halfWidth);
    }
}
