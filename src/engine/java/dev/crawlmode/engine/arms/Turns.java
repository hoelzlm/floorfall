package dev.crawlmode.engine.arms;

import java.util.HashMap;
import java.util.Map;

public final class Turns {
    private final Map<Integer, Long> lastStruck = new HashMap<>();
    private final int pause;

    public Turns(int pause) {
        this.pause = pause;
    }

    public boolean take(int monster, long now) {
        Long last = lastStruck.get(monster);
        if (last != null && now - last < pause) {
            return false;
        }
        lastStruck.put(monster, now);
        return true;
    }
}
