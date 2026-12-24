package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.Triggers;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.floorgen.CellPos;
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
    private static final String CALLING_PLACEHOLDER = "{calling}";
    private static final String REASON_PLACEHOLDER = "{reason}";

    private sealed interface Stage {
        record Filming() implements Stage {}

        record Choosing(List<CallingOffer> offers, int ticksLeft) implements Stage {}

        record Called(Calling calling) implements Stage {}
    }

    private record SavedStage(List<CallingOffer> offers, int ticksLeft, String calling) {}

    private record SavedCareer(Footage.Snapshot footage, SavedStage stage, List<Long> kills, int punches, long lastPunch) {}

    public record Snapshot(Map<UUID, SavedCareer> byCrawler, long lastTick) {
        public static final Snapshot NONE = new Snapshot(Map.of(), 0);

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private static final class Career {
        private final Footage footage = new Footage();
        private Stage stage = new Stage.Filming();
        private boolean changed;
        private final Deque<Long> kills = new ArrayDeque<>();
        private int punches;
        private long lastPunch;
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
        if (career == null || floor < rules.floor() || !(career.stage instanceof Stage.Filming)) {
            return List.of();
        }
        List<CallingOffer> offers = rules.offersFor(career.footage, pick);
        career.stage = new Stage.Choosing(offers, rules.ticksToChoose());
        career.changed = true;
        return said(host, OFFER_TOPIC, crawler, offers.getFirst());
    }

    public List<Effect> choose(UUID crawler, String calling, HostLineSource host) {
        Career career = byCrawler.get(crawler);
        if (career == null || !(career.stage instanceof Stage.Choosing choosing)) {
            return List.of();
        }
        return choosing.offers().stream().filter(offer -> offer.calling().equals(calling)).findFirst()
                .map(offer -> call(crawler, career, offer, CHOSEN_TOPIC, host)).orElse(List.of());
    }

    public List<Effect> grant(UUID crawler, String calling, HostLineSource host) {
        Career career = byCrawler.get(crawler);
        if (career == null || career.stage instanceof Stage.Called) {
            return List.of();
        }
        return rules.find(calling).map(found -> call(crawler, career, new CallingOffer(calling, found.reason(career.footage)),
                CHOSEN_TOPIC, host)).orElse(List.of());
    }

    public List<Effect> tick(HostLineSource host) {
        int passed = (int) (clock.nowTicks() - lastTick);
        lastTick = clock.nowTicks();
        List<Effect> effects = new ArrayList<>();
        byCrawler.forEach((crawler, career) -> {
            if (!present.contains(crawler) || !(career.stage instanceof Stage.Choosing choosing)) {
                return;
            }
            int left = choosing.ticksLeft() - passed;
            if (left > 0) {
                career.stage = new Stage.Choosing(choosing.offers(), left);
            } else {
                effects.addAll(call(crawler, career, choosing.offers().getFirst(), HOST_PICKED_TOPIC, host));
            }
        });
        return effects;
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
        return effects;
    }

    private List<Effect> said(HostLineSource host, String topic, UUID crawler, CallingOffer offer) {
        String name = rules.find(offer.calling()).orElseThrow().name();
        return host.lineFor(topic).map(line -> List.<Effect>of(new Effect.HostSays(crawler, new HostLine(line.topic(),
                line.text().replace(CALLING_PLACEHOLDER, name).replace(REASON_PLACEHOLDER, offer.reason()))))).orElse(List.of());
    }

    public void film(Event event) {
        switch (event) {
            case Event.KillSeen seen -> {
                film(seen.crawler(), Deed.KILL);
                switch (seen.style()) {
                    case EXPLOSION -> film(seen.crawler(), Deed.EXPLOSION_KILL);
                    case BARE_HANDS -> film(seen.crawler(), Deed.BARE_KILL);
                    case WEAPON, SPELL -> { }
                }
            }
            case Event.KilledWith with when rules.isRanged(with.weapon()) -> film(with.crawler(), Deed.RANGED_KILL);
            case Event.SpellResolved resolved when resolved.tookHold() -> film(resolved.crawler(), Deed.SPELL_CAST);
            case Event.Counted counted when counted.kind().equals(Triggers.MEAL) -> film(counted.crawler(), Deed.MEAL);
            case Event.CrawlerHurt hurt -> hurt(hurt);
            default -> { }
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
        if (career == null || !(career.stage instanceof Stage.Called called)) {
            return List.of();
        }
        boolean strikes = switch (called.calling().passive()) {
            case Passive.Encore encore -> style == KillStyle.SPELL && encore(crawler, encore);
            case Passive.Pack ignored -> true;
            case Passive.Showtime show -> isShow(career, show);
            case Passive.Cannonball ignored -> false;
            case Passive.ChainBurst ignored -> false;
            case Passive.Combo ignored -> false;
            case Passive.Unseen ignored -> false;
            case Passive.Defiance ignored -> false;
            case Passive.Ricochet ignored -> false;
            case Passive.Belch ignored -> false;
        };
        return strikes ? List.of(new Effect.PassiveStrikes(crawler, called.calling())) : List.of();
    }

    private boolean encore(UUID crawler, Passive.Encore encore) {
        spellcasting.readyAll(crawler);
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

    public Optional<Passive> passive(UUID crawler) {
        Career career = byCrawler.get(crawler);
        return career != null && career.stage instanceof Stage.Called called
                ? Optional.of(called.calling().passive()) : Optional.empty();
    }

    public boolean isChoosing(UUID crawler) {
        Career career = byCrawler.get(crawler);
        return present.contains(crawler) && career != null && career.stage instanceof Stage.Choosing;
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
        };
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedCareer> careers = new HashMap<>();
        byCrawler.forEach((crawler, career) -> careers.put(crawler, new SavedCareer(career.footage.snapshot(), saved(career.stage),
                List.copyOf(career.kills), career.punches, career.lastPunch)));
        return new Snapshot(careers, lastTick);
    }

    private static SavedStage saved(Stage stage) {
        return switch (stage) {
            case Stage.Filming ignored -> new SavedStage(List.of(), 0, "");
            case Stage.Choosing choosing -> new SavedStage(choosing.offers(), choosing.ticksLeft(), "");
            case Stage.Called called -> new SavedStage(List.of(), 0, called.calling().id());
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
            career.kills.addAll(saved.kills());
            career.punches = saved.punches();
            career.lastPunch = saved.lastPunch();
            byCrawler.put(crawler, career);
        });
    }

    private Stage stageOf(SavedStage saved) {
        if (!saved.calling().isEmpty()) {
            return new Stage.Called(rules.find(saved.calling()).orElseThrow());
        }
        saved.offers().forEach(offer -> rules.find(offer.calling()).orElseThrow());
        return saved.offers().isEmpty() ? new Stage.Filming() : new Stage.Choosing(saved.offers(), saved.ticksLeft());
    }
}
