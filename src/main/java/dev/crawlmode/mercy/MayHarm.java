package dev.crawlmode.mercy;

import java.util.UUID;

public interface MayHarm {
    boolean mayHarm(UUID by, UUID victim);
}
