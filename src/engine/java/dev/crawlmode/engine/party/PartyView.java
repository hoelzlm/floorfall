package dev.crawlmode.engine.party;

import java.util.List;
import java.util.UUID;

public record PartyView(String name, List<Member> members, List<Offer> invitations) {
    public static final PartyView NONE = new PartyView("", List.of(), List.of());

    public record Member(UUID crawler, String name, boolean leader, boolean online, boolean fallen, boolean ready, int floor) {}

    public record Offer(String party, String from) {}

    public PartyView {
        members = List.copyOf(members);
        invitations = List.copyOf(invitations);
    }
}
