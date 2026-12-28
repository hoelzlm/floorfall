package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.List;

public record Panned(double x, double z, List<Lane> quills, List<Lane> gaps) {
    private static final double REACH = 0.2;
    private static final double WALL = 1;
    private static final double ROOM_AROUND_THE_POINT = 3;
    private static final double GAP_FROM = 2.7;
    private static final double GAP_TO = 5;
    private static final double GAP_HALF_WIDTH = 0.35;
    private static final double SHORTEST_GAP = 1;

    public static Panned of(Ability ability, Lair lair, double victimX, double victimZ, double turn) {
        return around(lair, victimX, victimZ, ability.specials().count(), ability.radius(), turn);
    }

    static Panned around(Lair lair, double victimX, double victimZ, int count, double halfWidth, double turn) {
        double x = Math.clamp(victimX, lair.minX() + WALL + ROOM_AROUND_THE_POINT, lair.maxX() - WALL - ROOM_AROUND_THE_POINT);
        double z = Math.clamp(victimZ, lair.minZ() + WALL + ROOM_AROUND_THE_POINT, lair.maxZ() - WALL - ROOM_AROUND_THE_POINT);
        List<Lane> quills = new ArrayList<>();
        List<Lane> gaps = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double angle = turn + 2 * Math.PI * i / count;
            double away = toTheWall(lair, x, z, Math.cos(angle), Math.sin(angle));
            quills.add(new Lane(x + Math.cos(angle) * away, z + Math.sin(angle) * away, -Math.cos(angle), -Math.sin(angle), away,
                    halfWidth));
            double between = angle + Math.PI / count;
            double to = Math.min(GAP_TO, toTheWall(lair, x, z, Math.cos(between), Math.sin(between)));
            if (to - GAP_FROM >= SHORTEST_GAP) {
                gaps.add(new Lane(x + Math.cos(between) * GAP_FROM, z + Math.sin(between) * GAP_FROM, Math.cos(between),
                        Math.sin(between), to - GAP_FROM, GAP_HALF_WIDTH));
            }
        }
        return new Panned(x, z, List.copyOf(quills), List.copyOf(gaps));
    }

    private static double toTheWall(Lair lair, double x, double z, double towardsX, double towardsZ) {
        double eastwest = towardsX > 0 ? (lair.maxX() - WALL - x) / towardsX
                : towardsX < 0 ? (lair.minX() + WALL - x) / towardsX : Double.MAX_VALUE;
        double northsouth = towardsZ > 0 ? (lair.maxZ() - WALL - z) / towardsZ
                : towardsZ < 0 ? (lair.minZ() + WALL - z) / towardsZ : Double.MAX_VALUE;
        return Math.min(eastwest, northsouth);
    }

    public boolean hits(double atX, double atZ) {
        return quills.stream().anyMatch(quill -> quill.covers(atX, atZ, REACH));
    }
}
