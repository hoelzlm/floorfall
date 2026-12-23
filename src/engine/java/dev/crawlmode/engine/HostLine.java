package dev.crawlmode.engine;

public record HostLine(String topic, String text) {
    public static final String ASIDE_TOPICS = "audience.";

    public boolean aside() {
        return topic.startsWith(ASIDE_TOPICS);
    }
}
