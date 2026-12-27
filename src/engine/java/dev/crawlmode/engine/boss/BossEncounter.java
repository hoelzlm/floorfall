package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.LootSource;
import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.save.Saved;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class BossEncounter implements Saved<BossEncounter.Snapshot> {
    public record Warning(UUID crawler, int area) {}

    public record Snapshot(Set<String> dead, Set<Warning> warned) {
        public Snapshot {
            dead = Set.copyOf(dead);
            warned = Set.copyOf(warned);
        }

        public Snapshot(Set<String> dead) {
            this(dead, Set.of());
        }
    }

    private final FloorLayout layout;
    private final FactionAreas areas;
    private final BossPlan plan;
    private final Set<String> dead = new LinkedHashSet<>();
    private final Set<Stairwell> revealed = new HashSet<>();
    private final Set<Warning> warned = new LinkedHashSet<>();

    public BossEncounter(FloorLayout layout, FactionAreas areas, BossPlan plan) {
        this.layout = layout;
        this.areas = areas;
        this.plan = plan;
    }

    public Optional<BossKill> onBossKilled(String bossId, UUID killer) {
        return onBossKilled(bossId, Optional.of(killer));
    }

    public Optional<BossKill> onBossKilled(String bossId, Optional<UUID> killer) {
        Optional<BossPlacement> placement = plan.of(bossId);
        if (placement.isEmpty() || !dead.add(bossId)) {
            return Optional.empty();
        }
        List<Gate> opened = layout.gates().stream()
                .filter(gate -> areas.keysOf(gate).contains(bossId) && !isGateClosed(gate)).toList();
        placement.get().reveals().ifPresent(revealed::add);
        BossDef boss = placement.get().def();
        return Optional.of(new BossKill(List.copyOf(opened), placement.get().reveals(),
                killer.map(crawler -> new Event.LootBoxGranted(crawler, boss.tier(), LootSource.BOSS_KILL)),
                killer.filter(crawler -> !boss.trophies().isEmpty())
                        .map(crawler -> new Event.TrophyWon(crawler, boss.tier(), boss.trophies())),
                areas.domains().stream().filter(domain -> domain.factions().contains(bossId) && !dead.contains(domain.id()))
                        .findFirst().map(this::stateOf)));
    }

    private SeatState stateOf(Domain domain) {
        return new SeatState(nameOf(domain.id()), domain.factions().stream().filter(id -> !dead.contains(id)).map(this::nameOf).toList());
    }

    private String nameOf(String bossId) {
        return plan.of(bossId).orElseThrow().def().name();
    }

    public Optional<SeatState> approaches(UUID crawler, CellPos cell) {
        for (Gate gate : layout.gates()) {
            Optional<Domain> domain = areas.domainOf(gate.area());
            if (gate.cell().equals(cell) && domain.isPresent() && isGateClosed(gate)
                    && warned.add(new Warning(crawler, gate.area()))) {
                return domain.map(this::stateOf);
            }
        }
        return Optional.empty();
    }

    public boolean isGateClosed(Gate gate) {
        return !Reachability.isOpen(gate, areas, dead);
    }

    public boolean isRevealed(Stairwell stairwell) {
        return revealed.contains(stairwell);
    }

    public boolean isDead(String bossId) {
        return dead.contains(bossId);
    }

    public Set<Integer> reachableAreas() {
        return Reachability.areas(layout, areas, dead);
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(dead, warned);
    }

    @Override
    public void restore(Snapshot snapshot) {
        dead.clear();
        revealed.clear();
        warned.clear();
        warned.addAll(snapshot.warned());
        for (String bossId : snapshot.dead()) {
            dead.add(bossId);
            plan.of(bossId).orElseThrow().reveals().ifPresent(revealed::add);
        }
    }
}
