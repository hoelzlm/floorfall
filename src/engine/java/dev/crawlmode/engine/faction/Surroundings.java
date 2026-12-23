package dev.crawlmode.engine.faction;

public interface Surroundings {
    boolean hasTarget();

    boolean seesTarget();

    double targetDistance();

    double healthShare();

    default int helpers() {
        return 0;
    }

    boolean allyWithin(double radius, boolean onlyWounded);
}
