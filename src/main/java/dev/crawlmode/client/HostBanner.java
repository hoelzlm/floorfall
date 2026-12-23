package dev.crawlmode.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

final class HostBanner {
    private static final int BASE_TICKS = 40;
    private static final int FADE_TICKS = 8;

    record Shown(String text, float opacity) {}

    private final Deque<String> waiting = new ArrayDeque<>();
    private String waitingAside = "";
    private String current = "";
    private boolean currentIsAside;
    private int age;
    private int lifetime;

    void say(String line, boolean aside) {
        if (aside) {
            waitingAside = line;
        } else if (!waiting.contains(line)) {
            waiting.add(line);
        }
    }

    boolean tick() {
        age++;
        boolean interrupted = currentIsAside && !waiting.isEmpty();
        if (age < lifetime && !interrupted) {
            return false;
        }
        age = 0;
        lifetime = 0;
        currentIsAside = waiting.isEmpty();
        if (currentIsAside && waitingAside.isEmpty()) {
            return false;
        }
        if (currentIsAside) {
            current = waitingAside;
            waitingAside = "";
        } else {
            current = waiting.remove();
        }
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
        waitingAside = "";
        age = 0;
        lifetime = 0;
    }
}
