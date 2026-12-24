package dev.crawlmode.calling;

import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.engine.calling.Punch;
import java.util.Optional;
import java.util.UUID;

public interface CallingHooks {
    Optional<Passive> passive(UUID crawler);

    Optional<Punch> punch(UUID crawler);

    boolean isChoosing(UUID crawler);

    long viewers(UUID crawler);
}
