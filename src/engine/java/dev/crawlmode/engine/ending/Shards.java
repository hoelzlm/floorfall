package dev.crawlmode.engine.ending;

import java.util.ArrayList;
import java.util.List;

public record Shards(long seed, int size) {
    public record Column(int x, int z) {}

    public record Site(int column, int row, double x, double z) {
        public double distanceTo(double toX, double toZ) {
            return Math.hypot(toX - x, toZ - z);
        }
    }

    private static final double JITTER = 0.8;

    public Shards {
        if (size < 2) {
            throw new IllegalArgumentException("A Shard is at least two blocks wide");
        }
    }

    public Site siteOf(int x, int z) {
        int column = Math.floorDiv(x, size);
        int row = Math.floorDiv(z, size);
        Site nearest = null;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                Site site = site(column + dx, row + dz);
                if (nearest == null || site.distanceTo(x + 0.5, z + 0.5) < nearest.distanceTo(x + 0.5, z + 0.5)) {
                    nearest = site;
                }
            }
        }
        return nearest;
    }

    public List<Site> sitesNear(double x, double z, double radius) {
        List<Site> sites = new ArrayList<>();
        int reach = (int) Math.ceil(radius / size) + 1;
        for (int row = -reach; row <= reach; row++) {
            for (int column = -reach; column <= reach; column++) {
                Site site = site(Math.floorDiv((int) Math.floor(x), size) + column, Math.floorDiv((int) Math.floor(z), size) + row);
                if (site.distanceTo(x, z) <= radius) {
                    sites.add(site);
                }
            }
        }
        return sites;
    }

    public List<Column> columnsOf(Site site) {
        List<Column> columns = new ArrayList<>();
        int reach = 2 * size;
        for (int x = (int) site.x() - reach; x <= site.x() + reach; x++) {
            for (int z = (int) site.z() - reach; z <= site.z() + reach; z++) {
                if (siteOf(x, z).equals(site)) {
                    columns.add(new Column(x, z));
                }
            }
        }
        return columns;
    }

    public boolean isEdge(int x, int z) {
        Site own = siteOf(x, z);
        return !own.equals(siteOf(x + 1, z)) || !own.equals(siteOf(x, z + 1));
    }

    public double chance(Site site, int salt) {
        return chance(site.column(), site.row(), salt);
    }

    private Site site(int column, int row) {
        double free = (1 - JITTER) / 2;
        return new Site(column, row, (column + free + JITTER * chance(column, row, 1)) * size, (row + free + JITTER * chance(column, row, 2)) * size);
    }

    private double chance(int column, int row, int salt) {
        long mixed = seed + column * 0x9E3779B97F4A7C15L + row * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        return ((mixed ^ (mixed >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
