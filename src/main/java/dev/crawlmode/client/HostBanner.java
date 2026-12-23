package dev.crawlmode.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

final class HostBanner {
    private static final int BASE_TICKS = 40;
    private static final int FADE_TICKS = 8;

    record Shown(String text, float opacity) {}

    private final Deque<String> waiting = new ArrayDeque<>();
    private String current = "";
    private int age;
    private int lifetime;

    void say(String line) {
        if (!waiting.contains(line)) {
            waiting.add(line);
        }
    }

    boolean tick() {
        age++;
        if (age < lifetime) {
            return false;
        }
        age = 0;
        lifetime = 0;
        if (waiting.isEmpty()) {
            return false;
        }
        current = waiting.remove();
        lifetime = BASE_TICKS + current.length();
        return true;
    }

    Optional<Shown> shown() {
        if (lifetime == 0) {
            return Optional.empty();
        }
        float opacity = Math.min(1f, Math.min(age + 1, lifetime - age) / (float) FADE_TICKS);
        return Optional.of(new Shown(current, opacity));
    }

    void clear() {
        waiting.clear();
        age = 0;
        lifetime = 0;
    }
}
