package dev.crawlmode.engine;

import dev.crawlmode.engine.faction.Domains;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.feat.Feat;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.Map;
import java.util.stream.Stream;

public final class Triggers {
    public static final String BOSS_KILL = "kill.boss";
    static final String AREA_BOSS_KILL = BOSS_KILL + ".area";
    public static final String DEADLY_FALL = "death.fall";
    static final String CRAWL_WON = "crawl.won";
    public static final String MEAL = "meal";
    static final String STAIRWELL_REACHED = "reach.stairwell";
    static final String DESCENT_WINDOW_REACHED = "reach.descent-window";

    private Triggers() {}

    static String killOf(Rank rank) {
        return "kill." + rank.key();
    }

    static String arrivalOn(int floor) {
        return "reach.floor." + floor;
    }

    public static String bossKillOf(String bossId) {
        return BOSS_KILL + "." + bossId;
    }

    static boolean canFire(String trigger, Map<Feat, Long> most) {
        return Stream.of(BOSS_KILL, AREA_BOSS_KILL, DEADLY_FALL, CRAWL_WON, STAIRWELL_REACHED, DESCENT_WINDOW_REACHED, SillyTriggers.WASTED_BOX)
                .anyMatch(trigger::equals)
                || Stream.of(Rank.values()).map(Triggers::killOf).anyMatch(trigger::equals)
                || FloorSpec.ALL.stream().skip(1).map(spec -> arrivalOn(spec.floor())).anyMatch(trigger::equals)
                || Factions.shipped().all().stream().map(faction -> bossKillOf(faction.id())).anyMatch(trigger::equals)
                || Domains.allShipped().stream().map(domain -> bossKillOf(domain.id())).anyMatch(trigger::equals)
                || SillyTriggers.allTriggers().contains(trigger)
                || most.entrySet().stream().anyMatch(feat -> feat.getKey().reaches(trigger, feat.getValue()));
    }
}
