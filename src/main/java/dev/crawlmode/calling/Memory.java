package dev.crawlmode.calling;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;

final class Memory<T> {
    private final Map<UUID, T> byCrawler = new HashMap<>();
    private final Supplier<T> blank;

    Memory(Supplier<T> blank) {
        this.blank = blank;
    }

    T of(Entity crawler) {
        return byCrawler.computeIfAbsent(crawler.getUUID(), id -> blank.get());
    }

    void forget(UUID crawler) {
        byCrawler.remove(crawler);
    }

    void forgetAll() {
        byCrawler.clear();
    }
}
