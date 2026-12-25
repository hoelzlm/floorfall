package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.audience.AudienceRules;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.feat.Feat;
import dev.crawlmode.engine.feat.FeatLog;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.npc.Belongings;
import dev.crawlmode.engine.npc.NpcService;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.npc.Tips;
import dev.crawlmode.engine.pet.PetRules;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.trade.ShopRules;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AchievementTriggersTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
    private static final int COINS_OF_A_WHOLE_CRAWL = 1000;
    private static final int KILLS_OF_A_WHOLE_CRAWL = 200;

    private final FakeClock clock = new FakeClock();
    private final CrawlEngine engine = crawl();

    private static StringReader shipped(String path) {
        return new StringReader(DataFile.read("/data/crawlmode/" + path).text());
    }

    private static Achievements achievements() {
        return Achievements.shipped();
    }

    private CrawlEngine crawl() {
        Npcs npcs = Npcs.shipped();
        CrawlEngine started = new CrawlEngine(clock, new CrawlConfig(72_000),
                topic -> Optional.of(new HostLine(topic, topic)), SINGLE_PLAYER)
                .withAchievements(achievements())
                .withFeats(new FeatLog(Arsenal.shipped()))
                .withProgression(ProgressionRules.load(shipped("progression/progression.txt")))
                .withSpells(SpellRules.shipped())
                .withAudience(AudienceRules.load(shipped("audience/audience.txt")))
                .withCallings(CallingRules.shipped())
                .withPets(PetRules.shipped())
                .withNpcs(new NpcService(npcs, Tips.shipped(),
                        ShopRules.shipped(npcs)));
        started.handle(new Event.CrawlerJoined(ANA));
        started.handle(new Event.ApocalypseCommanded());
        return started;
    }

    private static boolean won(List<Effect> effects, String achievement) {
        return effects.stream().anyMatch(effect -> effect instanceof Effect.HostSays says
                && says.line().topic().equals("achievement." + achievement));
    }

    private List<Effect> repeat(int times, Event event) {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            clock.advance(20);
            effects.addAll(engine.handle(event));
        }
        return effects;
    }

    private List<Effect> killBosses(int bosses) {
        return repeat(bosses, new Event.BossKilled(ANA, LootTier.RADIANT, 0, 0, List.of()));
    }

    @Test
    void everyShippedTriggerIsOneTheGameCanFire() {
        Map<Feat, Long> most = new EnumMap<>(Map.ofEntries(
                Map.entry(Feat.LEVEL, (long) ProgressionRules.load(shipped("progression/progression.txt")).maxLevel()),
                Map.entry(Feat.SPELLS_KNOWN, (long) SpellRules.shipped().spells().size()),
                Map.entry(Feat.SPELL_RANK, (long) SpellRules.shipped().maxRank()),
                Map.entry(Feat.SIGNATURE_WEAPONS, (long) Arsenal.shipped().weapons().size()),
                Map.entry(Feat.KILLS, (long) KILLS_OF_A_WHOLE_CRAWL),
                Map.entry(Feat.EXPLOSION_KILLS, (long) KILLS_OF_A_WHOLE_CRAWL),
                Map.entry(Feat.OWN_BLASTS, (long) KILLS_OF_A_WHOLE_CRAWL),
                Map.entry(Feat.VIEWERS, AudienceRules.load(shipped("audience/audience.txt")).milestones().getLast().viewers()),
                Map.entry(Feat.CRATES_OPENED, (long) AudienceRules.load(shipped("audience/audience.txt")).milestones().size()),
                Map.entry(Feat.GOODS_BOUGHT, 20L),
                Map.entry(Feat.COINS_SPENT, (long) COINS_OF_A_WHOLE_CRAWL),
                Map.entry(Feat.PETS_HATCHED, 1L),
                Map.entry(Feat.PET_RESTS, (long) KILLS_OF_A_WHOLE_CRAWL),
                Map.entry(Feat.BOSSES_KILLED, (long) Bosses.shipped(Factions.shipped()).all().size()),
                Map.entry(Feat.CALLINGS_BEGUN, 1L)));
        assertEquals(EnumSet.allOf(Feat.class), most.keySet());

        assertEquals(List.of(), achievements().all().stream().map(Achievement::trigger)
                .filter(trigger -> !Triggers.canFire(trigger, most)).toList());
    }

    @Test
    void aMistypedTriggerOrANumberOutOfReachIsNotOneTheGameCanFire() {
        Map<Feat, Long> most = Map.of(Feat.LEVEL, 30L);

        for (String trigger : List.of("levle.5", "level", "level.0", "level.31", "level.five", "kill.grunts", "jump.7")) {
            assertFalse(Triggers.canFire(trigger, most), trigger);
        }
        for (String trigger : List.of("level.30", "kill.shaman", "kill.boss", "jump.100", "lootbox.poof")) {
            assertTrue(Triggers.canFire(trigger, most), trigger);
        }
    }

    @Test
    void levelsAreAchievements() {
        assertFalse(won(repeat(5, new Event.MobKilled(ANA, Rank.SHAMAN)), "growing-pains"));
        List<Effect> all = killBosses(60);
        assertTrue(won(all, "growing-pains"));
        assertTrue(won(all, "double-digits"));
        assertTrue(won(all, "main-attraction"));
    }

    @Test
    void theExperienceOfAnAchievementCanEarnTheNextOne() {
        int before = 0;
        List<Effect> effects = List.of();
        while (!won(effects, "double-digits")) {
            effects = engine.handle(new Event.MobKilled(ANA, Rank.GRUNT));
            before = engine.characterSheet(ANA).orElseThrow().level();
        }
        assertEquals(10, before);
    }

    @Test
    void spellsAreAchievements() {
        List<String> tomes = SpellRules.shipped().spells().stream().map(SpellDef::id).toList();
        assertTrue(won(engine.handle(new Event.SpellTomeRead(ANA, tomes.get(0))), "first-page"));
        assertFalse(won(engine.handle(new Event.SpellTomeRead(ANA, tomes.get(1))), "small-library"));
        assertTrue(won(engine.handle(new Event.SpellTomeRead(ANA, tomes.get(2))), "small-library"));
        assertTrue(won(repeat(20, new Event.SpellTomeRead(ANA, tomes.get(0))), "encore"));
    }

    @Test
    void onlyDifferentSignatureWeaponsCount() {
        assertFalse(won(engine.handle(new Event.KilledWith(ANA, "minecraft:iron_sword")), "brand-loyalty"));
        assertTrue(won(engine.handle(new Event.KilledWith(ANA, "crawlmode:bellringer")), "brand-loyalty"));
        assertFalse(won(repeat(5, new Event.KilledWith(ANA, "crawlmode:bellringer")), "arms-collector"));
        engine.handle(new Event.KilledWith(ANA, "crawlmode:party_line"));
        assertTrue(won(engine.handle(new Event.KilledWith(ANA, "crawlmode:small_change")), "arms-collector"));
    }

    @Test
    void explosivesAreAchievements() {
        assertFalse(won(engine.handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1)), "loud-hello"));
        assertTrue(won(engine.handle(new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1)), "loud-hello"));
        assertFalse(won(repeat(23, new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1)), "demolition-hour"));
        assertTrue(won(engine.handle(new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1)), "demolition-hour"));
    }

    @Test
    void anOwnBlastCountsOnlyWhenSurvived() {
        assertFalse(won(engine.handle(new Event.CrawlerHurt(ANA, 0, true)), "self-delivery"));
        assertFalse(won(engine.handle(new Event.CrawlerHurt(ANA, 0.5, false)), "self-delivery"));
        assertTrue(won(engine.handle(new Event.CrawlerHurt(ANA, 0.5, true)), "self-delivery"));
    }

    @Test
    void theAudienceIsAnAchievement() {
        List<Effect> effects = new ArrayList<>();
        for (int boss = 0; boss < 4; boss++) {
            clock.advance(2000);
            effects.addAll(killBosses(1));
        }
        assertTrue(won(effects, "household-name"));
        assertFalse(won(effects, "prime-time"));
        assertTrue(won(killsWithEverNewWeapons(), "prime-time"));
    }

    private List<Effect> killsWithEverNewWeapons() {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            clock.advance(400);
            effects.addAll(engine.handle(new Event.KilledWith(ANA, "test:weapon_" + i)));
        }
        return effects;
    }

    @Test
    void openingASponsorCrateIsAnAchievement() {
        UUID crate = UUID.fromString("00000000-0000-0000-0000-0000000000cc");
        killBosses(3);
        engine.handle(new Event.SponsorCrateDropped(ANA, crate));

        assertTrue(won(engine.handle(new Event.SponsorCrateOpened(ANA, crate)), "free-sample"));
    }

    @Test
    void buyingAndSpendingAreAchievements() {
        String trader = Npcs.shipped().safeRoomTrader().id();
        engine.handle(new Event.NpcTalkedTo(ANA, trader, Belongings.NONE));
        assertFalse(won(engine.handle(new Event.OfferChosen(ANA, 0, 0, Set.of(trader))), "paying-customer"));
        assertTrue(won(engine.handle(new Event.OfferChosen(ANA, 0, 5000, Set.of(trader))), "paying-customer"));

        List<Effect> effects = new ArrayList<>();
        while (!won(effects, "big-spender")) {
            List<Effect> floor = Stream.iterate(0, offer -> offer < 7, offer -> offer + 1)
                    .flatMap(offer -> repeat(4, new Event.OfferChosen(ANA, offer, 5000, Set.of(trader))).stream()).toList();
            assertTrue(floor.stream().anyMatch(Effect.TakeCoins.class::isInstance), "nothing left to buy");
            effects.addAll(floor);
            descend();
            engine.handle(new Event.NpcTalkedTo(ANA, trader, Belongings.NONE));
        }
    }

    private void descend() {
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));
    }

    @Test
    void thePetIsAnAchievement() {
        assertTrue(won(engine.handle(new Event.PetEggUsed(ANA)), "proud-parent"));
        assertTrue(won(engine.handle(new Event.PetDowned(ANA)), "nap-time"));
    }

    @Test
    void severalBossesAndAllOfThemAreAchievements() {
        assertFalse(won(killBosses(2), "boss-hat-trick"));
        assertTrue(won(killBosses(1), "boss-hat-trick"));
        assertFalse(won(killBosses(5), "clean-sweep"));
        assertTrue(won(killBosses(1), "clean-sweep"));
    }

    @Test
    void beginningACallingAndWinningAreAchievements() {
        descend();
        descend();
        assertTrue(won(engine.handle(new Event.CallingGranted(ANA, "party_popper")), "career-change"));
        engine.handle(new Event.FloorChosen(ANA, FloorSpec.last().floor()));
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        List<Effect> effects = engine.handle(new Event.StairwellUsed(ANA));
        assertTrue(won(effects, "roll-credits"));
        assertTrue(effects.stream().noneMatch(effect -> effect instanceof Effect.HostSays says && says.line().topic().startsWith("lootbox.")),
                "a winner is sent to a Safe Room");
    }

    @Test
    void eachIsWonOnceUntilAFreshCrawlCountsFromZero() {
        assertTrue(won(repeat(24, new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1)), "loud-hello"));
        assertFalse(won(engine.handle(new Event.CrawlerHurt(ANA, 0.5, false)), "loud-hello"));
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.FreshCrawlChosen(ANA));
        engine.handle(new Event.ApocalypseCommanded());

        List<Effect> second = repeat(1, new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1));
        assertTrue(won(second, "loud-hello"));
        assertFalse(won(second, "demolition-hour"));
    }

    @Test
    void newAchievementsAreNotSillyMoments() {
        assertEquals(Set.of(), achievements().all().stream().map(Achievement::trigger)
                .filter(trigger -> Stream.of(Feat.values()).anyMatch(feat -> feat.reaches(trigger, Integer.MAX_VALUE)))
                .filter(SillyTriggers::isSilly).collect(Collectors.toSet()));
    }
}
