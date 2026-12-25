package dev.crawlmode.engine;

import java.util.Optional;

public interface HostLineSource {
    Optional<HostLine> lineFor(String topic);

    default Optional<HostLine> lineFor(String topic, int number) {
        return lineFor(topic);
    }

    HostLineSource SILENT = topic -> Optional.empty();
}
