package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public record Domains(List<String> factionOrder, List<Domain> all) {
    public static final Domains NONE = new Domains(List.of(), List.of());

    private static final class Shipped {
        private static final List<Domains> FLOORS = FloorSpec.ALL.stream().map(Shipped::read).toList();

        private static Domains read(FloorSpec spec) {
            List<String> order = new ArrayList<>();
            FloorFile.FACTIONS.of(spec).forEachLine(line -> {
                OptionLine parsed = OptionLine.parse(line);
                if (parsed.tokens().getFirst().equals("faction")) {
                    order.add(parsed.tokens().get(1));
                }
            });
            List<Domain> domains = new ArrayList<>();
            FloorFile.BOSSES.of(spec).forEachLine(line -> {
                OptionLine parsed = OptionLine.parse(line);
                if (parsed.tokens().getFirst().equals(Domain.KEYWORD)) {
                    domains.add(Domain.parse(parsed));
                }
            });
            return new Domains(order, domains);
        }
    }

    public Domains {
        factionOrder = List.copyOf(factionOrder);
        all = List.copyOf(all);
    }

    public static Domains shippedOn(int floor) {
        return floor < 1 || floor > Shipped.FLOORS.size() ? NONE : Shipped.FLOORS.get(floor - 1);
    }

    public static List<Domain> allShipped() {
        return Shipped.FLOORS.stream().flatMap(floor -> floor.all().stream()).toList();
    }

    public List<Set<Integer>> seatParents(int areas) {
        int ordinary = areas - all.size();
        return all.stream().map(domain -> IntStream.range(1, ordinary)
                .filter(area -> domain.factions().contains(factionOrder.get((area - 1) % factionOrder.size())))
                .boxed().collect(Collectors.toUnmodifiableSet())).toList();
    }
}
