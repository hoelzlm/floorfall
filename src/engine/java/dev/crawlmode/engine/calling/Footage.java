package dev.crawlmode.engine.calling;

import dev.crawlmode.engine.floorgen.CellPos;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class Footage {
    private final Map<Deed, Integer> counts = new EnumMap<>(Deed.class);
    private final Set<Room> rooms = new HashSet<>();
    private final Set<String> weapons = new HashSet<>();
    private long lastKill = Long.MIN_VALUE;
    private boolean nearlyDied;
    private long nearlyDiedAt;

    private record Room(int floor, CellPos cell) {}

    void add(Deed deed) {
        counts.merge(deed, 1, Integer::sum);
    }

    int count(Deed deed) {
        return counts.getOrDefault(deed, 0);
    }

    boolean isNewRoom(int floor, CellPos cell) {
        return rooms.add(new Room(floor, cell));
    }

    boolean isNewWeapon(String weapon) {
        return weapons.add(weapon);
    }

    boolean isSecondKill(long now, int ticksApart) {
        boolean second = lastKill != Long.MIN_VALUE && now - lastKill <= ticksApart;
        lastKill = now;
        return second;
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
}
