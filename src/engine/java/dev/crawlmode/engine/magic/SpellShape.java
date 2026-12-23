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
    MOTH(PowerUnit.SECONDS, Measure.RADIUS);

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

    static Optional<SpellShape> fromKey(String key) {
        return Stream.of(values()).filter(shape -> shape.name().toLowerCase(Locale.ROOT).equals(key)).findFirst();
    }
}
