package dev.crawlmode.adapter;

import dev.crawlmode.creature.CreatureCombat;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.Triggers;
import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.boss.BossKill;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.boss.GateGeometry;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapRect;
import dev.crawlmode.mercy.Culprits;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class BossAdapter {
    private static final int FLOOR_MAP_INTERVAL_TICKS = 5;
    private static final BlockState GATE_STATE = Blocks.IRON_BARS.defaultBlockState();

    private record FloorBosses(FloorLayout layout, BossPlan plan, BossEncounter encounter,
            Map<GateGeometry.Pos, Gate> gateBlocks, Map<String, MapCell> places, Map<String, UUID> spawned,
            Set<BossPlacement> waiting, Map<String, UUID> struck) {
        void missing(Entity boss) {
            if (spawned.values().remove(boss.getUUID())) {
                CreatureCombat.factionLedBy((Mob) boss).flatMap(plan::of).ifPresent(waiting::add);
            }
        }

        void lose(String factionId) {
            places.remove(factionId);
            spawned.remove(factionId);
        }
    }

    private static final Map<Integer, FloorBosses> FLOORS = new HashMap<>();

    private BossAdapter() {}

    static void register(Consumer<Event> lootGranted) {
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
            Entity.RemovalReason reason = event.getEntity().getRemovalReason();
            if (event.getEntity() instanceof Mob boss && boss.level() instanceof ServerLevel level && reason != null && !reason.shouldSave()) {
                Floors.lookup(level, FLOORS).ifPresent(floor -> floor.missing(boss));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getEntity() instanceof Mob boss && boss.level() instanceof ServerLevel level) {
                Floors.lookup(level, FLOORS).ifPresent(floor -> CreatureCombat.factionLedBy(boss).ifPresent(factionId ->
                        Culprits.behind(event.getSource().getEntity()).filter(id -> crawlerIn(level, id).isPresent())
                                .ifPresent(id -> floor.struck().put(factionId, id))));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof Mob boss && boss.level() instanceof ServerLevel level) {
                Floors.lookup(level, FLOORS).ifPresent(floor -> CreatureCombat.factionLedBy(boss).ifPresent(floor::lose));
            }
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
                return;
            }
            Floors.lookup(level, FLOORS).ifPresent(floor -> CreatureCombat.factionLedBy(mob).ifPresent(factionId -> {
                Optional<ServerPlayer> killer = KillCredit.of(event).filter(player -> !player.isSpectator())
                        .or(() -> Culprits.behind(event.getSource().getEntity()).flatMap(id -> crawlerIn(level, id)))
                        .or(() -> Optional.ofNullable(floor.struck().get(factionId)).flatMap(id -> crawlerIn(level, id)))
                        .or(() -> nearestCrawler(level, mob));
                Set<UUID> near = KillCredit.near(mob);
                floor.encounter().onBossKilled(factionId, killer.map(ServerPlayer::getUUID)).ifPresent(kill -> {
                    applyKill(level, floor, killer, kill, near, lootGranted);
                    killer.ifPresent(crawler -> lootGranted.accept(
                            new Event.Triggered(crawler.getUUID(), Triggers.bossKillOf(factionId), near)));
                    killer.ifPresent(crawler -> revealArea(floor, factionId, mob, crawler, near, lootGranted));
                });
            }));
        });
    }

    private static Optional<ServerPlayer> crawlerIn(ServerLevel level, UUID id) {
        return level.players().stream().filter(player -> !player.isSpectator() && player.getUUID().equals(id)).findFirst();
    }

    private static Optional<ServerPlayer> nearestCrawler(ServerLevel level, Mob mob) {
        return level.players().stream().filter(player -> !player.isSpectator() && player.distanceTo(mob) <= FloorTemplate.SIZE)
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(mob)));
    }

    static List<ServerPlayer> audience(ServerLevel level, Mob boss, String factionId) {
        Optional<FloorBosses> floor = Floors.lookup(level, FLOORS);
        Optional<Integer> area = floor.flatMap(bosses -> bosses.plan().of(factionId)).map(BossPlacement::area)
                .filter(own -> areaAt(floor.get(), boss).equals(Optional.of(own)));
        return level.players().stream().filter(player -> area.isPresent() ? areaAt(floor.get(), player).equals(area)
                : player.distanceTo(boss) <= FloorTemplate.SIZE).toList();
    }

    private static Optional<Integer> areaAt(FloorBosses floor, Entity entity) {
        return floor.layout().cellAt(entity.getX(), entity.getZ()).map(Cell::area);
    }

    static void tick(MinecraftServer server, Consumer<Event> handle) {
        if (server.getTickCount() % FLOOR_MAP_INTERVAL_TICKS != 0) {
            return;
        }
        FLOORS.forEach((number, floor) -> {
            ServerLevel level = server.getLevel(Floors.key(number));
            if (level != null) {
                floor.waiting().stream().filter(place -> level.hasChunkAt(new BlockPos(place.x(), place.y(), place.z()))).toList()
                        .forEach(place -> spawnBoss(level, floor, place));
                floor.spawned().forEach((factionId, id) -> {
                    Entity boss = level.getEntity(id);
                    if (boss != null) {
                        floor.places().put(factionId, new MapCell(boss.getBlockX(), boss.getBlockZ()));
                        CreatureCombat.showBar(level, boss);
                    }
                });
            }
            handle.accept(new Event.BossesLocated(number, List.copyOf(floor.places().values())));
        });
    }

    static Bosses loadBosses() {
        return Bosses.shipped(FactionMobs.factions());
    }

    static void init(int floor, FloorLayout floorLayout, FactionAreas areas, long seed) {
        Bosses bosses = loadBosses();
        BossPlan plan = BossPlan.generate(floorLayout, areas, FactionMobs.factions().forFloor(floor), bosses, FactionMobs::bodyOf, seed);
        Map<GateGeometry.Pos, Gate> gateBlocks = new HashMap<>();
        for (Gate gate : floorLayout.gates()) {
            for (GateGeometry.Pos p : GateGeometry.blocks(floorLayout, gate)) {
                gateBlocks.put(p, gate);
            }
        }
        Map<String, MapCell> places = new HashMap<>();
        plan.placements().forEach(p -> places.put(p.def().factionId(), new MapCell(p.x(), p.z())));
        FLOORS.put(floor, new FloorBosses(floorLayout, plan, new BossEncounter(floorLayout, areas, plan), gateBlocks,
                places, new HashMap<>(), new HashSet<>(), new HashMap<>()));
    }

    static Set<CellPos> bossCells(int floor) {
        FloorBosses f = FLOORS.get(floor);
        return f == null ? Set.of() : f.plan().placements().stream()
                .map(p -> CellPos.containing(p.x(), p.z())).collect(Collectors.toSet());
    }

    static void clear() {
        FLOORS.clear();
    }

    static BossEncounter.Snapshot snapshot(int floor) {
        return FLOORS.get(floor).encounter().snapshot();
    }

    static void restore(int floor, BossEncounter.Snapshot saved) {
        FloorBosses bosses = FLOORS.get(floor);
        bosses.encounter().restore(saved);
        saved.dead().forEach(bosses::lose);
    }

    static void discard(int floor) {
        FLOORS.remove(floor);
    }

    static boolean isClosedGateBlock(int floor, int x, int y, int z) {
        FloorBosses f = FLOORS.get(floor);
        Gate gate = f == null ? null : f.gateBlocks().get(new GateGeometry.Pos(x, y, z));
        return gate != null && f.encounter().isGateClosed(gate);
    }

    static void onCellBuilt(ServerLevel level, int floor, Cell cell) {
        FloorBosses f = FLOORS.get(floor);
        if (f == null) {
            return;
        }
        for (Gate gate : f.layout().gates()) {
            if (gate.cell().equals(cell.pos()) && f.encounter().isGateClosed(gate)) {
                for (GateGeometry.Pos p : GateGeometry.blocks(f.layout(), gate)) {
                    level.setBlock(new BlockPos(p.x(), p.y(), p.z()), GATE_STATE, 2);
                }
            }
        }
        for (BossPlacement p : f.plan().placementsIn(cell.pos())) {
            if (!f.encounter().isDead(p.def().factionId())) {
                spawnBoss(level, f, p);
            }
        }
    }

    private static void spawnBoss(ServerLevel level, FloorBosses floor, BossPlacement placement) {
        Optional<Mob> boss = FactionMobs.spawnBoss(level, placement.def(), placement.x(), placement.y(), placement.z());
        boss.ifPresentOrElse(spawned -> {
            floor.spawned().put(placement.def().factionId(), spawned.getUUID());
            floor.waiting().remove(placement);
        }, () -> floor.waiting().add(placement));
    }

    private static void revealArea(FloorBosses floor, String factionId, Mob mob, ServerPlayer killer,
            Set<UUID> near, Consumer<Event> handle) {
        floor.plan().of(factionId).ifPresent(placement -> {
            List<MapRect> area = floor.layout().cells().stream()
                    .filter(cell -> cell.area() == placement.area())
                    .map(cell -> new MapRect(cell.pos().originX(), cell.pos().originZ(),
                            cell.pos().originX() + FloorTemplate.SIZE - 1, cell.pos().originZ() + FloorTemplate.SIZE - 1))
                    .toList();
            handle.accept(new Event.BossKilled(killer.getUUID(), placement.def().tier(), mob.getBlockX(), mob.getBlockZ(), area, near));
        });
    }

    private static void applyKill(ServerLevel level, FloorBosses floor, Optional<ServerPlayer> killer, BossKill kill,
            Set<UUID> near, Consumer<Event> lootGranted) {
        for (Gate gate : kill.openedGates()) {
            for (GateGeometry.Pos p : GateGeometry.blocks(floor.layout(), gate)) {
                BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
                if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.IRON_BARS)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        if (!kill.openedGates().isEmpty()) {
            level.players().forEach(p -> p.sendSystemMessage(HostChat.say("A gate has opened.")));
        }
        kill.revealedStairwell().ifPresent(stairwell -> lootGranted.accept(new Event.StairwellRevealed(stairwell,
                level.players().stream().collect(Collectors.toMap(ServerPlayer::getUUID,
                        player -> new MapCell(player.getBlockX(), player.getBlockZ()))), level.getRandom().nextLong())));
        kill.loot().ifPresent(loot -> lootGranted.accept(
                new Event.LootBoxGranted(loot.crawler(), loot.tier(), loot.source(), near)));
        kill.trophy().ifPresent(lootGranted);
        killer.ifPresent(crawler -> lootGranted.accept(new Event.Triggered(crawler.getUUID(), Triggers.BOSS_KILL, near)));
    }
}
