package dev.crawlmode.passage;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.PassagePayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Passages {
    public static final int STEP_TICKS = 10;
    private static final int DOOR_STAYS_OPEN = 24;
    private static final int LAMPLIGHT = 0xFFD890;

    private static final class Passage {
        private final ResourceKey<Level> from;
        private final Consumer<ServerPlayer> arrival;
        private int ticksLeft;

        private Passage(ResourceKey<Level> from, int ticksLeft, Consumer<ServerPlayer> arrival) {
            this.from = from;
            this.ticksLeft = ticksLeft;
            this.arrival = arrival;
        }
    }

    private static final class OpenDoor {
        private final ServerLevel level;
        private final BlockPos at;
        private int ticksLeft = DOOR_STAYS_OPEN;

        private OpenDoor(ServerLevel level, BlockPos at) {
            this.level = level;
            this.at = at;
        }
    }

    private final Map<UUID, Passage> underway = new HashMap<>();
    private final Map<UUID, BlockPos> thresholds = new HashMap<>();
    private final List<OpenDoor> openDoors = new ArrayList<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(PassagePayload.TYPE, PassagePayload.CODEC));
    }

    public static void arriveOutOf(ServerPlayer crawler, int light) {
        PacketDistributor.sendToPlayer(crawler, new PassagePayload(light, 0));
        crawler.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PORTAL_TRAVEL),
                SoundSource.PLAYERS, crawler, 0.25F, 0.7F, crawler.getRandom().nextLong()));
    }

    public boolean isUnderway(UUID crawler) {
        return underway.containsKey(crawler);
    }

    public void through(UUID crawler, BlockPos door, Runnable step) {
        thresholds.put(crawler, door.immutable());
        step.run();
        thresholds.remove(crawler);
    }

    public void begin(ServerPlayer crawler, Consumer<ServerPlayer> arrival) {
        BlockPos door = thresholds.get(crawler.getUUID());
        if (door != null) {
            openForAMoment(crawler.level(), door);
            PacketDistributor.sendToPlayer(crawler, new PassagePayload(LAMPLIGHT, STEP_TICKS));
        }
        underway.put(crawler.getUUID(), new Passage(crawler.level().dimension(), door == null ? 0 : STEP_TICKS, arrival));
    }

    public void openForAMoment(ServerLevel level, BlockPos door) {
        for (OpenDoor known : openDoors) {
            if (known.level == level && known.at.equals(door)) {
                known.ticksLeft = DOOR_STAYS_OPEN;
                return;
            }
        }
        if (turn(level, door, true)) {
            sound(level, door, SoundEvents.WOODEN_DOOR_OPEN, 1);
            sound(level, door, SoundEvents.BELL_BLOCK, 1.7F);
        }
        openDoors.add(new OpenDoor(level, door));
    }

    public void forget(ServerLevel level) {
        openDoors.removeIf(door -> door.level == level);
    }

    public void cancel(UUID crawler) {
        underway.remove(crawler);
    }

    public void clear() {
        underway.clear();
        openDoors.clear();
    }

    public void tick(MinecraftServer server) {
        for (var entry : List.copyOf(underway.entrySet())) {
            Passage passage = entry.getValue();
            if (passage.ticksLeft-- > 0) {
                continue;
            }
            underway.remove(entry.getKey());
            ServerPlayer crawler = server.getPlayerList().getPlayer(entry.getKey());
            if (crawler != null && crawler.level().dimension().equals(passage.from)) {
                passage.arrival.accept(crawler);
            }
        }
        openDoors.removeIf(door -> {
            if (door.ticksLeft-- > 0 || !door.level.isLoaded(door.at)) {
                return false;
            }
            if (turn(door.level, door.at, false)) {
                sound(door.level, door.at, SoundEvents.WOODEN_DOOR_CLOSE, 1);
            }
            return true;
        });
    }

    private static void sound(ServerLevel level, BlockPos door, SoundEvent sound, float pitch) {
        level.playSound(null, door, sound, SoundSource.BLOCKS, 0.7F, pitch);
    }

    private static boolean turn(ServerLevel level, BlockPos door, boolean open) {
        boolean turned = false;
        if (level.isLoaded(door)) {
            for (BlockPos half : List.of(door, door.above())) {
                BlockState state = level.getBlockState(half);
                if (state.getBlock() instanceof DoorBlock) {
                    level.setBlock(half, state.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    turned = true;
                }
            }
        }
        return turned;
    }
}
