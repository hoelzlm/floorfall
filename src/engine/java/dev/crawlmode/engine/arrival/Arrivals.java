package dev.crawlmode.engine.arrival;

import dev.crawlmode.engine.floorgen.ArrivalPlanner;
import dev.crawlmode.engine.party.Party;
import dev.crawlmode.engine.save.Saved;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class Arrivals implements Saved<Arrivals.Snapshot> {
    public interface Crawl {
        List<Party> parties();

        Optional<Party> partyOf(UUID crawler);

        boolean isOut(UUID crawler);
    }

    public record Snapshot(Map<Integer, Integer> ofParties, Map<UUID, Integer> ofLoners) {
        public Snapshot {
            ofParties = Map.copyOf(ofParties);
            ofLoners = Map.copyOf(ofLoners);
        }
    }

    private final Crawl crawl;
    private final Map<Integer, Integer> ofParties = new TreeMap<>();
    private final Map<UUID, Integer> ofLoners = new TreeMap<>();

    public Arrivals(Crawl crawl) {
        this.crawl = crawl;
    }

    public void begin() {
        ofParties.clear();
        ofLoners.clear();
    }

    public void arrive(Collection<UUID> crawlers) {
        settle();
        Set<UUID> arriving = new LinkedHashSet<>(crawlers);
        for (Party party : crawl.parties()) {
            if (party.members().stream().anyMatch(arriving::contains)) {
                ofParties.computeIfAbsent(party.id(), id -> emptiest());
            }
        }
        arriving.stream().filter(crawler -> crawl.partyOf(crawler).isEmpty())
                .forEach(crawler -> ofLoners.computeIfAbsent(crawler, id -> emptiest()));
    }

    public int slotOf(UUID crawler) {
        return crawl.partyOf(crawler).map(party -> ofParties.getOrDefault(party.id(), 0)).orElseGet(() -> ofLoners.getOrDefault(crawler, 0));
    }

    public Set<Integer> taken() {
        return new TreeSet<>(held().toList());
    }

    private void settle() {
        for (Party party : crawl.parties()) {
            party.members().stream().filter(ofLoners::containsKey).findFirst()
                    .ifPresent(member -> ofParties.putIfAbsent(party.id(), ofLoners.get(member)));
        }
        ofLoners.keySet().removeIf(crawler -> crawl.isOut(crawler) || crawl.partyOf(crawler).isPresent());
        ofParties.keySet().removeIf(id -> crawl.parties().stream().noneMatch(party -> party.id() == id
                && !party.members().stream().allMatch(crawl::isOut)));
    }

    private int emptiest() {
        List<Integer> held = held().toList();
        return IntStream.range(0, ArrivalPlanner.SLOTS).boxed()
                .min(Comparator.comparingLong((Integer slot) -> held.stream().filter(slot::equals).count())).orElseThrow();
    }

    private Stream<Integer> held() {
        return Stream.concat(ofParties.values().stream(), ofLoners.values().stream());
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(ofParties, ofLoners);
    }

    @Override
    public void restore(Snapshot snapshot) {
        begin();
        ofParties.putAll(snapshot.ofParties());
        ofLoners.putAll(snapshot.ofLoners());
    }
}
