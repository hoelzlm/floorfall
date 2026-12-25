package dev.crawlmode.engine.party;

import java.util.List;

public record PartyBoard(String self, List<Listing> parties, List<Unattached> alone, List<PartyView.Offer> invitations,
        boolean leads, boolean ready, int readyCount, int present, boolean begun) {
    public record Listing(String name, boolean mine, List<Entry> members) {
        public Listing {
            members = List.copyOf(members);
        }
    }

    public record Entry(String name, boolean leader, boolean online, boolean fallen, boolean ready) {}

    public record Unattached(String name, boolean ready) {}

    public PartyBoard {
        parties = List.copyOf(parties);
        alone = List.copyOf(alone);
        invitations = List.copyOf(invitations);
    }
}
