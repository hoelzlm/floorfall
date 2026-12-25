package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.Triggers;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.magic.Refusal;
import dev.crawlmode.engine.magic.Spellcasting;
import dev.crawlmode.engine.progression.Progression;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

public final class Callings implements Saved<Callings.Snapshot> {
    private static final String OFFER_TOPIC = "calling.offer";
    private static final String CHOSEN_TOPIC = "calling.chosen";
    private static final String HOST_PICKED_TOPIC = "calling.host-picked";
    private static final String GROWS_TOPIC = "calling.grows";
    private static final String GROWN_TOPIC = "calling.grown";
    private static final String HOST_GREW_TOPIC = "calling.host-grew";
    private static final int TWO_AT_ONCE = Clock.ticks(1);
    private static final String JUMP = "jump";
    private static final String IMPROVEMENT_PLACEHOLDER = "{improvement}";
    private static final String CALLING_PLACEHOLDER = "{calling}";
    private static final String REASON_PLACEHOLDER = "{reason}";

    private sealed interface Stage {
        record Filming() implements Stage {}

        record Choosing(List<CallingOffer> offers, int ticksLeft) implements Stage {}

        sealed interface Working extends Stage {
            Calling calling();

            Passive passive();
        }

        record Called(Calling calling) implements Working {
            @Override
            public Passive passive() {
                return calling.passive();
            }
        }

        record Growing(Calling calling, int ticksLeft) implements Working {
            @Override
            public Passive passive() {
                return calling.passive();
            }
        }

        record Grown(Calling calling, Improvement improvement) implements Working {
            @Override
            public Passive passive() {
                return improvement.passive();
            }
        }
    }

    private record SavedStage(List<CallingOffer> offers, int ticksLeft, String calling, String improvement) {}

    private record SavedCareer(Footage.Snapshot footage, SavedStage stage, int floor, List<Long> kills, int punches, long lastPunch,
            long spellUntil) {}

    public record Snapshot(Map<UUID, SavedCareer> byCrawler, long lastTick) {
        public static final Snapshot NONE = new Snapshot(Map.of(), 0);

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private static final class Career {
        private final Footage footage = new Footage();
        private Stage stage = new Stage.Filming();
        private int floor;
        private boolean changed;
        private final Deque<Long> kills = new ArrayDeque<>();
        private int punches;
        private long lastPunch;
        private long spellUntil;
    }

    private final CallingRules rules;
    private final Clock clock;
    private final IntUnaryOperator pick;
    private final Progression progression;
    private final Spellcasting spellcasting;
    private final Map<UUID, Career> byCrawler = new LinkedHashMap<>();
    private final Set<UUID> present = new LinkedHashSet<>();
    private final Set<UUID> cleared = new LinkedHashSet<>();
    private long lastTick;

    public Callings(CallingRules rules, Clock clock, IntUnaryOperator pick, Progression progression, Spellcasting spellcasting) {
        rules.requireSpells(spellcasting.rules());
        this.rules = rules;
        this.clock = clock;
        this.pick = pick;
        this.progression = progression;
        this.spellcasting = spellcasting;
        this.lastTick = clock.nowTicks();
    }

    public void begin(UUID crawler) {
        cleared.remove(crawler);
        byCrawler.computeIfAbsent(crawler, id -> new Career());
    }

    public void end(UUID crawler) {
        byCrawler.remove(crawler);
        cleared.add(crawler);
    }

    public void endAll() {
        List.copyOf(byCrawler.keySet()).forEach(this::end);
    }

    public void joined(UUID crawler) {
        present.add(crawler);
        showAgain(crawler);
    }

    public void left(UUID crawler) {
        present.remove(crawler);
    }

    public void showAgain(UUID crawler) {
        Career career = byCrawler.get(crawler);
        if (career == null) {
            cleared.add(crawler);
        } else {
            career.changed = true;
        }
    }

    public List<Effect> arrive(UUID crawler, int floor, HostLineSource host) {
        Career career = byCrawler.get(crawler);
        if (career == null) {
            return List.of();
        }
        career.floor = floor;
        return switch (career.stage) {
            case Stage.Filming ignored when floor >= rules.floor() -> offer(crawler, career, host);
            case Stage.Called called -> grow(crawler, career, called.calling(), host);
            case Stage.Filming ignored -> List.of();
            case Stage.Choosing ignored -> List.of();
            case Stage.Growing ignored -> List.of();
            case Stage.Grown ignored -> List.of();
        };
    }

    private List<Effect> offer(UUID crawler, Career career, HostLineSource host) {
        List<CallingOffer> offers = rules.offersFor(career.footage, pick);
        career.stage = new Stage.Choosing(offers, rules.ticksToChoose());
        career.changed = true;
        return said(host, OFFER_TOPIC, crawler, offers.getFirst());
    }

    private List<Effect> grow(UUID crawler, Career career, Calling calling, HostLineSource host) {
        if (career.floor < rules.growsOn()) {
            return List.of();
        }
        career.stage = new Stage.Growing(calling, rules.ticksToChoose());
        career.changed = true;
        return said(host, GROWS_TOPIC, crawler, Map.of(CALLING_PLACEHOLDER, calling.name()));
    }

    public List<Effect> choose(UUID crawler, String id, HostLineSource host) {
        Career career = byCrawler.get(crawler);
        if (career == null) {
            return List.of();
        }
        return switch (career.stage) {
            case Stage.Choosing choosing -> choosing.offers().stream().filter(offer -> offer.calling().equals(id)).findFirst()
                    .map(offer -> call(crawler, career, offer, CHOSEN_TOPIC, host)).orElse(List.of());
            case Stage.Growing growing -> improve(crawler, career, growing.calling(), id, host);
            case Stage.Filming ignored -> List.of();
            case Stage.Called ignored -> List.of();
            case Stage.Grown ignored -> List.of();
        };
    }

    public List<Effect> grant(UUID crawler, String id, HostLineSource host) {
        Career career = byCrawler.get(crawler);
        if (career == null) {
            return List.of();
        }
        return switch (career.stage) {
            case Stage.Filming ignored -> grantCalling(crawler, career, id, host);
            case Stage.Choosing ignored -> grantCalling(crawler, career, id, host);
            case Stage.Called called -> improve(crawler, career, called.calling(), id, host);
            case Stage.Growing growing -> improve(crawler, career, growing.calling(), id, host);
            case Stage.Grown ignored -> List.of();
        };
    }

    private List<Effect> grantCalling(UUID crawler, Career career, String id, HostLineSource host) {
        return rules.find(id).map(found -> call(crawler, career, new CallingOffer(id, found.reason(career.footage)),
                CHOSEN_TOPIC, host)).orElse(List.of());
    }

    private List<Effect> improve(UUID crawler, Career career, Calling calling, String id, HostLineSource host) {
        return calling.improvement(id).map(improvement -> improve(crawler, career, calling, improvement, GROWN_TOPIC, host))
                .orElse(List.of());
    }

    private List<Effect> improve(UUID crawler, Career career, Calling calling, Improvement improvement, String topic,
            HostLineSource host) {
        career.stage = new Stage.Grown(calling, improvement);
        career.changed = true;
        List<Effect> effects = new ArrayList<>(said(host, topic, crawler,
                Map.of(CALLING_PLACEHOLDER, calling.name(), IMPROVEMENT_PLACEHOLDER, improvement.name())));
        effects.add(new Effect.CallingGrows(crawler, calling.id(), improvement.id()));
        return effects;
    }

    public List<Effect> tick(HostLineSource host) {
        int passed = (int) (clock.nowTicks() - lastTick);
        lastTick = clock.nowTicks();
        List<Effect> effects = new ArrayList<>();
        byCrawler.forEach((crawler, career) -> {
            if (present.contains(crawler)) {
                effects.addAll(wait(crawler, career, passed, host));
            }
        });
        return effects;
    }

    private List<Effect> wait(UUID crawler, Career career, int passed, HostLineSource host) {
        switch (career.stage) {
            case Stage.Choosing choosing when choosing.ticksLeft() <= passed -> {
                return call(crawler, career, choosing.offers().getFirst(), HOST_PICKED_TOPIC, host);
            }
            case Stage.Growing growing when growing.ticksLeft() <= passed -> {
                List<Improvement> choice = growing.calling().improvements();
                return improve(crawler, career, growing.calling(), choice.get(pick.applyAsInt(choice.size())), HOST_GREW_TOPIC, host);
            }
            case Stage.Choosing choosing -> career.stage = new Stage.Choosing(choosing.offers(), choosing.ticksLeft() - passed);
            case Stage.Growing growing -> career.stage = new Stage.Growing(growing.calling(), growing.ticksLeft() - passed);
            case Stage.Filming ignored -> { }
            case Stage.Called ignored -> { }
            case Stage.Grown ignored -> { }
        }
        return List.of();
    }

    private List<Effect> call(UUID crawler, Career career, CallingOffer offer, String topic, HostLineSource host) {
        Calling calling = rules.find(offer.calling()).orElseThrow();
        career.stage = new Stage.Called(calling);
        career.changed = true;
        progression.boost(crawler, calling.stats(), Map.of());
        List<Effect> effects = new ArrayList<>(said(host, topic, crawler, offer));
        effects.add(new Effect.CallingBegins(crawler, calling.id()));
        switch (calling.gift()) {
            case Gift.Items gift -> effects.add(new Effect.GrantLoot(crawler, LootTier.GOLD, gift.items()));
            case Gift.Spell gift -> spellcasting.readTome(crawler, gift.id()).stream()
                    .filter(effect -> !(effect instanceof Effect.TomeStudied)).forEach(effects::add);
        }
        effects.addAll(grow(crawler, career, calling, host));
        return effects;
    }

    private List<Effect> said(HostLineSource host, String topic, UUID crawler, CallingOffer offer) {
        return said(host, topic, crawler, Map.of(CALLING_PLACEHOLDER, rules.find(offer.calling()).orElseThrow().name(),
                REASON_PLACEHOLDER, offer.reason()));
    }

    private static List<Effect> said(HostLineSource host, String topic, UUID crawler, Map<String, String> words) {
        return host.lineFor(topic).map(line -> {
            String text = line.text();
            for (Map.Entry<String, String> word : words.entrySet()) {
                text = text.replace(word.getKey(), word.getValue());
            }
            return List.<Effect>of(new Effect.HostSays(crawler, new HostLine(line.topic(), text)));
        }).orElse(List.of());
    }

    public void film(Event event) {
        switch (event) {
            case Event.KillSeen seen -> {
                film(seen.crawler(), Deed.KILL);
                filmTwoAtOnce(seen.crawler());
                switch (seen.style()) {
                    case EXPLOSION -> film(seen.crawler(), Deed.EXPLOSION_KILL);
                    case BARE_HANDS -> film(seen.crawler(), Deed.BARE_KILL);
                    case SPELL -> film(seen.crawler(), Deed.SPELL_KILL);
                    case WEAPON -> { }
                }
            }
            case Event.KilledWith with -> {
                if (rules.isRanged(with.weapon())) {
                    film(with.crawler(), Deed.RANGED_KILL);
                }
                filmWeapon(with.crawler(), with.weapon());
            }
            case Event.SpellResolved resolved when resolved.tookHold() -> {
                film(resolved.crawler(), Deed.SPELL_CAST);
                rememberSpell(resolved.crawler());
            }
            case Event.Counted counted when counted.kind().equals(JUMP) -> film(counted.crawler(), Deed.JUMP);
            case Event.MobKilled killed when killed.rank() != Rank.GRUNT -> film(killed.crawler(), Deed.ELITE_KILL);
            case Event.BossKilled killed -> film(killed.crawler(), Deed.BOSS_KILL);
            case Event.NpcTalkedTo talked -> film(talked.crawler(), Deed.TALK);
            case Event.Filmed filmed -> film(filmed.crawler(), filmed.deed());
            case Event.Counted counted when counted.kind().equals(Triggers.MEAL) -> film(counted.crawler(), Deed.MEAL);
            case Event.CrawlerHurt hurt -> hurt(hurt);
            default -> { }
        }
    }

    public void film(List<Effect> effects) {
        for (Effect effect : effects) {
            switch (effect) {
                case Effect.HandGoods goods -> film(goods.crawler(), Deed.PURCHASE);
                case Effect.OpenSponsorCrate open -> film(open.crawler(), Deed.SPONSOR_CRATE);
                case Effect.LootBoxOpening opening -> film(opening.crawler(), Deed.UNBOXING);
                case Effect.SpellRefused refused when refused.reason() == Refusal.NOT_ENOUGH_MANA ->
                        film(refused.crawler(), Deed.OUT_OF_MANA);
                default -> { }
            }
        }
    }

    private void filmTwoAtOnce(UUID crawler) {
        Career career = byCrawler.get(crawler);
        if (career != null && career.footage.isSecondKill(clock.nowTicks(), TWO_AT_ONCE)) {
            career.footage.add(Deed.DOUBLE_KILL);
        }
    }

    private void filmWeapon(UUID crawler, String weapon) {
        Career career = byCrawler.get(crawler);
        if (career != null && career.footage.isNewWeapon(weapon)) {
            career.footage.add(Deed.WEAPON_KIND);
        }
    }

    private void rememberSpell(UUID crawler) {
        Career career = byCrawler.get(crawler);
        if (career != null && passive(crawler).orElse(null) instanceof Passive.Encore encore && encore.after() > 0) {
            career.spellUntil = clock.nowTicks() + Clock.ticks(encore.after());
        }
    }

    public void filmSilly(UUID crawler) {
        film(crawler, Deed.SILLY);
    }

    public void filmRoom(UUID crawler, int floor, CellPos room) {
        Career career = byCrawler.get(crawler);
        if (career != null && career.footage.isNewRoom(floor, room)) {
            career.footage.add(Deed.ROOM);
        }
    }

    private void film(UUID crawler, Deed deed) {
        Career career = byCrawler.get(crawler);
        if (career != null) {
            career.footage.add(deed);
        }
    }

    private void hurt(Event.CrawlerHurt hurt) {
        Career career = byCrawler.get(hurt.crawler());
        if (career == null || hurt.healthShare() <= 0) {
            return;
        }
        career.footage.add(Deed.HIT);
        if (hurt.byOwnBlast()) {
            career.footage.add(Deed.OWN_BLAST);
        }
        if (hurt.healthShare() <= rules.closeCallShare()) {
            closeCall(career);
        }
    }

    public void filmRescue(UUID crawler) {
        Career career = byCrawler.get(crawler);
        if (career != null) {
            closeCall(career);
        }
    }

    private void closeCall(Career career) {
        if (career.footage.isNewCloseCall(clock.nowTicks(), rules.closeCallTicks())) {
            career.footage.add(Deed.CLOSE_CALL);
        }
    }

    public List<Effect> killed(UUID crawler, KillStyle style) {
        Career career = byCrawler.get(crawler);
        if (career == null || !(career.stage instanceof Stage.Working working)
                || !(working.passive() instanceof Passive.RewardsKills passive)) {
            return List.of();
        }
        boolean strikes = switch (passive) {
            case Passive.Encore encore -> (style == KillStyle.SPELL || clock.nowTicks() <= career.spellUntil) && encore(crawler, encore);
            case Passive.Pack ignored -> true;
            case Passive.Showtime show -> isShow(career, show);
        };
        return strikes ? List.of(new Effect.PassiveStrikes(crawler, working.calling(), passive)) : List.of();
    }

    private boolean encore(UUID crawler, Passive.Encore encore) {
        spellcasting.hasten(crawler, encore.cools(), clock.nowTicks());
        progression.restoreMana(crawler, encore.mana());
        return true;
    }

    private boolean isShow(Career career, Passive.Showtime show) {
        long now = clock.nowTicks();
        career.kills.removeIf(at -> now - at > Clock.ticks(show.within()));
        career.kills.add(now);
        if (career.kills.size() < show.kills()) {
            return false;
        }
        career.kills.clear();
        return true;
    }

    public Optional<Punch> punch(UUID crawler) {
        Career career = byCrawler.get(crawler);
        if (career == null || !(passive(crawler).orElse(null) instanceof Passive.Combo combo)) {
            return Optional.empty();
        }
        long now = clock.nowTicks();
        boolean inARow = now - career.lastPunch <= Clock.ticks(combo.seconds());
        career.punches = inARow ? career.punches % combo.every() + 1 : 1;
        career.lastPunch = now;
        return Optional.of(new Punch(career.punches, combo.power(), career.punches == combo.every() ? combo.finish() : 1));
    }

    public Optional<String> name(UUID crawler) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(career -> career.stage)
                .map(stage -> stage instanceof Stage.Working working ? working.calling().name() : null);
    }

    public Optional<Passive> passive(UUID crawler) {
        Career career = byCrawler.get(crawler);
        return career != null && career.stage instanceof Stage.Working working ? Optional.of(working.passive()) : Optional.empty();
    }

    public boolean isChoosing(UUID crawler) {
        Career career = byCrawler.get(crawler);
        return present.contains(crawler) && career != null
                && (career.stage instanceof Stage.Choosing || career.stage instanceof Stage.Growing);
    }

    public List<Effect> updates() {
        List<Effect> effects = new ArrayList<>();
        cleared.forEach(crawler -> effects.add(new Effect.ShowCalling(crawler, new CallingView.None())));
        cleared.clear();
        byCrawler.forEach((crawler, career) -> {
            if (career.changed) {
                career.changed = false;
                effects.add(new Effect.ShowCalling(crawler, viewOf(career.stage)));
            }
        });
        return effects;
    }

    private static CallingView viewOf(Stage stage) {
        return switch (stage) {
            case Stage.Filming ignored -> new CallingView.None();
            case Stage.Choosing choosing -> new CallingView.Choosing(choosing.offers(), choosing.ticksLeft());
            case Stage.Called called -> new CallingView.Called(called.calling().id());
            case Stage.Growing growing -> new CallingView.Growing(growing.calling().id(), growing.ticksLeft());
            case Stage.Grown grown -> new CallingView.Grown(grown.calling().id(), grown.improvement().id());
        };
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedCareer> careers = new HashMap<>();
        byCrawler.forEach((crawler, career) -> careers.put(crawler, new SavedCareer(career.footage.snapshot(), saved(career.stage),
                career.floor, List.copyOf(career.kills), career.punches, career.lastPunch, career.spellUntil)));
        return new Snapshot(careers, lastTick);
    }

    private static SavedStage saved(Stage stage) {
        return switch (stage) {
            case Stage.Filming ignored -> new SavedStage(List.of(), 0, "", "");
            case Stage.Choosing choosing -> new SavedStage(choosing.offers(), choosing.ticksLeft(), "", "");
            case Stage.Called called -> new SavedStage(List.of(), 0, called.calling().id(), "");
            case Stage.Growing growing -> new SavedStage(List.of(), growing.ticksLeft(), growing.calling().id(), "");
            case Stage.Grown grown -> new SavedStage(List.of(), 0, grown.calling().id(), grown.improvement().id());
        };
    }

    @Override
    public void restore(Snapshot snapshot) {
        lastTick = snapshot.lastTick();
        byCrawler.clear();
        snapshot.byCrawler().forEach((crawler, saved) -> {
            Career career = new Career();
            career.footage.restore(saved.footage());
            career.stage = stageOf(saved.stage());
            career.floor = saved.floor();
            career.spellUntil = saved.spellUntil();
            career.kills.addAll(saved.kills());
            career.punches = saved.punches();
            career.lastPunch = saved.lastPunch();
            byCrawler.put(crawler, career);
        });
    }

    private Stage stageOf(SavedStage saved) {
        if (!saved.calling().isEmpty()) {
            Calling calling = rules.find(saved.calling()).orElseThrow();
            if (!saved.improvement().isEmpty()) {
                return new Stage.Grown(calling, calling.improvement(saved.improvement()).orElseThrow());
            }
            return saved.ticksLeft() > 0 ? new Stage.Growing(calling, saved.ticksLeft()) : new Stage.Called(calling);
        }
        saved.offers().forEach(offer -> rules.find(offer.calling()).orElseThrow());
        return saved.offers().isEmpty() ? new Stage.Filming() : new Stage.Choosing(saved.offers(), saved.ticksLeft());
    }
}
