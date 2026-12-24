package dev.crawlmode.engine.magic;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.progression.Bonus;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Progression;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class Spellcasting implements Saved<Spellcasting.Snapshot> {
    private static final String LEARNED_TOPIC = "spell.learned";
    private static final String RANK_UP_TOPIC = "spell.rank-up";
    private static final String SPELL_PLACEHOLDER = "{spell}";
    private static final String RANK_PLACEHOLDER = "{rank}";

    private record SavedPractice(String spell, int rank, int experience, int casts, long readyAt) {}

    private record SavedStudies(List<SavedPractice> known, int selected) {}

    public record Snapshot(Map<UUID, SavedStudies> byCrawler) {
        public static final Snapshot NONE = new Snapshot(Map.of());

        public Snapshot {
            byCrawler = Map.copyOf(byCrawler);
        }
    }

    private static final class Practice {
        private final SpellDef spell;
        private int rank = 1;
        private int experience;
        private int casts;
        private long readyAt;

        private Practice(SpellDef spell) {
            this.spell = spell;
        }
    }

    private record Pending(Practice practice, int mana, double health, double seconds) {}

    private static final class Studies {
        private final List<Practice> known = new ArrayList<>();
        private int selected;
        private Pending pending;
        private boolean changed = true;
        private final List<HostLineRequest> toAnnounce = new ArrayList<>();

        private Practice of(String spell) {
            return known.stream().filter(practice -> practice.spell.id().equals(spell)).findFirst().orElse(null);
        }
    }

    private record HostLineRequest(String topic, String spell, int rank) {}

    private final SpellRules rules;
    private final Progression progression;
    private final Map<UUID, Studies> byCrawler = new LinkedHashMap<>();
    private final Set<UUID> cleared = new LinkedHashSet<>();

    public Spellcasting(SpellRules rules, Progression progression) {
        this.rules = rules;
        this.progression = progression;
    }

    public SpellRules rules() {
        return rules;
    }

    public void begin(UUID crawler) {
        cleared.remove(crawler);
        byCrawler.computeIfAbsent(crawler, id -> new Studies());
    }

    public void end(UUID crawler) {
        byCrawler.remove(crawler);
        cleared.add(crawler);
    }

    public void endAll() {
        List.copyOf(byCrawler.keySet()).forEach(this::end);
    }

    public void showAgain(UUID crawler) {
        Studies studies = byCrawler.get(crawler);
        if (studies == null) {
            cleared.add(crawler);
        } else {
            studies.changed = true;
        }
    }

    public List<Effect> readTome(UUID crawler, String spell) {
        Studies studies = byCrawler.get(crawler);
        if (studies == null) {
            return List.of(new Effect.TomeStudied(crawler, spell, TomeOutcome.OUTSIDE_THE_CRAWL));
        }
        Practice practice = studies.of(spell);
        if (practice == null) {
            SpellDef learned = rules.find(spell).orElseThrow();
            studies.known.add(new Practice(learned));
            studies.changed = true;
            studies.toAnnounce.add(new HostLineRequest(LEARNED_TOPIC, learned.name(), 1));
            return List.of(new Effect.TomeStudied(crawler, spell, TomeOutcome.LEARNED));
        }
        if (practice.rank == rules.maxRank()) {
            return List.of(new Effect.TomeStudied(crawler, spell, TomeOutcome.MASTERED));
        }
        List<Effect> effects = new ArrayList<>(List.of(new Effect.TomeStudied(crawler, spell, TomeOutcome.PRACTISED)));
        effects.addAll(practise(crawler, studies, practice, rules.tomeWorth()));
        return effects;
    }

    public void cycle(UUID crawler, int steps) {
        Studies studies = byCrawler.get(crawler);
        if (studies == null || studies.known.size() < 2) {
            return;
        }
        studies.selected = Math.floorMod(studies.selected + steps, studies.known.size());
        studies.changed = true;
    }

    public void choose(UUID crawler, String spell) {
        Studies studies = byCrawler.get(crawler);
        if (studies != null && studies.of(spell) != null) {
            studies.selected = studies.known.indexOf(studies.of(spell));
            studies.changed = true;
        }
    }

    public List<Effect> cast(UUID crawler, Circumstances around, long now) {
        Studies studies = byCrawler.get(crawler);
        if (studies == null) {
            return List.of();
        }
        if (studies.known.isEmpty()) {
            return refused(crawler, Refusal.NO_SPELL);
        }
        if (around.inSafeRoom()) {
            return refused(crawler, Refusal.SAFE_ROOM);
        }
        if (around.inATruce()) {
            return refused(crawler, Refusal.TRUCE);
        }
        Practice practice = studies.known.get(studies.selected);
        if (now < practice.readyAt) {
            return refused(crawler, Refusal.COOLING_DOWN);
        }
        int cost = practice.spell.cost(practice.rank);
        int mana = Math.min(cost, manaOf(crawler));
        boolean donates = mana < cost;
        if (donates && (practice.spell.shape().givesHealthBack() || !around.donation().covers(cost - mana))
                || !progression.spendMana(crawler, mana)) {
            return refused(crawler, Refusal.NOT_ENOUGH_MANA);
        }
        practice.readyAt = now + practice.spell.cooldownTicks(practice.rank);
        studies.pending = new Pending(practice, mana, around.donation().priceOf(cost - mana), around.donation().seconds());
        studies.changed = true;
        double applause = practice.spell.shape().isForTheCrowd() ? SpellEffects.applause(around.viewers()) : 1;
        double blood = donates ? 1 + around.donation().stronger() : 1;
        return List.of(new Effect.CastSpell(crawler, practice.spell.id(),
                practice.spell.strength(practice.rank, (1 + progression.bonus(crawler, Bonus.SPELL_POWER)) * applause * blood - 1)));
    }

    public List<Effect> resolve(UUID crawler, String spell, boolean tookHold) {
        Studies studies = byCrawler.get(crawler);
        if (studies == null || studies.pending == null || !studies.pending.practice().spell.id().equals(spell)) {
            return List.of();
        }
        Pending cast = studies.pending;
        studies.pending = null;
        if (tookHold) {
            cast.practice().casts++;
            List<Effect> effects = new ArrayList<>(practise(crawler, studies, cast.practice(), 1));
            if (cast.health() > 0) {
                effects.add(new Effect.PayInBlood(crawler, cast.health(), cast.seconds()));
            }
            return effects;
        }
        progression.restoreMana(crawler, cast.mana());
        cast.practice().readyAt = 0;
        studies.changed = true;
        return refused(crawler, Refusal.NOTHING_TO_DO);
    }

    private int manaOf(UUID crawler) {
        return progression.sheet(crawler).map(CharacterSheet::mana).orElse(0);
    }

    public void hasten(UUID crawler, double share, long now) {
        Studies studies = byCrawler.get(crawler);
        if (studies != null) {
            studies.known.stream().filter(practice -> practice.readyAt > now)
                    .forEach(practice -> practice.readyAt -= Math.round(share * (practice.readyAt - now)));
            studies.changed = true;
        }
    }

    public Map<String, Integer> casts(UUID crawler) {
        Studies studies = byCrawler.get(crawler);
        return studies == null ? Map.of() : studies.known.stream().filter(practice -> practice.casts > 0)
                .collect(Collectors.toMap(practice -> practice.spell.id(), practice -> practice.casts));
    }

    public List<Effect> updates(HostLineSource host, long now) {
        List<Effect> effects = new ArrayList<>();
        cleared.forEach(crawler -> effects.add(new Effect.ClearSpellbook(crawler)));
        cleared.clear();
        byCrawler.forEach((crawler, studies) -> {
            for (HostLineRequest request : studies.toAnnounce) {
                host.lineFor(request.topic()).ifPresent(line -> effects.add(new Effect.HostSays(crawler, new HostLine(
                        line.topic(), line.text().replace(SPELL_PLACEHOLDER, request.spell())
                                .replace(RANK_PLACEHOLDER, String.valueOf(request.rank()))))));
            }
            studies.toAnnounce.clear();
            if (studies.changed) {
                studies.changed = false;
                effects.add(new Effect.ShowSpellbook(crawler, bookOf(studies, now)));
            }
        });
        return effects;
    }

    private List<Effect> practise(UUID crawler, Studies studies, Practice practice, int experience) {
        studies.changed = true;
        practice.experience += experience;
        int before = practice.rank;
        while (practice.rank < rules.maxRank() && practice.experience >= rules.castsToLeave(practice.rank)) {
            practice.experience -= rules.castsToLeave(practice.rank);
            practice.rank++;
        }
        if (practice.rank == rules.maxRank()) {
            practice.experience = 0;
        }
        if (practice.rank == before) {
            return List.of();
        }
        studies.toAnnounce.add(new HostLineRequest(RANK_UP_TOPIC, practice.spell.name(), practice.rank));
        return List.of(new Effect.SpellRankedUp(crawler, practice.spell.id(), practice.rank));
    }

    private static List<Effect> refused(UUID crawler, Refusal reason) {
        return List.of(new Effect.SpellRefused(crawler, reason));
    }

    private Spellbook bookOf(Studies studies, long now) {
        return new Spellbook(studies.known.stream().map(practice -> new KnownSpell(practice.spell.id(), practice.rank,
                practice.experience, rules.castsToLeave(practice.rank), practice.spell.cost(practice.rank),
                practice.spell.cooldownTicks(practice.rank), (int) Math.max(0, practice.readyAt - now))).toList(),
                studies.selected);
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, SavedStudies> all = new HashMap<>();
        byCrawler.forEach((crawler, studies) -> all.put(crawler, new SavedStudies(studies.known.stream().map(practice ->
                new SavedPractice(practice.spell.id(), practice.rank, practice.experience, practice.casts, practice.readyAt)).toList(),
                studies.selected)));
        return new Snapshot(all);
    }

    @Override
    public void restore(Snapshot snapshot) {
        byCrawler.clear();
        snapshot.byCrawler().forEach((crawler, saved) -> {
            Studies studies = new Studies();
            saved.known().forEach(known -> {
                Practice practice = new Practice(rules.find(known.spell()).orElseThrow());
                practice.rank = known.rank();
                practice.experience = known.experience();
                practice.casts = known.casts();
                practice.readyAt = known.readyAt();
                studies.known.add(practice);
            });
            studies.selected = saved.selected();
            byCrawler.put(crawler, studies);
        });
    }
}
