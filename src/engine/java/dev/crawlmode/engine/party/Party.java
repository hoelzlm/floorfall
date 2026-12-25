package dev.crawlmode.engine.party;

import java.util.List;
import java.util.UUID;

public record Party(int id, String name, UUID leader, List<UUID> members) {
    public Party {
        members = List.copyOf(members);
    }
}
