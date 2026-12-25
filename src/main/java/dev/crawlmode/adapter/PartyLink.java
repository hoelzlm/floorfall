package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.party.PartyBoard;
import dev.crawlmode.engine.party.PartyView;
import dev.crawlmode.engine.party.Throttle;
import dev.crawlmode.network.PartyBoardPayload;
import dev.crawlmode.network.PartyBoardWantedPayload;
import dev.crawlmode.network.PartyHealthPayload;
import dev.crawlmode.network.PartyOrderPayload;
import dev.crawlmode.network.PartyViewPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class PartyLink {
    private static final int HEALTH_EVERY_TICKS = 10;
    private static final int ORDER_GAP_TICKS = 4;
    private static final int BOARD_GAP_TICKS = 5;

    private final BiConsumer<ServerPlayer, PartyOrderPayload> orders;
    private final Function<UUID, PartyView> views;
    private final Function<UUID, Optional<PartyBoard>> boards;
    private final Map<UUID, List<PartyHealthPayload.Health>> sent = new HashMap<>();
    private final Throttle ordering = new Throttle(ORDER_GAP_TICKS);
    private final Throttle asking = new Throttle(BOARD_GAP_TICKS);

    PartyLink(BiConsumer<ServerPlayer, PartyOrderPayload> orders, Function<UUID, PartyView> views,
            Function<UUID, Optional<PartyBoard>> boards) {
        this.orders = orders;
        this.views = views;
        this.boards = boards;
    }

    void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(PartyViewPayload.TYPE, PartyViewPayload.CODEC)
                .playToClient(PartyBoardPayload.TYPE, PartyBoardPayload.CODEC)
                .playToClient(PartyHealthPayload.TYPE, PartyHealthPayload.CODEC)
                .playToServer(PartyOrderPayload.TYPE, PartyOrderPayload.CODEC,
                        (payload, context) -> context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player
                                    && ordering.allows(player.getUUID(), player.level().getServer().getTickCount())) {
                                orders.accept(player, payload);
                                sendBoard(player);
                            }
                        }))
                .playToServer(PartyBoardWantedPayload.TYPE, PartyBoardWantedPayload.CODEC,
                        (payload, context) -> context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player
                                    && asking.allows(player.getUUID(), player.level().getServer().getTickCount())) {
                                sendBoard(player);
                            }
                        })));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> sendHealth(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> sent.clear());
    }

    private void forget(UUID crawler) {
        sent.remove(crawler);
        ordering.forget(crawler);
        asking.forget(crawler);
    }

    private void sendBoard(ServerPlayer player) {
        if (player.connection.hasChannel(PartyBoardPayload.TYPE)) {
            boards.apply(player.getUUID())
                    .ifPresent(board -> PacketDistributor.sendToPlayer(player, new PartyBoardPayload(board)));
        }
    }

    private void sendHealth(MinecraftServer server) {
        if (server.getTickCount() % HEALTH_EVERY_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.connection.hasChannel(PartyHealthPayload.TYPE)) {
                continue;
            }
            List<PartyHealthPayload.Health> mates = views.apply(player.getUUID()).members().stream()
                    .filter(member -> !member.crawler().equals(player.getUUID()) && !member.fallen())
                    .map(member -> server.getPlayerList().getPlayer(member.crawler()))
                    .filter(Objects::nonNull)
                    .map(mate -> new PartyHealthPayload.Health(mate.getUUID(), (int) Math.ceil(mate.getHealth()),
                            (int) Math.ceil(mate.getMaxHealth())))
                    .toList();
            if (!mates.equals(sent.getOrDefault(player.getUUID(), List.of()))) {
                sent.put(player.getUUID(), mates);
                PacketDistributor.sendToPlayer(player, new PartyHealthPayload(mates));
            }
        }
    }
}
