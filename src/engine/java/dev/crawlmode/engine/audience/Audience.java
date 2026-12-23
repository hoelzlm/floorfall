package dev.crawlmode.engine.audience;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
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

public final class Audience {
    private static final int TICKS_PER_SECOND = 20;
    private static final double SECONDS_PER_MINUTE = 60;
    private static final String BORED = "bored";
    private static final String MILESTONE = "milestone";

    private record Repeats(double count, long at) {}

    private static final class Following {
        private double viewers;
        private double idleSeconds;
        private long lastGain;
        private int milestonesReached;
        private String talkingPoint = "";
        private int talkingPointWeight = -1;
        private AudienceView shown;
        private final Map<Moment, Repeats> repeats = new EnumMap<>(Moment.class);
        private final Deque<Long> recentKills = new ArrayDeque<>();
        private final Set<String> weapons = new HashSet<>();
        private final Map<Sponsor, Double> wonForSponsor = new HashMap<>();
        private final Map<Sponsor, Integer> gifts = new LinkedHashMap<>();
        private final Deque<SponsorGift> announced = new ArrayDeque<>();
        private final Deque<SponsorGift> onTheWay = new ArrayDeque<>();
        private final Map<UUID, SponsorGift> crates = new HashMap<>();
    }

    private static final class HostSilence {
        private long lastAudienceLine;
        private long lastOtherLine;

        private HostSilence(long longAgo) {
            lastAudienceLine = longAgo;
            lastOtherLine = longAgo;
        }
    }

    private final AudienceRules rules;
    private final Clock clock;
    private final Stage stage;
    private final Map<UUID, Following> byCrawler = new LinkedHashMap<>();
    private final Map<UUID, HostSilence> silences = new HashMap<>();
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
        following.recentKills.removeIf(at -> now - at > ticks(rules.multiKillSeconds()));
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
            following.crates.put(crate, following.onTheWay.remove());
        }
    }

    public Optional<SponsorGift> open(UUID crawler, UUID crate) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(following -> following.crates.remove(crate));
    }

    public Optional<AudienceView> view(UUID crawler) {
        return Optional.ofNullable(byCrawler.get(crawler)).map(this::viewOf);
    }

    public List<Effect> tick(Set<UUID> present) {
        long now = clock.nowTicks();
        ticksToSecond += now - lastTick;
        lastTick = now;
        if (ticksToSecond < TICKS_PER_SECOND) {
            return List.of();
        }
        double seconds = (double) ticksToSecond / TICKS_PER_SECOND;
        ticksToSecond = 0;
        List<Effect> effects = new ArrayList<>();
        byCrawler.forEach((crawler, following) -> {
            if (present.contains(crawler)) {
                loseTheBored(following, seconds);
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
            if (other instanceof Effect.HostSays says && !says.line().aside()) {
                silenceOf(says.crawler()).lastOtherLine = now;
            }
        }
        List<Effect> effects = new ArrayList<>();
        cleared.forEach(crawler -> effects.add(new Effect.ClearAudience(crawler)));
        cleared.clear();
        byCrawler.forEach((crawler, following) -> {
            speak(host, crawler, following).forEach(line -> effects.add(new Effect.HostSays(crawler, line)));
            AudienceView view = viewOf(following);
            if (!view.equals(following.shown)) {
                following.shown = view;
                effects.add(new Effect.ShowAudience(crawler, view));
            }
        });
        return effects;
    }

    private List<HostLine> speak(HostLineSource host, UUID crawler, Following following) {
        long now = clock.nowTicks();
        HostSilence silence = silenceOf(crawler);
        List<HostLine> lines = new ArrayList<>();
        while (!following.announced.isEmpty()) {
            SponsorGift gift = following.announced.remove();
            line(host, MILESTONE).ifPresent(line -> lines.add(new HostLine(line.topic(), line.text()
                    .replace("{viewers}", AudienceView.count((long) following.viewers))
                    .replace("{sponsor}", gift.sponsor().brand()))));
        }
        boolean mayChat = lines.isEmpty() && now - silence.lastAudienceLine >= ticks(rules.chatterGapSeconds())
                && now - silence.lastOtherLine >= ticks(rules.silenceAfterOthersSeconds());
        if (mayChat && !following.talkingPoint.isEmpty()) {
            line(host, following.talkingPoint).ifPresent(lines::add);
        }
        following.talkingPoint = "";
        following.talkingPointWeight = -1;
        if (!lines.isEmpty()) {
            silence.lastAudienceLine = now;
        }
        return lines;
    }

    private static Optional<HostLine> line(HostLineSource host, String topic) {
        return host.lineFor(HostLine.ASIDE_TOPICS + topic);
    }

    private HostSilence silenceOf(UUID crawler) {
        return silences.computeIfAbsent(crawler, id -> new HostSilence(longAgo()));
    }

    private long longAgo() {
        return clock.nowTicks() - ticks(rules.chatterGapSeconds() + rules.silenceAfterOthersSeconds() + rules.risingSeconds());
    }

    private static long ticks(double seconds) {
        return Math.round(seconds * TICKS_PER_SECOND);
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
        double remembered = Math.max(0, before.count() - (double) (now - before.at()) / ticks(rules.repeatForgottenSeconds()));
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
        boolean rising = clock.nowTicks() - following.lastGain < ticks(rules.risingSeconds());
        boolean falling = isBored(following) && following.viewers > rules.start();
        List<Milestone> milestones = rules.milestones();
        long next = following.milestonesReached < milestones.size()
                ? milestones.get(following.milestonesReached).viewers() : 0;
        return new AudienceView(Math.round(following.viewers), rising ? Trend.RISING : falling ? Trend.FALLING : Trend.STEADY,
                next, following.gifts.entrySet().stream()
                        .map(e -> new AudienceView.Backer(e.getKey().brand(), e.getKey().colour(), e.getValue())).toList());
    }
}
