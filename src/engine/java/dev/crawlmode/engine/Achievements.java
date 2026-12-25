package dev.crawlmode.engine;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.save.Saved;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class Achievements implements Saved<Achievements.Snapshot> {
    private static final String RESOURCE = "/data/crawlmode/achievement/achievements.txt";

    public record Snapshot(Map<UUID, Set<String>> unlocked) {
        static final Snapshot NONE = new Snapshot(Map.of());

        public Snapshot {
            unlocked = Map.copyOf(unlocked);
        }
    }

    private final Map<String, Achievement> byId;
    private final Map<UUID, Set<String>> unlocked = new HashMap<>();

    private Achievements(Map<String, Achievement> byId) {
        this.byId = byId;
    }

    public static Achievements shipped() {
        return load(Stream.concat(Stream.of(DataFile.read(RESOURCE)), FloorFile.ACHIEVEMENTS.ofEveryFloor().stream()).toList());
    }

    public static Achievements load(Reader reader) {
        return load(List.of(DataFile.of("achievements.txt", reader)));
    }

    private static Achievements load(List<DataFile> files) {
        Map<String, Achievement> byId = new LinkedHashMap<>();
        files.forEach(file -> file.forEachLine(line -> {
            Achievement achievement = parse(line);
            if (byId.putIfAbsent(achievement.id(), achievement) != null) {
                throw new DataFormatException("duplicate id '" + achievement.id() + "'");
            }
        }));
        return new Achievements(byId);
    }

    private static Achievement parse(String line) {
        String[] parts = line.split("\\|", 4);
        if (parts.length != 4) {
            throw new DataFormatException("expected 'id | trigger | tier | text'");
        }
        String id = parts[0].strip();
        String trigger = parts[1].strip();
        String text = parts[3].strip();
        if (id.isEmpty() || trigger.isEmpty() || text.isEmpty()) {
            throw new DataFormatException("empty field");
        }
        try {
            return new Achievement(id, trigger, LootTier.valueOf(parts[2].strip().toUpperCase(Locale.ROOT)), text);
        } catch (IllegalArgumentException e) {
            throw new DataFormatException("unknown tier '" + parts[2].strip() + "'");
        }
    }

    public List<Achievement> all() {
        return List.copyOf(byId.values());
    }

    void reset() {
        unlocked.clear();
    }

    List<Achievement> unlock(UUID crawler, String trigger) {
        return unlock(crawler, trigger::equals);
    }

    List<Achievement> unlock(UUID crawler, Predicate<String> triggered) {
        List<Achievement> fresh = new ArrayList<>();
        Set<String> have = unlocked.computeIfAbsent(crawler, c -> new HashSet<>());
        for (Achievement a : byId.values()) {
            if (triggered.test(a.trigger()) && have.add(a.id())) {
                fresh.add(a);
            }
        }
        return fresh;
    }

    @Override
    public Snapshot snapshot() {
        Map<UUID, Set<String>> copy = new HashMap<>();
        unlocked.forEach((crawler, ids) -> copy.put(crawler, Set.copyOf(ids)));
        return new Snapshot(copy);
    }

    @Override
    public void restore(Snapshot snapshot) {
        unlocked.clear();
        snapshot.unlocked().forEach((crawler, ids) -> unlocked.put(crawler, new HashSet<>(ids)));
    }
}
