package dev.crawlmode.engine.calling;

import java.util.List;

final class CountWords {
    private static final List<String> SMALL = List.of("zero", "one", "two", "three", "four", "five", "six", "seven", "eight",
            "nine", "ten", "eleven", "twelve");

    private CountWords() {}

    static String of(int count) {
        return count < SMALL.size() ? SMALL.get(count) : String.valueOf(count);
    }
}
