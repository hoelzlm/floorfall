package dev.crawlmode.engine.cold;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.List;

public final class BlastFreeze {
    public static final int NOTICE = 100;
    public static final int MONSTERS_STAND_FOR = 100;
    public static final int CRAWLERS_ARE_NUMB_FOR = 60;
    private static final double SHARE_OF_HEALTH = 0.2;
    private static final double LEFT_AT_LEAST = 1;
    public static final double WARMS_WITHIN = 2.6;
    public static final double WARMS_UP_TO = 4;
    private static final int SHORTEST = 1300;
    private static final int SPREAD = 400;
    private static final long STRIDE_X = 341_873_128_712L;
    private static final long STRIDE_Z = 132_897_987_541L;

    private BlastFreeze() {}

    public static double harm(double maxHealth, double health) {
        return Math.max(0, Math.min(SHARE_OF_HEALTH * maxHealth, health - LEFT_AT_LEAST));
    }

    public static int ticksUntilNext(CellPos cell, long time) {
        long mixed = cell.x() * STRIDE_X + cell.z() * STRIDE_Z;
        int cycle = SHORTEST + (int) Math.floorMod(mixed, (long) SPREAD);
        return Math.floorMod(-(int) Math.floorMod(time + Math.floorMod(mixed, (long) cycle), (long) cycle), cycle);
    }

    public static boolean isWarm(CellPos cell, List<FloorTemplate.Marker> heaters, double x, double height, double z) {
        return height <= WARMS_UP_TO && heaters.stream().anyMatch(heater ->
                Math.hypot(cell.originX() + heater.x() + 0.5 - x, cell.originZ() + heater.z() + 0.5 - z) <= WARMS_WITHIN);
    }
}
