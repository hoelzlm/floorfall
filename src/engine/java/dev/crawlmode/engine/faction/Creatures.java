package dev.crawlmode.engine.faction;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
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
        try (BufferedReader in = new BufferedReader(reader)) {
            String raw;
            int number = 0;
            while ((raw = in.readLine()) != null) {
                number++;
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                try {
                    Creature creature = Creature.parse(OptionLine.parse(line));
                    if (byId.putIfAbsent(creature.id(), creature) != null) {
                        throw new FactionFormatException("duplicate creature '" + creature.id() + "'");
                    }
                } catch (FactionFormatException e) {
                    throw new FactionFormatException("line " + number + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new Creatures(byId);
    }

    public Collection<Creature> all() {
        return byId.values();
    }

    public Optional<Creature> creature(String id) {
        return Optional.ofNullable(byId.get(id));
    }
}
