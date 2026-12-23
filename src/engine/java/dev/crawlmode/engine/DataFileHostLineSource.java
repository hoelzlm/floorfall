package dev.crawlmode.engine;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntUnaryOperator;

public final class DataFileHostLineSource implements HostLineSource {
    private final Map<String, List<HostLine>> byTopic;
    private final IntUnaryOperator pick;

    private DataFileHostLineSource(Map<String, List<HostLine>> byTopic, IntUnaryOperator pick) {
        this.byTopic = byTopic;
        this.pick = pick;
    }

    public static DataFileHostLineSource load(Reader reader, IntUnaryOperator pick) {
        Map<String, List<HostLine>> byTopic = new HashMap<>();
        DataFile.of("lines.txt", reader).forEachLine(line -> {
            HostLine hostLine = parse(line);
            byTopic.computeIfAbsent(hostLine.topic(), t -> new ArrayList<>()).add(hostLine);
        });
        return new DataFileHostLineSource(byTopic, pick);
    }

    private static HostLine parse(String line) {
        int colon = line.indexOf(':');
        if (colon < 0) {
            throw new DataFormatException("expected 'topic: text'");
        }
        String topic = line.substring(0, colon).strip();
        String text = line.substring(colon + 1).strip();
        if (topic.isEmpty()) {
            throw new DataFormatException("missing topic");
        }
        if (text.isEmpty()) {
            throw new DataFormatException("missing text");
        }
        return new HostLine(topic, text);
    }

    @Override
    public Optional<HostLine> lineFor(String topic) {
        List<HostLine> lines = byTopic.get(topic);
        if (lines == null) {
            return Optional.empty();
        }
        return Optional.of(lines.get(pick.applyAsInt(lines.size())));
    }
}
