package dev.crawlmode.engine;

public final class ModId {
    public static final String VALUE = "crawlmode";

    private ModId() {}

    public static String of(String path) {
        return VALUE + ":" + path;
    }
}
