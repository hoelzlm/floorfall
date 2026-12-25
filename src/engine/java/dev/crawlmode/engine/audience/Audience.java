package dev.crawlmode.engine.audience;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.finale.Reaction;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public final class Audience implements Saved<Audience.Snapshot> {
    private static final double SECONDS_PER_MINUTE = 60;
    private static final String BORED = "bored";
    private static final String MILESTONE = "milestone";

    private record Repeats(double count, long at) {}

    private record SavedGift(String sponsor, LootTier tier) {}

    private record SavedFollowing(double viewers, double idleSeconds, long lastGain, long lastAudienceLine, long lastOtherLine,
            int milestonesReached, Map<Moment, Repeats> repeats, List<Long> recentKills, Set<String> weapons,
            Map<String, Double> wonForSponsor, Map<String, Integer> gifts, List<SavedGift> onTheWay) {}

    public record Snapshot(Map<UUID, SavedFollowing> byCrawler, long ticksToSecond, long lastTick) {
        public static final Snapshot NONE = new Snapshot(Map.of(), 0, 0);

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private record Fallen(SponsorGift gift, int floor) {}

    private static final class Following {
        private double viewers;
        private double idleSeconds;
        private long lastGain;
        private long lastAudienceLine;
        private long lastOtherLine;
        private int milestonesReached;
        private String talkingPoint = "";
        private int talkingPointWeight = -1;
        private Reaction reaction;
        private AudienceView shown;
        private final Map<Moment, Repeats> repeats = new EnumMap<>(Moment.class);
        private final Deque<Long> recentKills = new ArrayDeque<>();
        private final Set<String> weapons = new HashSet<>();
        private final Map<Sponsor, Double> wonForSponsor = new HashMap<>();
        private final Map<Sponsor, Integer> gifts = new LinkedHashMap<>();
        private final Deque<SponsorGift> announced = new ArrayDeque<>();
        private final Deque<SponsorGift> onTheWay = new ArrayDeque<>();
        private final Map<UUID, Fallen> crates = new HashMap<>();
    }

    private final AudienceRules rules;
    private final Clock clock;
    private final Stage stage;
    private final Map<UUID, Following> byCrawler = new LinkedHashMap<>();
    private final Set<UUID> cleared = new LinkedHashSet<>();
    private long ticksToSecond;
    private long lastTick;

    public Audience(AudienceRules rules, Clock clock, Stage stage) {
        this.rules = rules;
        this.clock = clock;
        this.stage = stage;
        this.lastTick = clock.nowTicks();
    }

    public void begin(UUID crawler) {
        cleared.remove(crawler);
        byCrawler.computeIfAbsent(crawler, id -> {
            Following following = new Following();
            following.viewers = rules.start();
            following.lastGain = longAgo();
            following.lastAudienceLine = longAgo();
            following.lastOtherLine = longAgo();
            return following;
        });
    }

    public void end(UUID crawler) {
        byCrawler.remove(crawler);
        cleared.add(crawler);
    }

    public void endAll() {
        List.copyOf(byCrawler.keySet()).forEach(this::end);
    }

    public void showAgain(UUID crawler) {
        Following following = byCrawler.get(crawler);
        if (following == null) {
            cleared.add(crawler);
        } else {
            following.shown = null;
        }
    }

    public void killed(UUID crawler, KillStyle style, double healthShare) {
        Following following = byCrawler.get(crawler);
        if (following == null) {
            return;
        }
        win(crawler, Moment.KILL);
        switch (style) {
            case EXPLOSION -> win(crawler, Moment.EXPLOSION_KILL);
            case SPELL -> win(crawler, Moment.SPELL_KILL);
            case WEAPON, BARE_HANDS -> { }
        }
        if (healthShare <= rules.lowHealth()) {
            win(crawler, Moment.CLOSE_KILL);
        }
        long now = clock.nowTicks();
        following.recentKills.removeIf(at -> now - at > Clock.ticks(rules.multiKillSeconds()));
        following.recentKills.add(now);
        if (following.recentKills.size() >= rules.multiKillSize()) {
            following.recentKills.clear();
            win(crawler, Moment.MULTI_KILL);
        }
    }

    public void killedWith(UUID crawler, String weapon) {
        Following following = byCrawler.get(crawler);
        if (following != null && following.weapons.add(weapon)) {
            win(crawler, Moment.NEW_WEAPON);
        }
    }

    public void hurt(UUID crawler, double healthShare, boolean byOwnBlast) {
        if (healthShare <= 0) {
            return;
        }
        if (byOwnBlast) {
            win(crawler, Moment.OWN_BLAST);
        }
        if (healthShare <= rules.lowHealth()) {
            win(crawler, Moment.CLOSE_CALL);
        }
    }

    public void bossKilled(UUID crawler) {
        win(crawler, Moment.BOSS_KILL);
    }

    public void silly(UUID crawler) {
        win(crawler, Moment.SILLY);
    }

    public void crateDropped(UUID crawler, UUID crate) {
        Following following = byCrawler.get(crawler);
        if (following != null && !following.onTheWay.isEmpty()) {
            following.crates.put(crate, new Fallen(following.onTheWay.remove(), stage.floor(crawler)));
        }
    }

    public Optional<SponsorGift> open(UUID crawler, UUID crate) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(following -> {
            recallLeftBehind(crawler, following);
            Fallen found = following.crates.remove(crate);
            return found == null ? null : found.gift();
        });
    }

    private void recallLeftBehind(UUID crawler, Following following) {
        int floor = stage.floor(crawler);
        following.crates.values().removeIf(fallen -> {
            if (fallen.floor() == floor) {
                return false;
            }
            following.onTheWay.add(fallen.gift());
            return true;
        });
    }

    public Optional<AudienceView> view(UUID crawler) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(this::viewOf);
    }

    public List<Effect> tick(Set<UUID> present) {
        long now = clock.nowTicks();
        ticksToSecond += now - lastTick;
        lastTick = now;
        if (ticksToSecond < Clock.TICKS_PER_SECOND) {
            return List.of();
        }
        double seconds = (double) ticksToSecond / Clock.TICKS_PER_SECOND;
        ticksToSecond = 0;
        List<Effect> effects = new ArrayList<>();
        byCrawler.forEach((crawler, following) -> {
            if (present.contains(crawler)) {
                loseTheBored(following, seconds);
                recallLeftBehind(crawler, following);
                if (!following.onTheWay.isEmpty() && stage.canReceiveCrate(crawler)) {
                    effects.add(new Effect.DropSponsorCrate(crawler, following.onTheWay.element(), rules.crateLanding()));
                }
            }
        });
        return effects;
    }

    private void loseTheBored(Following following, double seconds) {
        boolean alreadyBored = isBored(following);
        following.idleSeconds += seconds;
        if (!isBored(following) || following.viewers <= rules.start()) {
            return;
        }
        if (!alreadyBored) {
            talkAbout(following, BORED, 0);
            following.reaction = Reaction.BOO;
        }
        double boredFor = Math.min(seconds, following.idleSeconds - rules.boredAfterSeconds());
        following.viewers = Math.max(rules.start(),
                following.viewers * Math.pow(1 - rules.lostPerMinute(), boredFor / SECONDS_PER_MINUTE));
    }

    private boolean isBored(Following following) {
        return following.idleSeconds > rules.boredAfterSeconds();
    }

    public List<Effect> updates(HostLineSource host, List<Effect> others) {
        long now = clock.nowTicks();
        for (Effect other : others) {
            if (other instanceof Effect.HostSays says && !says.line().aside() && byCrawler.containsKey(says.crawler())) {
                byCrawler.get(says.crawler()).lastOtherLine = now;
            }
        }
        List<Effect> effects = new ArrayList<>();
        cleared.forEach(crawler -> effects.add(new Effect.ClearAudience(crawler)));
        cleared.clear();
        byCrawler.forEach((crawler, following) -> {
            speak(host, following).forEach(line -> effects.add(new Effect.HostSays(crawler, line)));
            if (following.reaction != null && stage.playsToAHouse(crawler)) {
                effects.add(new Effect.HouseReacts(crawler, following.reaction));
            }
            following.reaction = null;
            AudienceView view = viewOf(following);
            if (!view.equals(following.shown)) {
                following.shown = view;
                effects.add(new Effect.ShowAudience(crawler, view));
            }
        });
        return effects;
    }

    private List<HostLine> speak(HostLineSource host, Following following) {
        long now = clock.nowTicks();
        List<HostLine> lines = new ArrayList<>();
        while (!following.announced.isEmpty()) {
            SponsorGift gift = following.announced.remove();
            line(host, MILESTONE).ifPresent(line -> lines.add(new HostLine(line.topic(), line.text()
                    .replace("{viewers}", AudienceView.count((long) following.viewers))
                    .replace("{sponsor}", gift.sponsor().brand()))));
        }
        boolean mayChat = lines.isEmpty() && now - following.lastAudienceLine >= Clock.ticks(rules.chatterGapSeconds())
                && now - following.lastOtherLine >= Clock.ticks(rules.silenceAfterOthersSeconds());
        if (mayChat && !following.talkingPoint.isEmpty()) {
            line(host, following.talkingPoint).ifPresent(lines::add);
        }
        following.talkingPoint = "";
        following.talkingPointWeight = -1;
        if (!lines.isEmpty()) {
            following.lastAudienceLine = now;
        }
        return lines;
    }

    private static Optional<HostLine> line(HostLineSource host, String topic) {
        return host.lineFor(HostLine.ASIDE_TOPICS + topic);
    }

    private long longAgo() {
        return clock.nowTicks() - Clock.ticks(rules.chatterGapSeconds() + rules.silenceAfterOthersSeconds() + rules.risingSeconds());
    }

    private void win(UUID crawler, Moment moment) {
        Following following = byCrawler.get(crawler);
        if (following == null) {
            return;
        }
        double won = rules.worth(moment, stage.floor(crawler)) * (1 + stage.growth(crawler)) * freshness(following, moment);
        following.viewers += won;
        following.idleSeconds = 0;
        following.lastGain = clock.nowTicks();
        rules.sponsors().stream().filter(sponsor -> sponsor.loves().contains(moment))
                .forEach(sponsor -> following.wonForSponsor.merge(sponsor, won, Double::sum));
        following.reaction = Reaction.to(moment).orStronger(following.reaction);
        if (moment != Moment.KILL) {
            talkAbout(following, moment.key(), 1 + moment.ordinal());
        }
        reachMilestones(following);
    }

    private static void talkAbout(Following following, String topic, int weight) {
        if (weight > following.talkingPointWeight) {
            following.talkingPoint = topic;
            following.talkingPointWeight = weight;
        }
    }

    private double freshness(Following following, Moment moment) {
        long now = clock.nowTicks();
        Repeats before = following.repeats.getOrDefault(moment, new Repeats(0, now));
        double remembered = Math.max(0, before.count() - (double) (now - before.at()) / Clock.ticks(rules.repeatForgottenSeconds()));
        following.repeats.put(moment, new Repeats(remembered + 1, now));
        return Math.pow(rules.repeatShare(), remembered);
    }

    private void reachMilestones(Following following) {
        List<Milestone> milestones = rules.milestones();
        while (following.milestonesReached < milestones.size()
                && following.viewers >= milestones.get(following.milestonesReached).viewers()) {
            Sponsor sponsor = keenestSponsor(following);
            SponsorGift gift = new SponsorGift(sponsor, milestones.get(following.milestonesReached).tier());
            following.wonForSponsor.remove(sponsor);
            following.gifts.merge(sponsor, 1, Integer::sum);
            following.announced.add(gift);
            following.onTheWay.add(gift);
            following.milestonesReached++;
        }
    }

    private Sponsor keenestSponsor(Following following) {
        return rules.sponsors().stream()
                .sorted(Comparator.comparingInt(sponsor -> following.gifts.getOrDefault(sponsor, 0)))
                .max(Comparator.comparingDouble(sponsor -> following.wonForSponsor.getOrDefault(sponsor, 0.0)))
                .orElseThrow();
    }

    private AudienceView viewOf(Following following) {
        boolean rising = clock.nowTicks() - following.lastGain < Clock.ticks(rules.risingSeconds());
        boolean falling = isBored(following) && following.viewers > rules.start();
        List<Milestone> milestones = rules.milestones();
        long next = following.milestonesReached < milestones.size()
                ? milestones.get(following.milestonesReached).viewers() : 0;
        return new AudienceView(Math.round(following.viewers), rising ? Trend.RISING : falling ? Trend.FALLING : Trend.STEADY,
                next, following.gifts.entrySet().stream()
                        .map(e -> new AudienceView.Backer(e.getKey().brand(), e.getKey().colour(), e.getValue())).toList());
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedFollowing> all = new HashMap<>();
        byCrawler.forEach((crawler, following) -> all.put(crawler, saved(following)));
        return new Snapshot(all, ticksToSecond, lastTick);
    }

    private static SavedFollowing saved(Following following) {
        Map<String, Double> won = new LinkedHashMap<>();
        following.wonForSponsor.forEach((sponsor, viewers) -> won.put(sponsor.id(), viewers));
        Map<String, Integer> gifts = new LinkedHashMap<>();
        following.gifts.forEach((sponsor, count) -> gifts.put(sponsor.id(), count));
        return new SavedFollowing(following.viewers, following.idleSeconds, following.lastGain, following.lastAudienceLine,
                following.lastOtherLine, following.milestonesReached, Map.copyOf(following.repeats),
                List.copyOf(following.recentKills), Set.copyOf(following.weapons), won, gifts,
                Stream.concat(following.crates.values().stream().map(Fallen::gift), following.onTheWay.stream())
                        .map(gift -> new SavedGift(gift.sponsor().id(), gift.tier())).toList());
    }

    @Override
    public void restore(Snapshot snapshot) {
        ticksToSecond = snapshot.ticksToSecond();
        lastTick = snapshot.lastTick();
        byCrawler.clear();
        snapshot.byCrawler().forEach((crawler, saved) -> {
            Following following = new Following();
            following.viewers = saved.viewers();
            following.idleSeconds = saved.idleSeconds();
            following.lastGain = saved.lastGain();
            following.lastAudienceLine = saved.lastAudienceLine();
            following.lastOtherLine = saved.lastOtherLine();
            following.milestonesReached = saved.milestonesReached();
            following.repeats.putAll(saved.repeats());
            following.recentKills.addAll(saved.recentKills());
            following.weapons.addAll(saved.weapons());
            saved.wonForSponsor().forEach((sponsor, viewers) -> following.wonForSponsor.put(sponsor(sponsor), viewers));
            saved.gifts().forEach((sponsor, count) -> following.gifts.put(sponsor(sponsor), count));
            saved.onTheWay().forEach(gift -> following.onTheWay.add(new SponsorGift(sponsor(gift.sponsor()), gift.tier())));
            byCrawler.put(crawler, following);
        });
    }

    private Sponsor sponsor(String id) {
        return rules.sponsors().stream().filter(sponsor -> sponsor.id().equals(id)).findFirst().orElseThrow();
    }
}
