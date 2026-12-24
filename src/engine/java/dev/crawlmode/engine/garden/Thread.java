package dev.crawlmode.engine.garden;

public record Thread(double fromX, double fromZ, double toX, double toZ) {
    private static final double CUTS_WITHIN = 0.6;
    private static final double SPARES_THE_ENDS = 1;

    public boolean isCutBy(double x, double z) {
        double length = Math.hypot(toX - fromX, toZ - fromZ);
        if (length == 0) {
            return false;
        }
        double along = ((x - fromX) * (toX - fromX) + (z - fromZ) * (toZ - fromZ)) / length;
        double aside = Math.abs((x - fromX) * (toZ - fromZ) - (z - fromZ) * (toX - fromX)) / length;
        return along >= SPARES_THE_ENDS && along <= length - SPARES_THE_ENDS && aside <= CUTS_WITHIN;
    }
}
