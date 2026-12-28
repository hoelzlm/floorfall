package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.floorgen.Gate;
import java.util.List;
import java.util.Optional;

public final class FactionAreas {
    private final List<Faction> factions;
    private final List<Domain> domains;
    private final int areaCount;

    private FactionAreas(List<Faction> factions, List<Domain> domains, int areaCount) {
        this.factions = factions;
        this.domains = domains;
        this.areaCount = areaCount;
    }

    public static FactionAreas assign(List<Faction> factions, int areaCount) {
        List<String> ids = factions.stream().map(Faction::id).toList();
        List<Domain> shipped = factions.isEmpty() ? List.of() : Domains.shippedOn(factions.getFirst().floor()).all().stream()
                .filter(domain -> ids.containsAll(domain.factions())).toList();
        return assign(factions, shipped, areaCount);
    }

    public static FactionAreas assign(List<Faction> factions, List<Domain> domains, int areaCount) {
        if (areaCount - 1 - domains.size() < factions.size()) {
            throw new IllegalArgumentException("not enough areas for " + factions.size() + " factions and " + domains.size() + " Seats");
        }
        return new FactionAreas(List.copyOf(factions), List.copyOf(domains), areaCount);
    }

    private int firstSeat() {
        return areaCount - domains.size();
    }

    public Optional<Faction> factionOf(int area) {
        if (area < 1 || area >= firstSeat()) {
            return Optional.empty();
        }
        return Optional.of(factions.get((area - 1) % factions.size()));
    }

    public Optional<Domain> domainOf(int area) {
        if (area < firstSeat() || area >= areaCount) {
            return Optional.empty();
        }
        return Optional.of(domains.get(area - firstSeat()));
    }

    public List<Domain> domains() {
        return domains;
    }

    public int seatOf(Domain domain) {
        int at = domains.indexOf(domain);
        if (at < 0) {
            throw new IllegalArgumentException(domain.id() + " is no Domain of this Floor");
        }
        return firstSeat() + at;
    }

    public List<Faction> vassalsOf(Domain domain) {
        return factions.stream().filter(faction -> domain.factions().contains(faction.id())).toList();
    }

    public List<String> keysOf(Gate gate) {
        return domainOf(gate.area()).map(Domain::factions)
                .orElseGet(() -> factionOf(gate.parentArea()).map(faction -> List.of(faction.id())).orElse(List.of()));
    }
}
