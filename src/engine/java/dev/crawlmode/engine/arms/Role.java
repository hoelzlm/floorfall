package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Rank;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum Role {
    EXTRA, HEAVY, MEDIC, LEAD;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Role of(String key) {
        return Arrays.stream(values()).filter(role -> role.key().equals(key)).findFirst().orElse(EXTRA);
    }

    public static Role after(Optional<String> victimRank) {
        String rank = victimRank.orElse(Rank.GRUNT.key());
        if (rank.equals(Bosses.RANK_KEY)) {
            return LEAD;
        }
        return rank.equals(Rank.ELITE.key()) ? HEAVY : rank.equals(Rank.SHAMAN.key()) ? MEDIC : EXTRA;
    }
}
