package dev.crawlmode.engine.save;

import dev.crawlmode.engine.Achievements;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.FakeClock;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.LootSource;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.SafeRoomRules;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.SetPower;
import dev.crawlmode.engine.audience.AudienceRules;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.boss.BossKind;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Fallen;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.feat.FeatLog;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.handbook.HandbookPage;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.map.MapTile;
import dev.crawlmode.engine.map.Terrain;
import dev.crawlmode.engine.npc.Belongings;
import dev.crawlmode.engine.npc.NpcService;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.npc.Tips;
import dev.crawlmode.engine.party.PartyOrder;
import dev.crawlmode.engine.pet.PetRules;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.trade.ShopRules;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

final class RichCrawl {
    static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final UUID CLEO = UUID.fromString("00000000-0000-0000-0000-000000000003");
    static final UUID DAN = UUID.fromString("00000000-0000-0000-0000-000000000004");
    static final UUID EVE = UUID.fromString("00000000-0000-0000-0000-000000000005");
    static final UUID FAY = UUID.fromString("00000000-0000-0000-0000-000000000006");
    static final DoorPos DOOR = new DoorPos(3, 5, 65, 7, DoorFacing.SOUTH);
    static final String SPELL = "borrowed_hounds";
    static final String TRADER = "madam_pica";
    static final int SECOND = Clock.TICKS_PER_SECOND;
    private static final String GUIDE = "wick";
    private static final int RICH = 10_000;

    private RichCrawl() {}

    private static StringReader file(String path) {
        return new StringReader(DataFile.read(path).text());
    }

    static CrawlEngine engine(Clock clock) {
        return engine(clock, EliminationConfig.DEFAULT);
    }

    static CrawlEngine engine(Clock clock, EliminationConfig elimination) {
        Arsenal arsenal = Arsenal.shipped();
        Npcs npcs = Npcs.shipped();
        CrawlEngine engine = new CrawlEngine(clock, CrawlConfig.DEFAULT, topic -> Optional.of(new HostLine(topic, topic)),
                LootTables.shipped(), bound -> 0, elimination, SafeRoomRules.load(file("/data/crawlmode/saferoom/rules.txt")))
                .withAchievements(Achievements.shipped())
                .withProgression(ProgressionRules.load(file("/data/crawlmode/progression/progression.txt")))
                .withSpells(SpellRules.shipped())
                .withAudience(AudienceRules.load(file("/data/crawlmode/audience/audience.txt")))
                .withCallings(CallingRules.shipped())
                .withRescue(arsenal.power(SetPower.Rescue.class))
                .withFeats(new FeatLog(arsenal))
                .withNpcs(new NpcService(npcs, Tips.shipped(), ShopRules.shipped(npcs)))
                .withPets(PetRules.shipped())
                .withHandbook(List.of(new HandbookPage("Welcome", List.of())));
        engine.handle(new Event.SafeRoomDoorsPlanned(DOOR.floor(), List.of(DOOR)));
        engine.handle(new Event.FloorSurveyed(DOOR.floor(),
                List.of(new MapTile(new CellPos(0, 0), Collections.nCopies(MapTile.COLUMNS, Terrain.FLOOR)))));
        return engine;
    }

    static CrawlEngine play(FakeClock clock) {
        clock.advance(SECOND);
        CrawlEngine engine = engine(clock);
        engine.handle(new Event.CrawlerJoined(DAN));
        engine.handle(new Event.CrawlerJoined(EVE));
        clock.advance(CrawlConfig.DEFAULT.apocalypseDelayTicks() - CrawlConfig.DEFAULT.warningLeadTicks());
        engine.tick();
        engine.handle(new Event.CrawlerNamed(DAN, "Dan"));
        engine.handle(new Event.CrawlerNamed(EVE, "Eve"));
        engine.handle(new Event.PartyOrdered(DAN, new PartyOrder.Found("Latchkeys")));
        engine.handle(new Event.PartyOrdered(DAN, new PartyOrder.Invite("Eve", Set.of())));
        engine.handle(new Event.PartyOrdered(EVE, new PartyOrder.Accept("")));
        engine.handle(new Event.PartyOrdered(EVE, new PartyOrder.Leave()));
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.FloorChosen(EVE, 9));
        engine.handle(new Event.FloorChosen(DAN, 9));
        List<UUID> latecomers = List.of(ANA, BEN, CLEO, FAY);
        latecomers.forEach(crawler -> engine.handle(new Event.CrawlerJoined(crawler)));
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        engine.handle(new Event.StairwellUsed(EVE));
        for (UUID crawler : latecomers) {
            engine.handle(new Event.FloorChosen(crawler, DOOR.floor()));
            engine.handle(new Event.CrawlerArrived(crawler));
        }
        engine.handle(new Event.CrawlerNamed(ANA, "Ana"));
        engine.handle(new Event.PartyOrdered(DAN, new PartyOrder.Invite("Ana", Set.of(ANA))));
        engine.handle(new Event.CrawlerNamed(CLEO, "Cleo"));
        engine.handle(new Event.PartyOrdered(DAN, new PartyOrder.Invite("Cleo", Set.of(CLEO))));
        engine.handle(new Event.PartyOrdered(CLEO, new PartyOrder.Decline("")));
        engine.handle(new Event.CrawlerDied(DAN));
        engine.handle(new Event.CallingGranted(ANA, "scene_stealer"));
        engine.handle(new Event.CallingGranted(CLEO, "unlicensed_boxer"));
        engine.handle(new Event.CallingGranted(FAY, "encore_addict"));
        engine.handle(new Event.CallingGranted(FAY, "support_act"));
        engine.handle(new Event.FloorSkipped(OptionalInt.of(8)));
        deedsOf(engine, ANA);
        deedsOf(engine, FAY);
        engine.punch(CLEO);
        engine.handle(new Event.SafeRoomDoorUsed(CLEO, DOOR));
        engine.handle(new Event.BuffetUsed(CLEO));
        engine.handle(new Event.CrawlerNamed(BEN, "Ben"));
        engine.handle(new Event.PartyOrdered(BEN, new PartyOrder.Found("Doormats")));
        engine.handle(new Event.PartyOrdered(BEN, new PartyOrder.Invite("Cleo", Set.of(CLEO))));
        engine.handle(new Event.PartyOrdered(CLEO, new PartyOrder.Accept("Doormats")));
        engine.handle(new Event.SafeRoomChosen(BEN, DOOR, CLEO));
        engine.handle(new Event.NpcTalkedTo(CLEO, GUIDE, Belongings.NONE));
        engine.handle(new Event.NpcTalkedTo(CLEO, TRADER, Belongings.NONE));
        engine.handle(new Event.OfferChosen(CLEO, 0, RICH, Set.of(TRADER)));
        engine.handle(new Event.OfferChosen(CLEO, 1, RICH, Set.of(TRADER)));
        engine.handle(new Event.LootBoxOpened(CLEO, LootTier.GOLD));
        clock.advance(SECOND);
        engine.tick();
        clock.advance(3);
        engine.tick();
        return engine;
    }

    private static void deedsOf(CrawlEngine engine, UUID crawler) {
        engine.handle(new Event.CrawlerMoved(crawler, DOOR.x(), DOOR.z()));
        engine.handle(new Event.StairwellAidUsed(crawler, "fragment_map", 5, 5,
                List.of(new Stairwell(new CellPos(4, 4), 70, 65, 70)), 1));
        engine.handle(new Event.SpellTomeRead(crawler, "spite_bolt"));
        engine.handle(new Event.SpellTomeRead(crawler, SPELL));
        engine.handle(new Event.SpellChosen(crawler, SPELL));
        engine.handle(new Event.SpellCastAsked(crawler));
        engine.handle(new Event.SpellResolved(crawler, SPELL, true));
        engine.handle(new Event.MobKilled(crawler, Rank.GRUNT));
        engine.handle(new Event.StatPointsSpent(crawler, "wits", 2));
        engine.handle(new Event.Counted(crawler, "jump"));
        engine.handle(new Event.KillSeen(crawler, KillStyle.EXPLOSION, 0.2));
        engine.handle(new Event.KilledWith(crawler, "crawlmode:grudgekeeper"));
        engine.handle(new Event.CrawlerHurt(crawler, 0.1, true));
        engine.handle(new Event.BossKilled(crawler, LootTier.GOLD, 40, 40, List.of(), Set.of(), BossKind.AREA));
        engine.handle(new Event.LootBoxGranted(crawler, LootTier.GOLD, LootSource.BOSS_KILL));
        engine.handle(new Event.PetEggUsed(crawler));
        engine.handle(new Event.PetDowned(crawler));
        engine.rescue(crawler, 4);
    }

    static CrawlSave save(CrawlEngine engine, Clock clock) {
        Fallen fallen = new Fallen();
        fallen.died(Set.of(Fallen.tag(new CellPos(-1, 2), 1)));
        return new CrawlSave(clock.nowTicks(), engine.snapshot(),
                Map.of(1, new FloorTraces(new BossEncounter.Snapshot(Set.of("tunnel_gang"), Set.of(new BossEncounter.Warning(ANA, 7))),
                        fallen.snapshot())));
    }

    static void everyoneLeaves(CrawlEngine engine) {
        Stream.of(ANA, BEN, CLEO, DAN, EVE, FAY).forEach(crawler -> engine.handle(new Event.CrawlerLeft(crawler)));
    }

    static List<String> playOn(CrawlEngine engine, FakeClock clock) {
        List<String> told = new ArrayList<>();
        tell(told, Stream.of(FAY, EVE, DAN, CLEO, BEN, ANA)
                .flatMap(crawler -> engine.handle(new Event.CrawlerJoined(crawler)).stream()).distinct().toList());
        for (int second = 0; second < 9 * 60; second++) {
            clock.advance(SECOND);
            tell(told, engine.tick());
            if (second % 20 == 0) {
                for (UUID crawler : List.of(ANA, CLEO, FAY)) {
                    tell(told, deedsAgain(engine, crawler));
                    told.add("rescued " + engine.rescue(crawler, 4));
                    told.add("punch " + engine.punch(crawler));
                }
            }
            if (second == 60) {
                tell(told, engine.handle(new Event.SafeRoomExited(CLEO)));
                tell(told, engine.handle(new Event.StairwellUsed(CLEO)));
            }
        }
        return told;
    }

    private static List<Effect> deedsAgain(CrawlEngine engine, UUID crawler) {
        return Stream.of(new Event.SpellCastAsked(crawler), new Event.SpellResolved(crawler, SPELL, true),
                        new Event.SpellTomeRead(crawler, SPELL), new Event.CrawlerMoved(crawler, 9, 9), new Event.BuffetUsed(crawler),
                        new Event.NpcTalkedTo(crawler, GUIDE, Belongings.NONE), new Event.NpcTalkedTo(crawler, TRADER, Belongings.NONE),
                        new Event.OfferChosen(crawler, 0, RICH, Set.of(TRADER)),
                        new Event.OfferChosen(crawler, 1, RICH, Set.of(TRADER)), new Event.MobKilled(crawler, Rank.ELITE),
                        new Event.KillSeen(crawler, KillStyle.WEAPON, 0.5), new Event.Counted(crawler, "jump"),
                        new Event.KilledWith(crawler, "crawlmode:grudgekeeper"), new Event.PetEggUsed(crawler),
                        new Event.CrawlerArrived(crawler), new Event.LootBoxGranted(crawler, LootTier.COPPER, LootSource.ACHIEVEMENT))
                .flatMap(event -> engine.handle(event).stream()).toList();
    }

    private static void tell(List<String> told, List<Effect> effects) {
        told.addAll(effects.stream().map(Object::toString).sorted().toList());
    }
}
