package dev.crawlmode.engine.faction;

public interface Surroundings {
    boolean hasTarget();

    boolean seesTarget();

    double targetDistance();

    double healthShare();

    boolean allyWithin(double radius, boolean onlyWounded);
}
