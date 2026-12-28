package dev.crawlmode.engine.boss;

import java.util.List;

public record SeatState(String areaBoss, List<String> standing) {
    public SeatState {
        standing = List.copyOf(standing);
    }
}
