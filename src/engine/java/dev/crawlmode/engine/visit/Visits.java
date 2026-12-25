package dev.crawlmode.engine.visit;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.save.Saved;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class Visits implements Saved<Visits.Snapshot> {
    public interface Crawl {
        List<UUID> online();

        boolean mates(UUID one, UUID other);

        Optional<DoorPos> enteredThrough(UUID crawler);
    }

    public record Snapshot(Map<UUID, UUID> hosts) {
        public Snapshot {
            hosts = Map.copyOf(hosts);
        }
    }

    private final Crawl crawl;
    private final Map<UUID, UUID> hosts = new HashMap<>();

    public Visits(Crawl crawl) {
        this.crawl = crawl;
    }

    public List<UUID> openThrough(UUID visitor, DoorPos door) {
        return crawl.online().stream().filter(other -> crawl.mates(visitor, other) && isHomeThrough(other, door)).toList();
    }

    public Optional<UUID> hostOf(UUID visitor) {
        return Optional.ofNullable(hosts.get(visitor));
    }

    public boolean isUnwelcome(UUID visitor) {
        UUID host = hosts.get(visitor);
        return host != null && !(crawl.online().contains(host) && crawl.mates(visitor, host)
                && crawl.enteredThrough(visitor).filter(door -> isHomeThrough(host, door)).isPresent());
    }

    public List<UUID> unwelcome() {
        return crawl.online().stream().filter(this::isUnwelcome).toList();
    }

    public void begin(UUID visitor, UUID host) {
        hosts.put(visitor, host);
    }

    public void end(UUID visitor) {
        hosts.remove(visitor);
    }

    private boolean isHomeThrough(UUID host, DoorPos door) {
        return !hosts.containsKey(host) && crawl.enteredThrough(host).filter(door::equals).isPresent();
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(hosts);
    }

    @Override
    public void restore(Snapshot snapshot) {
        hosts.clear();
        hosts.putAll(snapshot.hosts());
    }
}
