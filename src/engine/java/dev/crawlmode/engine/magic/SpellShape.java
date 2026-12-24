package dev.crawlmode.engine.magic;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public enum SpellShape {
    BOLT(PowerUnit.DAMAGE, Measure.RANGE, Measure.COUNT),
    CHAIN(PowerUnit.DAMAGE, Measure.RANGE, Measure.COUNT),
    WALL(PowerUnit.DAMAGE, Measure.RADIUS, Measure.SECONDS),
    NOVA(PowerUnit.DAMAGE, Measure.RADIUS, Measure.SECONDS),
    ROCKFALL(PowerUnit.DAMAGE, Measure.RANGE, Measure.RADIUS, Measure.COUNT),
    DOME(PowerUnit.SECONDS, Measure.RADIUS),
    MEND(PowerUnit.HEALTH, Measure.RADIUS),
    BLINK(PowerUnit.BLOCKS),
    VORTEX(PowerUnit.SECONDS, Measure.RANGE, Measure.RADIUS),
    FRIGHT(PowerUnit.SECONDS, Measure.RADIUS),
    HOUNDS(PowerUnit.DAMAGE, Measure.SECONDS, Measure.COUNT),
    MOTH(PowerUnit.SECONDS, Measure.RADIUS),
    BEAM(PowerUnit.DAMAGE, Measure.RANGE, Measure.SECONDS),
    OVERDRAFT(PowerUnit.DAMAGE, Measure.RANGE, Measure.HEALTH),
    SWEEP(PowerUnit.LAST_HEALTH, Measure.RADIUS),
    OVATION(PowerUnit.DAMAGE, Measure.RANGE),
    GUST(PowerUnit.DAMAGE, Measure.RANGE),
    BOUNCE(PowerUnit.DAMAGE, Measure.SECONDS),
    TURRET(PowerUnit.DAMAGE, Measure.RANGE, Measure.SECONDS),
    RUNE(PowerUnit.DAMAGE, Measure.RANGE, Measure.RADIUS, Measure.SECONDS, Measure.COUNT),
    GUM(PowerUnit.SECONDS, Measure.RANGE, Measure.RADIUS),
    DECOY(PowerUnit.ENDURANCE, Measure.RADIUS, Measure.SECONDS),
    MARK(PowerUnit.MORE_HARM, Measure.RANGE, Measure.SECONDS),
    PAUSE(PowerUnit.SECONDS, Measure.RADIUS),
    CRITTER(PowerUnit.SECONDS, Measure.RANGE),
    TURN(PowerUnit.SECONDS, Measure.RANGE),
    LINK(PowerUnit.SHARED_HARM, Measure.RANGE, Measure.RADIUS, Measure.SECONDS, Measure.COUNT),
    PLAGUE(PowerUnit.DAMAGE, Measure.RANGE, Measure.SECONDS, Measure.COUNT),
    LIFT(PowerUnit.DAMAGE, Measure.RANGE, Measure.RADIUS, Measure.SECONDS),
    SWAP(PowerUnit.BLOCKS),
    MIRROR(PowerUnit.DAMAGE, Measure.RADIUS, Measure.SECONDS),
    PADDING(PowerUnit.ENDURANCE, Measure.RADIUS, Measure.SECONDS),
    VEIL(PowerUnit.SECONDS),
    REBOUND(PowerUnit.LOST_HEALTH, Measure.SECONDS),
    ORBIT(PowerUnit.DAMAGE, Measure.RADIUS, Measure.SECONDS, Measure.COUNT),
    CLEANSE(PowerUnit.SECONDS, Measure.RADIUS);

    private final PowerUnit unit;
    private final Set<Measure> measures = EnumSet.of(Measure.COST, Measure.COOLDOWN, Measure.POWER);

    SpellShape(PowerUnit unit, Measure... measures) {
        this.unit = unit;
        this.measures.addAll(Set.of(measures));
    }

    public PowerUnit unit() {
        return unit;
    }

    Set<Measure> measures() {
        return measures;
    }

    boolean isForTheCrowd() {
        return this == OVATION;
    }

    boolean givesHealthBack() {
        return this == MEND || this == REBOUND;
    }

    static Optional<SpellShape> fromKey(String key) {
        return Stream.of(values()).filter(shape -> shape.name().toLowerCase(Locale.ROOT).equals(key)).findFirst();
    }
}
