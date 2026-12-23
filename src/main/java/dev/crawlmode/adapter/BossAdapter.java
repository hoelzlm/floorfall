package dev.crawlmode.adapter;

import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.Triggers;
import dev.crawlmode.engine.boss.BossDef;
import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.boss.BossKill;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.boss.GateGeometry;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.MobDef;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapRect;
import java.io.StringReader;
import java.util.HashMap;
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
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class BossAdapter {
    static final String DATA_KIND = "bosses";
    private static final int FLOOR_MAP_INTERVAL_TICKS = 5;
    private static final BlockState GATE_STATE = Blocks.IRON_BARS.defaultBlockState();

    private record FloorBosses(FloorLayout layout, BossPlan plan, BossEncounter encounter,
            Map<GateGeometry.Pos, Gate> gateBlocks, Map<String, MapCell> places, Map<String, UUID> spawned) {
        void lose(String factionId) {
            places.remove(factionId);
            spawned.remove(factionId);
        }
    }

    private static final Map<Integer, FloorBosses> FLOORS = new HashMap<>();

    private BossAdapter() {}

    static void register(Consumer<Event> lootGranted) {
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof Mob boss && boss.level() instanceof ServerLevel level) {
                Floors.lookup(level, FLOORS).ifPresent(floor -> factionLedBy(boss).ifPresent(floor::lose));
            }
            if (!(event.getEntity() instanceof Mob mob) || !(KillCredit.of(event).orElse(null) instanceof ServerPlayer killer)
                    || !(mob.level() instanceof ServerLevel level)) {
                return;
            }
            FloorBosses floor = Floors.lookup(level, FLOORS).orElse(null);
            if (floor == null) {
                return;
            }
            factionLedBy(mob).ifPresent(factionId -> floor.encounter().onBossKilled(factionId, killer.getUUID())
                    .ifPresent(kill -> {
                        applyKill(level, floor, killer, kill, lootGranted);
                        revealArea(floor, factionId, mob, killer, lootGranted);
                    }));
        });
    }

    private static Optional<String> factionLedBy(Mob mob) {
        return mob.entityTags().stream().filter(tag -> tag.startsWith(Bosses.MOB_TAG))
                .map(tag -> tag.substring(Bosses.MOB_TAG.length())).findFirst();
    }

    static void tick(MinecraftServer server, Consumer<Event> handle) {
        if (server.getTickCount() % FLOOR_MAP_INTERVAL_TICKS != 0) {
            return;
        }
        FLOORS.forEach((number, floor) -> {
            ServerLevel level = server.getLevel(Floors.key(number));
            if (level != null) {
                floor.spawned().forEach((factionId, id) -> {
                    Entity boss = level.getEntity(id);
                    if (boss != null) {
                        floor.places().put(factionId, new MapCell(boss.getBlockX(), boss.getBlockZ()));
                    }
                });
            }
            handle.accept(new Event.BossesLocated(number, List.copyOf(floor.places().values())));
        });
    }

    static Bosses loadBosses() {
        return Bosses.load(new StringReader(FloorSpec.readFactionData(DATA_KIND)), FactionMobs.factions());
    }

    static void init(int floor, FloorLayout floorLayout, FactionAreas areas, long seed) {
        Bosses bosses = loadBosses();
        BossPlan plan = BossPlan.generate(floorLayout, areas, FactionMobs.factions().forFloor(floor), bosses, seed);
        Map<GateGeometry.Pos, Gate> gateBlocks = new HashMap<>();
        for (Gate gate : floorLayout.gates()) {
            for (GateGeometry.Pos p : GateGeometry.blocks(floorLayout, gate)) {
                gateBlocks.put(p, gate);
            }
        }
        Map<String, MapCell> places = new HashMap<>();
        plan.placements().forEach(p -> places.put(p.def().factionId(), new MapCell(p.x(), p.z())));
        FLOORS.put(floor, new FloorBosses(floorLayout, plan, new BossEncounter(floorLayout, areas, plan), gateBlocks,
                places, new HashMap<>()));
    }

    static Set<CellPos> bossCells(int floor) {
        FloorBosses f = FLOORS.get(floor);
        return f == null ? Set.of() : f.plan().placements().stream()
                .map(p -> CellPos.containing(p.x(), p.z())).collect(Collectors.toSet());
    }

    static void clear() {
        FLOORS.clear();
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
        BossDef def = placement.def();
        MobDef mob = new MobDef(def.factionId(), Rank.ELITE, def.entity(), def.name(), def.health(), def.damage(), 1,
                def.gear(), List.of());
        Mob spawned = FactionMobs.spawn(level, new PlannedSpawn(mob, placement.x(), placement.y(), placement.z()));
        if (spawned != null) {
            spawned.addTag(Bosses.MOB_TAG + def.factionId());
            floor.spawned().put(def.factionId(), spawned.getUUID());
        } else {
            floor.lose(def.factionId());
        }
    }

    private static void revealArea(FloorBosses floor, String factionId, Mob mob, ServerPlayer killer, Consumer<Event> handle) {
        floor.plan().of(factionId).ifPresent(placement -> {
            List<MapRect> area = floor.layout().cells().stream()
                    .filter(cell -> cell.area() == placement.area())
                    .map(cell -> new MapRect(cell.pos().originX(), cell.pos().originZ(),
                            cell.pos().originX() + FloorTemplate.SIZE - 1, cell.pos().originZ() + FloorTemplate.SIZE - 1))
                    .toList();
            handle.accept(new Event.BossKilled(killer.getUUID(), placement.def().tier(), mob.getBlockX(), mob.getBlockZ(), area));
        });
    }

    private static void applyKill(ServerLevel level, FloorBosses floor, ServerPlayer killer, BossKill kill, Consumer<Event> lootGranted) {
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
        kill.revealedStairwell().ifPresent(w -> level.players().forEach(p -> p.sendSystemMessage(
                HostChat.say("A Stairwell is revealed at " + w.x() + " " + w.y() + " " + w.z() + "."))));
        lootGranted.accept(kill.loot());
        lootGranted.accept(new Event.Triggered(killer.getUUID(), Triggers.BOSS_KILL));
    }
}
