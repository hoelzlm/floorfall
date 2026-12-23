package dev.crawlmode.engine.progression;

import java.util.Map;

public record CharacterSheet(int level, int experience, int experienceForNextLevel, int unspentPoints, int maxStat,
        int mana, int maxMana, Map<Stat, Integer> stats, Map<Bonus, Double> bonuses) {
    public CharacterSheet {
        stats = Map.copyOf(stats);
        bonuses = Map.copyOf(bonuses);
    }

    public int stat(Stat stat) {
        return stats.getOrDefault(stat, 0);
    }

    public double bonus(Bonus bonus) {
        return bonuses.getOrDefault(bonus, 0.0);
    }

    public int spendableOn(Stat stat) {
        return Math.clamp(maxStat - stat(stat), 0, unspentPoints);
    }

    public boolean atMaxLevel() {
        return experienceForNextLevel == 0;
    }
}
