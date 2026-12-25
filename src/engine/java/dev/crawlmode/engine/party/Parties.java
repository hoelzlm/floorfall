package dev.crawlmode.engine.party;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public final class Parties implements Saved<Parties.Snapshot> {
    public static final int MOST_MEMBERS = 10;
    public static final int IN_PERSON_BLOCKS = 16;
    public static final int SHARING_BLOCKS = 48;
    public static final int MOST_COIN_TIMES = 3;
    private static final int SHORTEST_NAME = 3;
    private static final int LONGEST_NAME = 24;
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}]++(?:[ '\\-][\\p{L}\\p{N}]++)*+");
    private static final Pattern UNPRINTABLE = Pattern.compile("[§\\p{Cc}]");
    private static final long INVITATION_TICKS = 2_400;
    private static final long COUNTDOWN_TICKS = 200;
    private static final long QUIET_TICKS = 300;
    private static final int FEWEST_TO_START = 2;

    public interface Crawl {
        Set<UUID> online();

        boolean singlePlayer();

        boolean begun();

        boolean fallen(UUID crawler);

        int floor(UUID crawler);
    }

    public record Invitation(UUID from, UUID to, int party, long expiresAt, boolean declined) {}

    public record Snapshot(Map<UUID, String> names, Map<Integer, Party> parties, int founded, List<Invitation> invitations) {
        public Snapshot {
            names = Map.copyOf(names);
            parties = Map.copyOf(parties);
            invitations = List.copyOf(invitations);
        }
    }

    private final Clock clock;
    private final HostLineSource host;
    private final Crawl crawl;
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<Integer, Party> parties = new TreeMap<>();
    private final List<Invitation> invitations = new ArrayList<>();
    private int founded;
    private final Set<UUID> ready = new LinkedHashSet<>();
    private long countdownEndsAt;
    private long quietUntil;
    private final Map<UUID, PartyView> shown = new HashMap<>();

    public Parties(Clock clock, HostLineSource host, Crawl crawl) {
        this.clock = clock;
        this.host = host;
        this.crawl = crawl;
    }

    public Optional<Party> of(UUID crawler) {
        return parties.values().stream().filter(party -> party.members().contains(crawler)).findFirst();
    }

    public boolean mates(UUID one, UUID other) {
        return !one.equals(other) && of(one).map(party -> party.members().contains(other)).orElse(false);
    }

    public List<Party> all() {
        return List.copyOf(parties.values());
    }

    public PartyView view(UUID crawler) {
        List<PartyView.Offer> offers = invitations.stream()
                .filter(invitation -> invitation.to().equals(crawler) && open(invitation))
                .map(invitation -> new PartyView.Offer(parties.get(invitation.party()).name(), nameOf(invitation.from())))
                .toList();
        return of(crawler).map(party -> new PartyView(party.name(), party.members().stream().map(member -> new PartyView.Member(
                member, nameOf(member), member.equals(party.leader()), crawl.online().contains(member), crawl.fallen(member),
                ready.contains(member), crawl.floor(member))).toList(), offers))
                .orElseGet(() -> new PartyView("", List.of(), offers));
    }

    public PartyBoard board(UUID viewer) {
        Optional<Party> own = of(viewer);
        List<PartyBoard.Listing> listings = parties.values().stream().map(party -> new PartyBoard.Listing(party.name(),
                party.members().contains(viewer), party.members().stream().map(member -> new PartyBoard.Entry(nameOf(member),
                        member.equals(party.leader()), crawl.online().contains(member), crawl.fallen(member),
                        ready.contains(member))).toList())).toList();
        List<PartyBoard.Unattached> alone = crawl.online().stream().filter(crawler -> of(crawler).isEmpty())
                .map(crawler -> new PartyBoard.Unattached(nameOf(crawler), ready.contains(crawler)))
                .sorted(Comparator.comparing(PartyBoard.Unattached::name, String.CASE_INSENSITIVE_ORDER)).toList();
        boolean leads = own.map(party -> acting(party).equals(viewer)).orElse(false);
        int readyCount = (int) crawl.online().stream().filter(ready::contains).count();
        return new PartyBoard(nameOf(viewer), listings, alone, view(viewer).invitations(), leads, ready.contains(viewer),
                readyCount, crawl.online().size(), crawl.begun());
    }

    public void named(UUID crawler, String name) {
        names.put(crawler, name);
    }

    public void showAgain(UUID crawler) {
        shown.remove(crawler);
    }

    public void left(UUID crawler) {
        ready.remove(crawler);
        shown.remove(crawler);
    }

    public void apocalypseBegins() {
        ready.clear();
        invitations.clear();
        countdownEndsAt = 0;
    }

    public List<Effect> order(UUID crawler, PartyOrder order) {
        return switch (order) {
            case PartyOrder.Found found -> found(crawler, found.name());
            case PartyOrder.Rename rename -> rename(crawler, rename.name());
            case PartyOrder.Invite invite -> invite(crawler, invite);
            case PartyOrder.Accept accept -> accept(crawler, accept.party());
            case PartyOrder.Decline decline -> decline(crawler, decline.party());
            case PartyOrder.Leave ignored -> leave(crawler);
            case PartyOrder.Kick kick -> kick(crawler, kick.crawler());
            case PartyOrder.Lead lead -> lead(crawler, lead.crawler());
            case PartyOrder.Ready wish -> ready(crawler, wish.ready());
            case PartyOrder.Say say -> say(crawler, say.text());
        };
    }

    public List<Effect> latecomer(UUID crawler) {
        return parties.isEmpty() || of(crawler).isPresent() ? List.of() : tell(crawler, "party.latecomer");
    }

    public List<Effect> tick() {
        invitations.removeIf(invitation -> clock.nowTicks() >= invitation.expiresAt());
        boolean everybody = !crawl.begun() && enoughAreOnline() && ready.containsAll(crawl.online());
        if (countdownEndsAt != 0 && !everybody) {
            countdownEndsAt = 0;
            quietUntil = clock.nowTicks() + QUIET_TICKS;
            return tellAll(crawl.online(), "party.countdown.stopped", UnaryOperator.identity());
        }
        if (countdownEndsAt == 0 && everybody && clock.nowTicks() >= quietUntil) {
            countdownEndsAt = clock.nowTicks() + COUNTDOWN_TICKS;
            return tellAll(crawl.online(), "party.countdown",
                    text -> text.replace("{seconds}", Long.toString(COUNTDOWN_TICKS / 20)));
        }
        return List.of();
    }

    private boolean enoughAreOnline() {
        return crawl.online().size() >= (crawl.singlePlayer() ? 1 : FEWEST_TO_START);
    }

    public boolean isAboutToStart() {
        return countdownEndsAt != 0;
    }

    public long ticksToTheStart() {
        return countdownEndsAt == 0 ? Long.MAX_VALUE : Math.max(0, countdownEndsAt - clock.nowTicks());
    }

    public boolean startIsDue() {
        return countdownEndsAt != 0 && clock.nowTicks() >= countdownEndsAt;
    }

    public List<Effect> updates() {
        Set<UUID> concerned = new LinkedHashSet<>();
        parties.values().forEach(party -> concerned.addAll(party.members()));
        invitations.forEach(invitation -> concerned.add(invitation.to()));
        concerned.addAll(shown.keySet());
        concerned.retainAll(crawl.online());
        List<Effect> effects = new ArrayList<>();
        for (UUID crawler : concerned) {
            PartyView now = view(crawler);
            if (!now.equals(shown.getOrDefault(crawler, PartyView.NONE))) {
                shown.put(crawler, now);
                effects.add(new Effect.ShowParty(crawler, now));
            }
        }
        return effects;
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(names, parties, founded, invitations);
    }

    @Override
    public void restore(Snapshot snapshot) {
        names.clear();
        names.putAll(snapshot.names());
        parties.clear();
        parties.putAll(snapshot.parties());
        founded = snapshot.founded();
        invitations.clear();
        invitations.addAll(snapshot.invitations());
    }

    private List<Effect> found(UUID crawler, String wanted) {
        if (of(crawler).isPresent()) {
            return tell(crawler, "party.already-in");
        }
        String name = wanted.isBlank() ? nameOf(crawler) + "'s Party" : wanted.strip();
        Optional<String> refusal = refusalOfName(name, 0);
        if (refusal.isPresent()) {
            return tell(crawler, refusal.get());
        }
        Party party = new Party(++founded, name, crawler, List.of(crawler));
        parties.put(party.id(), party);
        return tell(crawler, "party.founded", party, crawler);
    }

    private List<Effect> rename(UUID crawler, String wanted) {
        return asLeader(crawler, party -> {
            String name = wanted.strip();
            Optional<String> refusal = refusalOfName(name, party.id());
            if (refusal.isPresent()) {
                return tell(crawler, refusal.get());
            }
            Party renamed = new Party(party.id(), name, party.leader(), party.members());
            parties.put(party.id(), renamed);
            return tell(crawler, "party.renamed", renamed, crawler);
        });
    }

    private Optional<String> refusalOfName(String name, int own) {
        if (name.length() < SHORTEST_NAME || name.length() > LONGEST_NAME || !NAME.matcher(name).matches()) {
            return Optional.of("party.bad-name");
        }
        return parties.values().stream().anyMatch(other -> other.id() != own && other.name().equalsIgnoreCase(name))
                ? Optional.of("party.name-taken") : Optional.empty();
    }

    private List<Effect> invite(UUID crawler, PartyOrder.Invite invite) {
        Party party = of(crawler).orElse(null);
        if (party == null) {
            return tell(crawler, "party.none");
        }
        UUID target = crawl.online().stream().filter(online -> nameOf(online).equalsIgnoreCase(invite.crawler()))
                .findFirst().orElse(null);
        if (target == null) {
            return tell(crawler, "party.unknown");
        }
        String refusal = target.equals(crawler) ? "party.self"
                : crawl.fallen(crawler) || crawl.fallen(target) ? "party.fallen"
                : of(target).isPresent() ? "party.has-party"
                : party.members().size() >= MOST_MEMBERS ? "party.full"
                : crawl.begun() && !invite.near().contains(target) ? "party.too-far"
                : invitations.stream().anyMatch(sent -> sent.to().equals(target) && clock.nowTicks() < sent.expiresAt()
                        && (sent.from().equals(crawler) || sent.party() == party.id())) ? "party.already-invited"
                : null;
        if (refusal != null) {
            return tell(crawler, refusal);
        }
        invitations.add(new Invitation(crawler, target, party.id(), clock.nowTicks() + INVITATION_TICKS, false));
        List<Effect> effects = new ArrayList<>(tell(target, "party.invitation", party, crawler));
        effects.add(new Effect.PartyInvitation(target, party.name(), nameOf(crawler)));
        effects.addAll(tell(crawler, "party.invited", party, target));
        return effects;
    }

    private boolean open(Invitation invitation) {
        return !invitation.declined() && clock.nowTicks() < invitation.expiresAt() && parties.containsKey(invitation.party());
    }

    private Optional<Invitation> offered(UUID crawler, String partyName) {
        return invitations.stream()
                .filter(sent -> sent.to().equals(crawler) && open(sent)
                        && (partyName.isBlank() || parties.get(sent.party()).name().equalsIgnoreCase(partyName.strip())))
                .reduce((older, newer) -> newer);
    }

    private List<Effect> accept(UUID crawler, String partyName) {
        if (of(crawler).isPresent()) {
            return tell(crawler, "party.already-in");
        }
        if (crawl.fallen(crawler)) {
            return tell(crawler, "party.fallen");
        }
        Invitation invitation = offered(crawler, partyName).orElse(null);
        if (invitation == null) {
            return tell(crawler, "party.no-invitation");
        }
        Party party = parties.get(invitation.party());
        if (party.members().size() >= MOST_MEMBERS) {
            return tell(crawler, "party.full");
        }
        List<UUID> members = new ArrayList<>(party.members());
        members.add(crawler);
        Party grown = new Party(party.id(), party.name(), party.leader(), members);
        parties.put(grown.id(), grown);
        invitations.remove(invitation);
        return tellAll(members, "party.joined", grown, crawler);
    }

    private List<Effect> decline(UUID crawler, String partyName) {
        Invitation invitation = offered(crawler, partyName).orElse(null);
        if (invitation == null) {
            return tell(crawler, "party.no-invitation");
        }
        invitations.set(invitations.indexOf(invitation),
                new Invitation(invitation.from(), crawler, invitation.party(), invitation.expiresAt(), true));
        return tell(invitation.from(), "party.declined", parties.get(invitation.party()), crawler);
    }

    private List<Effect> leave(UUID crawler) {
        return of(crawler).map(party -> drop(party, crawler, "party.you-left")).orElseGet(() -> tell(crawler, "party.none"));
    }

    private List<Effect> kick(UUID crawler, String name) {
        return asLeader(crawler, party -> member(party, name).filter(target -> !target.equals(crawler))
                .map(target -> drop(party, target, "party.kicked"))
                .orElseGet(() -> tell(crawler, "party.not-member")));
    }

    private List<Effect> drop(Party party, UUID crawler, String topic) {
        List<UUID> members = new ArrayList<>(party.members());
        members.remove(crawler);
        if (members.isEmpty()) {
            parties.remove(party.id());
            return tell(crawler, "party.disbanded", party, crawler);
        }
        boolean led = party.leader().equals(crawler);
        Party rest = new Party(party.id(), party.name(), led ? members.getFirst() : party.leader(), members);
        parties.put(rest.id(), rest);
        List<Effect> effects = new ArrayList<>(tell(crawler, topic, rest, crawler));
        effects.addAll(tellAll(members, "party.left", rest, crawler));
        if (led) {
            effects.addAll(tellAll(members, "party.lead", rest, rest.leader()));
        }
        return effects;
    }

    private List<Effect> lead(UUID crawler, String name) {
        return asLeader(crawler, party -> {
            UUID target = member(party, name).orElse(null);
            if (target == null || target.equals(party.leader())) {
                return tell(crawler, "party.not-member");
            }
            Party led = new Party(party.id(), party.name(), target, party.members());
            parties.put(led.id(), led);
            return tellAll(led.members(), "party.lead", led, target);
        });
    }

    private Optional<UUID> member(Party party, String name) {
        return party.members().stream().filter(member -> nameOf(member).equalsIgnoreCase(name)).findFirst();
    }

    private List<Effect> asLeader(UUID crawler, Function<Party, List<Effect>> action) {
        Party party = of(crawler).orElse(null);
        if (party == null) {
            return tell(crawler, "party.none");
        }
        return acting(party).equals(crawler) ? action.apply(party) : tell(crawler, "party.not-leader");
    }

    private UUID acting(Party party) {
        return crawl.online().contains(party.leader()) ? party.leader()
                : party.members().stream().filter(crawl.online()::contains).findFirst().orElse(party.leader());
    }

    private List<Effect> ready(UUID crawler, boolean wish) {
        if (crawl.begun()) {
            return tell(crawler, "party.too-late");
        }
        if (!(wish ? ready.add(crawler) : ready.remove(crawler))) {
            return List.of();
        }
        if (!wish) {
            return tell(crawler, "party.unready");
        }
        return tell(crawler, enoughAreOnline() ? "party.ready" : "party.ready.alone");
    }

    private List<Effect> say(UUID crawler, String text) {
        Party party = of(crawler).orElse(null);
        if (party == null) {
            return tell(crawler, "party.none");
        }
        String plain = UNPRINTABLE.matcher(text).replaceAll("").strip();
        return plain.isEmpty() ? List.of() : party.members().stream().filter(crawl.online()::contains)
                .<Effect>map(member -> new Effect.PartySays(member, nameOf(crawler), plain)).toList();
    }

    public String nameOf(UUID crawler) {
        return names.getOrDefault(crawler, "somebody");
    }

    private List<Effect> tell(UUID crawler, String topic) {
        return tellAll(List.of(crawler), topic, UnaryOperator.identity());
    }

    private List<Effect> tell(UUID crawler, String topic, Party party, UUID about) {
        return tellAll(List.of(crawler), topic, party, about);
    }

    private List<Effect> tellAll(Iterable<UUID> crawlers, String topic, Party party, UUID about) {
        return tellAll(crawlers, topic, text -> text.replace("{party}", party.name()).replace("{name}", nameOf(about)));
    }

    private List<Effect> tellAll(Iterable<UUID> crawlers, String topic, UnaryOperator<String> filled) {
        List<Effect> effects = new ArrayList<>();
        host.lineFor(topic).map(line -> new HostLine(line.topic(), filled.apply(line.text()))).ifPresent(line -> {
            for (UUID crawler : crawlers) {
                if (crawl.online().contains(crawler)) {
                    effects.add(new Effect.HostSays(crawler, line));
                }
            }
        });
        return effects;
    }
}
