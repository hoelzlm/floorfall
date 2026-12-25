package dev.crawlmode.engine;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.function.UnaryOperator;

public final class DataFileHostLineSource implements HostLineSource {
    private static final String RESOURCE = "/data/crawlmode/host/lines.txt";
    private static final String ARRIVAL = "arrival";
    private final Map<String, List<HostLine>> byTopic;
    private final IntUnaryOperator pick;

    private DataFileHostLineSource(Map<String, List<HostLine>> byTopic, IntUnaryOperator pick) {
        this.byTopic = byTopic;
        this.pick = pick;
    }

    public static DataFileHostLineSource shipped(IntUnaryOperator pick) {
        Map<String, List<HostLine>> byTopic = new HashMap<>();
        read(DataFile.read(RESOURCE), topic -> topic, byTopic);
        for (FloorSpec spec : FloorSpec.ALL) {
            read(FloorFile.HOST.of(spec), topic -> topic.equals(ARRIVAL) ? arrivalOn(spec.floor()) : topic, byTopic);
        }
        return new DataFileHostLineSource(byTopic, pick);
    }

    static String arrivalOn(int floor) {
        return ARRIVAL + "." + floor;
    }

    public static DataFileHostLineSource load(Reader reader, IntUnaryOperator pick) {
        Map<String, List<HostLine>> byTopic = new HashMap<>();
        read(DataFile.of("lines.txt", reader), topic -> topic, byTopic);
        return new DataFileHostLineSource(byTopic, pick);
    }

    private static void read(DataFile file, UnaryOperator<String> naming, Map<String, List<HostLine>> byTopic) {
        file.forEachLine(line -> {
            HostLine written = parse(line);
            HostLine hostLine = new HostLine(naming.apply(written.topic()), written.text());
            byTopic.computeIfAbsent(hostLine.topic(), t -> new ArrayList<>()).add(hostLine);
        });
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

    @Override
    public Optional<HostLine> lineFor(String topic, int number) {
        return Optional.ofNullable(byTopic.get(topic)).map(lines -> lines.get(number % lines.size()));
    }
}
