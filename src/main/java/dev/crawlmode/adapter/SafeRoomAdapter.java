package dev.crawlmode.adapter;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.SafeRoomRules;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.npc.Npc;
import dev.crawlmode.npc.NpcTypes;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.slf4j.Logger;

final class SafeRoomAdapter {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ROOM_PREFIX = "safe_room_";
    private static final BlockPos ROOM_ORIGIN = new BlockPos(-8, 64, -8);
    private static final int TEMPLATE_FLOOR = 1;
    private static final int PANTRY_SLOTS = 27;

    static final String RULES_RESOURCE = "/data/crawlmode/saferoom/rules.txt";
    private static final String ROOM_RESOURCE = "/data/crawlmode/saferoom/room.txt";
    private static final FloorTemplate ROOM = loadRoom();
    private static final BlockPos ROOM_EXIT = at(ROOM.markers(FloorTemplate.Furniture.EXIT_DOOR).getFirst());
    private static final BlockPos ROOM_SPAWN = at(ROOM.markers(FloorTemplate.Furniture.ARRIVAL).getFirst());
    private static final BlockPos ROOM_BUFFET = at(ROOM.markers(FloorTemplate.Furniture.FOOD_POT).getFirst());

    private static final Map<UUID, ServerLevel> ROOMS = new HashMap<>();
    private static final Map<Integer, List<DoorPos>> DOORS = new HashMap<>();
    private static final Map<UUID, Effect.EnterSafeRoom> PENDING_ENTRIES = new LinkedHashMap<>();

    private SafeRoomAdapter() {}

    static void register(Consumer<Event> events) {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
                return;
            }
            Level level = event.getLevel();
            BlockPos p = event.getPos();
            UUID crawler = event.getEntity().getUUID();
            if (isRoomOf(level, crawler)) {
                onRoomClick(event, p, crawler, events);
                return;
            }
            doorAt(level, p).ifPresent(door -> {
                event.setCanceled(true);
                events.accept(new Event.SafeRoomDoorUsed(crawler, door));
            });
        });
    }

    private static void onRoomClick(PlayerInteractEvent.RightClickBlock event, BlockPos p, UUID crawler,
            Consumer<Event> events) {
        if (event.getLevel().getBlockState(p).getBlock() instanceof BedBlock) {
            event.setCanceled(true);
        } else if (p.equals(ROOM_BUFFET)) {
            event.setCanceled(true);
            events.accept(new Event.BuffetUsed(crawler));
        } else if (p.equals(ROOM_EXIT) || p.equals(ROOM_EXIT.above())) {
            event.setCanceled(true);
            events.accept(new Event.SafeRoomExited(crawler));
        }
    }

    private static Optional<DoorPos> doorAt(Level level, BlockPos p) {
        return Floors.lookup(level, DOORS).stream().flatMap(List::stream)
                .filter(d -> d.occupies(p.getX(), p.getY(), p.getZ()))
                .findFirst();
    }

    static void registerRules(Predicate<UUID> inSafeRoom) {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            boolean victimSafe = event.getEntity() instanceof ServerPlayer p && inSafeRoom.test(p.getUUID());
            boolean attackerSafe = event.getSource().getEntity() instanceof ServerPlayer a
                    && inSafeRoom.test(a.getUUID());
            if (victimSafe || attackerSafe) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((FinalizeSpawnEvent event) -> {
            if (ROOMS.containsValue(event.getLevel().getLevel())) {
                event.setSpawnCancelled(true);
            }
        });
    }

    static SafeRoomRules loadRules() {
        try (InputStream in = SafeRoomAdapter.class.getResourceAsStream(RULES_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RULES_RESOURCE);
            }
            SafeRoomRules rules = SafeRoomRules.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            if (rules.pantry().size() > PANTRY_SLOTS) {
                throw new IllegalStateException("More than " + PANTRY_SLOTS + " pantry lines in " + RULES_RESOURCE);
            }
            ROOM.paletteBlocks().forEach(SafeRoomAdapter::parse);
            return rules;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void startRegeneration(MinecraftServer server, Effect.StartSafeRoomRegeneration start) {
        ServerPlayer player = server.getPlayerList().getPlayer(start.crawler());
        if (player != null) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, MobEffectInstance.INFINITE_DURATION,
                    start.amplifier(), true, false));
        }
    }

    static void stopRegeneration(MinecraftServer server, Effect.StopSafeRoomRegeneration stop) {
        ServerPlayer player = server.getPlayerList().getPlayer(stop.crawler());
        if (player != null) {
            player.removeEffect(MobEffects.REGENERATION);
        }
    }

    static void clear() {
        ROOMS.clear();
        DOORS.clear();
        PENDING_ENTRIES.clear();
    }

    static void deleteLeftovers(MinecraftServer server, Set<UUID> inUse) {
        Set<String> kept = inUse.stream().map(crawler -> ROOM_PREFIX + crawler).collect(Collectors.toSet());
        try {
            Path namespaceDir = DynamicLevels.namespaceFolder(server, DynamicLevels.keyOf(CrawlMode.MOD_ID, ROOM_PREFIX));
            if (!Files.isDirectory(namespaceDir)) {
                return;
            }
            try (Stream<Path> children = Files.list(namespaceDir)) {
                for (Path leftover : children.filter(p -> p.getFileName().toString().startsWith(ROOM_PREFIX)
                        && !kept.contains(p.getFileName().toString())).toList()) {
                    try {
                        DynamicLevels.deleteRecursively(leftover);
                    } catch (IOException e) {
                        LOGGER.error("Could not delete leftover Safe Room folder {}", leftover, e);
                    }
                }
            }
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            LOGGER.error("Could not look for leftover Safe Room folders", e);
        }
    }

    static boolean leaveGoneRoom(MinecraftServer server, ServerPlayer player) {
        boolean savedInAnotherRoom = server.getPlayerList().loadPlayerData(player.nameAndId())
                .flatMap(saved -> saved.getString("Dimension"))
                .filter(saved -> saved.startsWith(CrawlMode.MOD_ID + ":" + ROOM_PREFIX))
                .filter(saved -> !saved.equals(player.level().dimension().identifier().toString()))
                .isPresent();
        if (savedInAnotherRoom) {
            DynamicLevels.sendToOverworldSpawn(server, player);
        }
        return savedInAnotherRoom;
    }

    static void saveRooms() {
        ROOMS.values().forEach(room -> room.save(null, false, false));
    }

    static void reopen(MinecraftServer server, UUID crawler) {
        open(server, crawler);
    }

    static void tick(MinecraftServer server) {
        ROOMS.values().forEach(room -> room.noSave = !room.players().isEmpty());
        if (PENDING_ENTRIES.isEmpty()) {
            return;
        }
        for (var entry : List.copyOf(PENDING_ENTRIES.entrySet())) {
            UUID crawler = entry.getKey();
            PENDING_ENTRIES.remove(crawler);
            ServerPlayer player = server.getPlayerList().getPlayer(crawler);
            if (player == null) {
                continue;
            }
            if (entry.getValue().firstEntry()) {
                forgetOldRoom(server, crawler);
            }
            ServerLevel room = open(server, crawler);
            if (room != null) {
                stockPantry(room, entry.getValue().pantry());
                teleport(player, room, ROOM_SPAWN, 0f);
            }
        }
    }

    private static void stockPantry(ServerLevel room, List<LootItem> items) {
        for (BlockPos at : roomPositions(FloorTemplate.Furniture.PANTRY_BARREL)) {
            if (room.getBlockEntity(at) instanceof Container barrel) {
                int slot = 0;
                for (LootItem item : items) {
                    barrel.setItem(slot++, ItemStacks.of(item.id(), item.count()).orElseThrow(() -> unknownPantryItem(item)));
                }
                barrel.setChanged();
            }
        }
    }

    private static IllegalStateException unknownPantryItem(LootItem item) {
        return new IllegalStateException("Unknown item '" + item.id() + "' in a pantry line of " + RULES_RESOURCE);
    }

    static Map<Integer, List<DoorPos>> plannedDoors() {
        return Map.copyOf(DOORS);
    }

    static void plan(int floor, List<DoorPos> doors) {
        DOORS.put(floor, doors);
    }

    static void onCellBuilt(ServerLevel level, int floor, CellPos cell) {
        for (DoorPos door : DOORS.getOrDefault(floor, List.of())) {
            if (door.cell().equals(cell)) {
                buildDoor(level, door);
            }
        }
    }

    private static void buildDoor(ServerLevel level, DoorPos door) {
        BlockPos lower = new BlockPos(door.x(), door.y(), door.z());
        BlockState frame = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
        BlockState base = Blocks.SPRUCE_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, direction(door.facing()).getOpposite());
        level.setBlock(lower, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
        level.setBlock(lower.above(), base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        level.setBlock(lower.above(2), frame, Block.UPDATE_CLIENTS);
        level.setBlock(lower.above(3), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int side = -1; side <= 1; side += 2) {
            BlockPos pillar = new BlockPos(door.sideX(side), door.y(), door.sideZ(side));
            for (int up = 0; up < 3; up++) {
                level.setBlock(pillar.above(up), frame, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static Direction direction(DoorFacing facing) {
        return switch (facing) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    static void enter(MinecraftServer server, Effect.EnterSafeRoom enter) {
        ServerPlayer player = server.getPlayerList().getPlayer(enter.crawler());
        if (player == null) {
            return;
        }
        ServerLevel room = ROOMS.get(enter.crawler());
        if (enter.firstEntry() || room == null) {
            PENDING_ENTRIES.put(enter.crawler(), enter);
        } else {
            teleport(player, room, ROOM_SPAWN, 0f);
        }
    }

    static void exit(MinecraftServer server, Effect.ExitSafeRoom exit) {
        ServerPlayer player = server.getPlayerList().getPlayer(exit.crawler());
        ServerLevel level = server.getLevel(Floors.key(exit.door().floor()));
        if (player == null || level == null) {
            return;
        }
        DoorPos door = exit.door();
        BlockPos front = new BlockPos(door.frontX(), door.y(), door.frontZ());
        teleport(player, level, front, door.facing().yawDegrees());
    }

    static void handOver(MinecraftServer server, Effect.HandOverSafeRoomContents handOver) {
        ServerPlayer player = server.getPlayerList().getPlayer(handOver.crawler());
        ServerLevel room = ROOMS.get(handOver.crawler());
        if (player == null || room == null) {
            return;
        }
        for (BlockPos at : roomPositions(FloorTemplate.Furniture.CHEST)) {
            if (room.getBlockEntity(at) instanceof Container chest) {
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack stack = chest.removeItemNoUpdate(slot);
                    if (!stack.isEmpty()) {
                        Inventories.giveOrDrop(player, stack);
                    }
                }
            }
        }
    }

    static void delete(MinecraftServer server, Effect.DeleteSafeRoom delete) {
        PENDING_ENTRIES.remove(delete.crawler());
        ServerLevel room = ROOMS.remove(delete.crawler());
        if (room == null) {
            return;
        }
        DynamicLevels.evacuate(server, room);
        server.schedule(new TickTask(server.getTickCount(), () -> removeLevel(server, delete.crawler(), room)));
    }

    private static void removeLevel(MinecraftServer server, UUID crawler, ServerLevel room) {
        try {
            DynamicLevels.remove(server, room);
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            LOGGER.error("Could not delete Safe Room of {}", crawler, e);
        }
    }

    private static boolean isRoomOf(Level level, UUID crawler) {
        return ROOMS.get(crawler) == level;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos at, float yaw) {
        player.teleport(new TeleportTransition(level, Vec3.atBottomCenterOf(at), Vec3.ZERO, yaw, 0f,
                TeleportTransition.DO_NOTHING));
    }

    private static void forgetOldRoom(MinecraftServer server, UUID crawler) {
        if (ROOMS.containsKey(crawler)) {
            return;
        }
        try {
            DynamicLevels.deleteFolder(server, keyOf(crawler));
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            LOGGER.error("Could not delete the old Safe Room of {}", crawler, e);
        }
    }

    private static ResourceKey<Level> keyOf(UUID crawler) {
        return DynamicLevels.keyOf(CrawlMode.MOD_ID, ROOM_PREFIX + crawler);
    }

    private static ServerLevel open(MinecraftServer server, UUID crawler) {
        ServerLevel existing = ROOMS.get(crawler);
        if (existing != null) {
            return existing;
        }
        try {
            ServerLevel template = server.getLevel(Floors.key(TEMPLATE_FLOOR));
            ServerLevel room = DynamicLevels.create(server, keyOf(crawler), template, 0L);
            ROOMS.put(crawler, room);
            if (isBare(room)) {
                build(room);
            }
            return room;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Could not open the Safe Room of {}", crawler, e);
            return null;
        }
    }

    private static boolean isBare(ServerLevel room) {
        return BlockPos.betweenClosedStream(ROOM_ORIGIN, ROOM_ORIGIN.offset(FloorTemplate.SIZE - 1, ROOM.height() - 1, FloorTemplate.SIZE - 1))
                .allMatch(at -> room.getBlockState(at).isAir());
    }

    private static void build(ServerLevel room) {
        for (int y = 0; y < ROOM.height(); y++) {
            for (int z = 0; z < FloorTemplate.SIZE; z++) {
                for (int x = 0; x < FloorTemplate.SIZE; x++) {
                    int px = x;
                    int py = y;
                    int pz = z;
                    ROOM.blockAt(x, y, z, Set.<Side>of()).ifPresent(block -> room.setBlock(
                            ROOM_ORIGIN.offset(px, py, pz), parse(block.blockId()), Block.UPDATE_CLIENTS));
                }
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        room.setBlock(ROOM_EXIT, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
        room.setBlock(ROOM_EXIT.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        room.setBlockAndUpdate(ROOM_BUFFET, Blocks.CAULDRON.defaultBlockState());
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        roomPositions(FloorTemplate.Furniture.CHEST).forEach(at -> room.setBlockAndUpdate(at, chest));
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
        roomPositions(FloorTemplate.Furniture.PANTRY_BARREL).forEach(at -> room.setBlockAndUpdate(at, barrel));
        roomPositions(FloorTemplate.Furniture.GUIDE).forEach(at -> settle(room, NpcTypes.NPCS.guide(), at));
        roomPositions(FloorTemplate.Furniture.TRADER).forEach(at -> settle(room, NpcTypes.NPCS.safeRoomTrader(), at));
    }

    private static void settle(ServerLevel room, Npc npc, BlockPos at) {
        NpcAdapter.spawn(room, npc.id(), at, yawTowards(at, ROOM_SPAWN));
    }

    private static float yawTowards(BlockPos from, BlockPos to) {
        return (float) Math.toDegrees(Math.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
    }

    private static BlockState parse(String spec) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, spec, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("Bad block in " + ROOM_RESOURCE + ": " + spec, e);
        }
    }

    private static List<BlockPos> roomPositions(FloorTemplate.Furniture kind) {
        return ROOM.markers(kind).stream().map(SafeRoomAdapter::at).toList();
    }

    private static BlockPos at(FloorTemplate.Marker marker) {
        return ROOM_ORIGIN.offset(marker.x(), marker.y(), marker.z());
    }

    private static FloorTemplate loadRoom() {
        try (InputStream in = SafeRoomAdapter.class.getResourceAsStream(ROOM_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + ROOM_RESOURCE);
            }
            return FloorTemplate.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
