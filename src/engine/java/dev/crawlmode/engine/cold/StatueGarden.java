package dev.crawlmode.engine.cold;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.Stream;

public record StatueGarden(Lair lair, List<StandingRoom.Spot> statues, int windup, int active) {
    public static final double APART = 4;
    public static final double OFF_THE_DIAGONAL = 2;
    private static final int WALL = 1;
    private static final int SETTLES = 4;

    public StatueGarden {
        statues = List.copyOf(statues);
    }

    public static StatueGarden of(Ability ability, Lair lair, List<StandingRoom.Spot> open, double bossX, double bossZ,
            double keepsOff, IntUnaryOperator random) {
        List<StandingRoom.Spot> clear = open.stream()
                .filter(spot -> Math.hypot(spot.x() + 0.5 - bossX, spot.z() + 0.5 - bossZ) > keepsOff).toList();
        return new StatueGarden(lair, Scattered.over(clear, ability.specials().count(), APART, random), ability.windup(), ability.active());
    }

    public int risesAt(int statue) {
        return statue * windup / statues.size();
    }

    public int stands() {
        return windup / statues.size();
    }

    public int every() {
        return (active - SETTLES) / statues.size();
    }

    public int shattersAt(int statue) {
        return (statue + 1) * every();
    }

    public double x(int statue) {
        return statues.get(statue).x() + 0.5;
    }

    public double z(int statue) {
        return statues.get(statue).z() + 0.5;
    }

    public List<Lane> lanes(int statue, double halfWidth) {
        double x = x(statue);
        double z = z(statue);
        return List.of(new Lane(x, z, 1, 0, lair.maxX() - WALL - x, halfWidth), new Lane(x, z, -1, 0, x - lair.minX() - WALL, halfWidth),
                new Lane(x, z, 0, 1, lair.maxZ() - WALL - z, halfWidth), new Lane(x, z, 0, -1, z - lair.minZ() - WALL, halfWidth));
    }

    public boolean hits(int statue, double halfWidth, double atX, double atZ, double reach) {
        return lanes(statue, halfWidth).stream().anyMatch(lane -> lane.covers(atX, atZ, reach));
    }

    public List<Lane.Point> refuges(int statue) {
        return Stream.of(-OFF_THE_DIAGONAL, OFF_THE_DIAGONAL)
                .flatMap(dx -> Stream.of(-OFF_THE_DIAGONAL, OFF_THE_DIAGONAL).map(dz -> new Lane.Point(x(statue) + dx, z(statue) + dz)))
                .filter(point -> point.x() >= lair.minX() + WALL && point.x() < lair.maxX() - WALL
                        && point.z() >= lair.minZ() + WALL && point.z() < lair.maxZ() - WALL)
                .toList();
    }
}
