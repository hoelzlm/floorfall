package dev.crawlmode.engine.ranking;

import dev.crawlmode.engine.party.Party;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Ranking implements Saved<Ranking.Snapshot> {
    private static final long QUIET_TICKS = 600;

    public interface Crawl {
        List<Party> parties();

        String nameOf(UUID crawler);

        boolean isOut(UUID crawler);
    }

    public record Snapshot(Map<UUID, Standing> standings, Map<String, Integer> deepest) {
        public Snapshot {
            standings = Map.copyOf(standings);
            deepest = Map.copyOf(deepest);
        }
    }

    private record Entry(String name, boolean own, boolean out, Standing standing) {}

    private final Crawl crawl;
    private final Map<UUID, Standing> standings = new LinkedHashMap<>();
    private final Map<String, Integer> deepest = new LinkedHashMap<>();
    private final Map<UUID, Long> toldAt = new LinkedHashMap<>();

    public Ranking(Crawl crawl) {
        this.crawl = crawl;
    }

    public void clear() {
        standings.clear();
        deepest.clear();
        toldAt.clear();
    }

    public void reached(UUID crawler, int floor, int level, long viewers) {
        standings.put(crawler, standings.getOrDefault(crawler, Standing.NONE).best(floor, level, viewers));
    }

    public void tookABoss(UUID crawler) {
        standings.put(crawler, standings.getOrDefault(crawler, Standing.NONE).withBoss());
    }

    public void tookAnAreaBoss(UUID crawler) {
        standings.put(crawler, standings.getOrDefault(crawler, Standing.NONE).withAreaBoss());
    }

    public boolean isFirstOfItsActOn(UUID crawler, int floor) {
        String act = crawl.parties().stream().filter(party -> party.members().contains(crawler)).findFirst()
                .map(party -> "party " + party.id()).orElse(crawler.toString());
        boolean first = floor > deepest.getOrDefault(act, 1);
        if (first) {
            deepest.put(act, floor);
        }
        return first;
    }

    public String actOf(UUID crawler) {
        return crawl.parties().stream().filter(party -> party.members().contains(crawler)).findFirst()
                .map(Party::name).orElseGet(() -> crawl.nameOf(crawler));
    }

    public boolean mayTell(UUID hearer, long now) {
        if (toldAt.containsKey(hearer) && now - toldAt.get(hearer) < QUIET_TICKS) {
            return false;
        }
        toldAt.put(hearer, now);
        return true;
    }

    public Ranks ranks(UUID viewer) {
        List<Entry> crawlers = standings.entrySet().stream().map(entry -> new Entry(crawl.nameOf(entry.getKey()),
                entry.getKey().equals(viewer), crawl.isOut(entry.getKey()), entry.getValue())).toList();
        List<Entry> parties = crawl.parties().stream()
                .filter(party -> party.members().stream().anyMatch(standings::containsKey))
                .map(party -> new Entry(party.name(), party.members().contains(viewer),
                        party.members().stream().allMatch(crawl::isOut), together(party.members()))).toList();
        return new Ranks(placed(parties), placed(crawlers));
    }

    private Standing together(Collection<UUID> members) {
        List<Standing> played = members.stream().filter(standings::containsKey).map(standings::get).toList();
        return new Standing(played.stream().mapToInt(Standing::floor).max().orElse(0),
                (int) Math.round(played.stream().mapToInt(Standing::level).average().orElse(1)),
                played.stream().mapToInt(Standing::bosses).max().orElse(0),
                played.stream().mapToLong(Standing::viewers).max().orElse(0),
                played.stream().mapToInt(Standing::areaBosses).max().orElse(0));
    }

    private static List<Rank> placed(List<Entry> entries) {
        List<Entry> sorted = entries.stream().sorted(Comparator.comparingLong((Entry entry) -> entry.standing().points())
                .reversed().thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER)).toList();
        List<Rank> ranks = new ArrayList<>();
        for (Entry entry : sorted) {
            Standing standing = entry.standing();
            ranks.add(new Rank(ranks.size() + 1, entry.name(), entry.own(), entry.out(), standing.floor(), standing.level(),
                    standing.bosses(), standing.viewers(), standing.points()));
        }
        return ranks;
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(standings, deepest);
    }

    @Override
    public void restore(Snapshot snapshot) {
        clear();
        standings.putAll(snapshot.standings());
        deepest.putAll(snapshot.deepest());
    }
}
