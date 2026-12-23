package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.io.Reader;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class Creatures {
    private final Map<String, Creature> byId;

    private Creatures(Map<String, Creature> byId) {
        this.byId = byId;
    }

    public static Creatures load(Reader reader) {
        Map<String, Creature> byId = new LinkedHashMap<>();
        DataFile.of("creatures", reader).forEachLine(line -> {
            Creature creature = Creature.parse(OptionLine.parse(line));
            if (byId.putIfAbsent(creature.id(), creature) != null) {
                throw new DataFormatException("duplicate creature '" + creature.id() + "'");
            }
        });
        return new Creatures(byId);
    }

    public Collection<Creature> all() {
        return byId.values();
    }

    public Optional<Creature> creature(String id) {
        return Optional.ofNullable(byId.get(id));
    }
}
