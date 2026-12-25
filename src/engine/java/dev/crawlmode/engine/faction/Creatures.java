package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import java.io.Reader;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Creatures {
    private final Map<String, Creature> byId;

    private Creatures(Map<String, Creature> byId) {
        this.byId = byId;
    }

    public static Creatures shipped() {
        return load(FloorFile.CREATURES.ofEveryFloor());
    }

    public static Creatures load(Reader reader) {
        return load(List.of(DataFile.of("creatures", reader)));
    }

    private static Creatures load(List<DataFile> files) {
        Map<String, Creature> byId = new LinkedHashMap<>();
        files.forEach(file -> file.forEachLine(line -> {
            Creature creature = Creature.parse(OptionLine.parse(line));
            if (byId.putIfAbsent(creature.id(), creature) != null) {
                throw new DataFormatException("duplicate creature '" + creature.id() + "'");
            }
        }));
        return new Creatures(byId);
    }

    public Collection<Creature> all() {
        return byId.values();
    }

    public Optional<Creature> creature(String id) {
        return Optional.ofNullable(byId.get(id));
    }
}
