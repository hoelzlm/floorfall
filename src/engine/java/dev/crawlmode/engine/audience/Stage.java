package dev.crawlmode.engine.audience;

import java.util.UUID;

public interface Stage {
    int floor(UUID crawler);

    double growth(UUID crawler);

    boolean canReceiveCrate(UUID crawler);
}
