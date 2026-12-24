package dev.crawlmode.engine.calling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CallingOffersTest {
    private static final int CRAWLERS = 6000;
    private static final double EVEN_SHARE = 3.0 / 30;

    private static final Map<Deed, Double> ON_TWO_FLOORS = new EnumMap<>(Map.ofEntries(
            Map.entry(Deed.KILL, 90.0), Map.entry(Deed.BARE_KILL, 2.0), Map.entry(Deed.RANGED_KILL, 6.0),
            Map.entry(Deed.EXPLOSION_KILL, 5.0), Map.entry(Deed.SPELL_CAST, 20.0), Map.entry(Deed.OWN_BLAST, 2.0),
            Map.entry(Deed.CLOSE_CALL, 3.0), Map.entry(Deed.ROOM, 45.0), Map.entry(Deed.SILLY, 2.0), Map.entry(Deed.MEAL, 11.0),
            Map.entry(Deed.BURNING_KILL, 6.0), Map.entry(Deed.JUMP, 450.0), Map.entry(Deed.BLOCK, 8.0),
            Map.entry(Deed.PURCHASE, 4.0), Map.entry(Deed.SPONSOR_CRATE, 3.0), Map.entry(Deed.ELITE_KILL, 6.0),
            Map.entry(Deed.WEAPON_KIND, 5.0), Map.entry(Deed.UNBOXING, 9.0), Map.entry(Deed.BARE_SKIN, 14.0),
            Map.entry(Deed.DRINK, 4.0), Map.entry(Deed.BOSS_KILL, 2.0), Map.entry(Deed.PET_KILL, 7.0), Map.entry(Deed.TALK, 7.0),
            Map.entry(Deed.OUT_OF_MANA, 5.0), Map.entry(Deed.FALL, 4.0), Map.entry(Deed.SPELL_KILL, 10.0),
            Map.entry(Deed.LITTER, 25.0), Map.entry(Deed.HIT, 65.0), Map.entry(Deed.DOUBLE_KILL, 8.0), Map.entry(Deed.SPRINT, 6.0)));

    private static final List<List<Deed>> HABITS = List.of(
            List.of(Deed.SPELL_CAST, Deed.SPELL_KILL, Deed.OUT_OF_MANA),
            List.of(Deed.KILL, Deed.HIT, Deed.WEAPON_KIND, Deed.DOUBLE_KILL),
            List.of(Deed.EXPLOSION_KILL, Deed.OWN_BLAST, Deed.DOUBLE_KILL, Deed.CLOSE_CALL),
            List.of(Deed.ROOM, Deed.SPRINT, Deed.JUMP, Deed.FALL),
            List.of(Deed.TALK, Deed.PURCHASE, Deed.UNBOXING, Deed.DRINK),
            List.of(Deed.SPONSOR_CRATE, Deed.SILLY, Deed.LITTER),
            List.of(Deed.BLOCK, Deed.MEAL, Deed.ELITE_KILL, Deed.BOSS_KILL),
            List.of(Deed.RANGED_KILL, Deed.BURNING_KILL, Deed.PET_KILL),
            List.of(Deed.BARE_KILL, Deed.BARE_SKIN, Deed.CLOSE_CALL, Deed.HIT));

    private static Footage filmed(Random random) {
        Footage footage = new Footage();
        List<Deed> habits = HABITS.get(random.nextInt(HABITS.size()));
        double pace = 0.6 + 0.8 * random.nextDouble();
        ON_TWO_FLOORS.forEach((deed, usual) -> {
            double liking = Math.exp(0.6 * random.nextGaussian()) * (habits.contains(deed) ? 1.6 : 0.8);
            int times = (int) Math.round(usual * pace * liking);
            for (int i = 0; i < times; i++) {
                footage.add(deed);
            }
        });
        return footage;
    }

    @Test
    void overManyCrawlersNoCallingIsOfferedNearlyAlwaysOrNever() {
        assertEquals(Deed.values().length, ON_TWO_FLOORS.size());
        CallingRules rules = CallingRules.shipped();
        Random random = new Random(60);
        Map<String, Integer> offered = new HashMap<>();
        for (int i = 0; i < CRAWLERS; i++) {
            rules.offersFor(filmed(random), random::nextInt).forEach(offer -> offered.merge(offer.calling(), 1, Integer::sum));
        }
        List<String> unfair = new ArrayList<>();
        for (Calling calling : rules.all()) {
            double share = (double) offered.getOrDefault(calling.id(), 0) / CRAWLERS;
            if (share < EVEN_SHARE / 3 || share > EVEN_SHARE * 3) {
                unfair.add(calling.id() + " " + share);
            }
        }
        assertEquals(List.of(), unfair);
    }

    @Test
    void whoDoesOneThingAllTheTimeIsOfferedTheCallingForIt() {
        for (Calling calling : CallingRules.shipped().all()) {
            Footage footage = filmed(new Random(calling.id().hashCode()));
            for (int i = 0; i < 12 * calling.typicalCount(); i++) {
                footage.add(calling.deed());
            }
            assertEquals(calling.id(), CallingRules.shipped().offersFor(footage, bound -> 0).getFirst().calling());
        }
    }

    @Test
    void newcomersMeetManyDifferentCallings() {
        CallingRules rules = CallingRules.shipped();
        Random random = new Random(6);
        List<String> met = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            rules.offersFor(new Footage(), random::nextInt).forEach(offer -> met.add(offer.calling()));
        }
        assertTrue(met.stream().distinct().count() >= 10, met.stream().distinct().toList().toString());
    }
}
