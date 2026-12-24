package dev.crawlmode.engine.magic;

import dev.crawlmode.engine.Clock;
import java.util.Map;

public record SpellDef(String id, String name, SpellShape shape, int colour, Map<Measure, Growth> measures, double bossShare,
        String text) {
    record Growth(double atFirst, double perRank) {
        double at(int rank) {
            return atFirst + perRank * (rank - 1);
        }
    }

    public SpellDef {
        measures = Map.copyOf(measures);
    }

    private double measure(Measure measure, int rank) {
        Growth growth = measures.get(measure);
        return growth == null ? 0 : growth.at(rank);
    }

    public int cost(int rank) {
        return (int) Math.round(measure(Measure.COST, rank));
    }

    public int cooldownTicks(int rank) {
        return Clock.ticks(measure(Measure.COOLDOWN, rank));
    }

    public SpellStrength strength(int rank, double spellPower) {
        return new SpellStrength(measure(Measure.POWER, rank) * (1 + spellPower), measure(Measure.RANGE, rank),
                measure(Measure.RADIUS, rank), measure(Measure.SECONDS, rank), (int) measure(Measure.COUNT, rank),
                measure(Measure.HEALTH, rank), bossShare);
    }
}
