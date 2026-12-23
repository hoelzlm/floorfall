package dev.crawlmode.engine.handbook;

public sealed interface HandbookPart {
    record Words(String text) implements HandbookPart {}

    record Key(String key) implements HandbookPart {}

    record Name(String key) implements HandbookPart {}
}
