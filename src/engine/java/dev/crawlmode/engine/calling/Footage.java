package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.save.Saved;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class Footage implements Saved<Footage.Snapshot> {
    private final Map<Deed, Integer> counts = new EnumMap<>(Deed.class);
    private final Set<Room> rooms = new HashSet<>();
    private boolean nearlyDied;
    private long nearlyDiedAt;

    private record Room(int floor, CellPos cell) {}

    record Snapshot(Map<Deed, Integer> counts, Set<Room> rooms, boolean nearlyDied, long nearlyDiedAt) {
        Snapshot {
            counts = Map.copyOf(counts);
            rooms = Set.copyOf(rooms);
        }
    }

    void add(Deed deed) {
        counts.merge(deed, 1, Integer::sum);
    }

    int count(Deed deed) {
        return counts.getOrDefault(deed, 0);
    }

    boolean isNewRoom(int floor, CellPos cell) {
        return rooms.add(new Room(floor, cell));
    }

    boolean isNewCloseCall(long now, int ticksApart) {
        if (nearlyDied && now - nearlyDiedAt < ticksApart) {
            return false;
        }
        nearlyDied = true;
        nearlyDiedAt = now;
        return true;
    }

    boolean isBlank() {
        return counts.isEmpty();
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(counts, rooms, nearlyDied, nearlyDiedAt);
    }

    @Override
    public void restore(Snapshot snapshot) {
        counts.clear();
        counts.putAll(snapshot.counts());
        rooms.clear();
        rooms.addAll(snapshot.rooms());
        nearlyDied = snapshot.nearlyDied();
        nearlyDiedAt = snapshot.nearlyDiedAt();
    }
}
