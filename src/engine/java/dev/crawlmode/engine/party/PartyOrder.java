package dev.crawlmode.engine.party;

import java.util.Set;
import java.util.UUID;

public sealed interface PartyOrder {
    record Found(String name) implements PartyOrder {}

    record Rename(String name) implements PartyOrder {}

    record Invite(String crawler, Set<UUID> near) implements PartyOrder {
        public Invite {
            near = Set.copyOf(near);
        }
    }

    record Accept(String party) implements PartyOrder {}

    record Decline(String party) implements PartyOrder {}

    record Leave() implements PartyOrder {}

    record Kick(String crawler) implements PartyOrder {}

    record Lead(String crawler) implements PartyOrder {}

    record Ready(boolean ready) implements PartyOrder {}

    record Say(String text) implements PartyOrder {}
}
