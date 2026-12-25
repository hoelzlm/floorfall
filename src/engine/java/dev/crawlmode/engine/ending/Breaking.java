package dev.crawlmode.engine.ending;

public record Breaking(double at, ShardMotion motion) {
    public static final double ISLAND = 3.2;
    public static final double NEAR = 17;
    public static final long FALL_BEFORE_THE_END = 35;
    private static final double FIRST = 0.18;
    private static final double LAST = 0.72;
    private static final double SCATTER = 0.12;
    private static final double RISING = 0.62;
    private static final double HOLDING = 0.16;

    public static double fallBegins(long lasts) {
        return 1 - (double) FALL_BEFORE_THE_END / lasts;
    }

    public static Breaking near(Shards shards, Shards.Site site, double crawlerX, double crawlerZ, long lasts) {
        double distance = site.distanceTo(crawlerX, crawlerZ);
        double awayX = (site.x() - crawlerX) / Math.max(1, distance);
        double awayZ = (site.z() - crawlerZ) / Math.max(1, distance);
        if (distance < ISLAND || shards.chance(site, 7) < HOLDING) {
            return new Breaking(fallBegins(lasts), new ShardMotion(ShardMotion.Way.SINK, 0, 10 * awayZ, -10 * awayX));
        }
        double farther = Math.clamp((distance - ISLAND) / (NEAR - ISLAND), 0, 1);
        double at = Math.min(fallBegins(lasts), LAST - (LAST - FIRST) * farther + SCATTER * (shards.chance(site, 3) - 0.5));
        double lean = 12 + 22 * shards.chance(site, 4);
        if (shards.chance(site, 5) < RISING) {
            return new Breaking(at, new ShardMotion(ShardMotion.Way.RISE, 2 + 6 * shards.chance(site, 6), -lean * awayZ, lean * awayX));
        }
        return new Breaking(at, new ShardMotion(ShardMotion.Way.SINK, 0, lean * awayZ, -lean * awayX));
    }

    public static Breaking far(Shards shards, Shards.Site site) {
        double turn = 2 * Math.PI * shards.chance(site, 4);
        double lean = 15 + 25 * shards.chance(site, 6);
        return new Breaking(0.12 + 0.62 * shards.chance(site, 3), new ShardMotion(ShardMotion.Way.TOPPLE, 0, lean * Math.cos(turn), lean * Math.sin(turn)));
    }
}
