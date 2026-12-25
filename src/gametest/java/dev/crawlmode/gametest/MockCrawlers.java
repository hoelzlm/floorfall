package dev.crawlmode.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.ConfigSync;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class MockCrawlers {
    private MockCrawlers() {}

    public static ServerPlayer join(GameTestHelper helper) {
        ServerPlayer crawler = keepTicking(helper, join(helper.getLevel()));
        crawler.snapTo(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)), -90.0F, 0.0F);
        crawler.setYHeadRot(-90.0F);
        return crawler;
    }

    public static ServerPlayer rejoin(GameTestHelper helper, ServerPlayer crawler) {
        crawler.level().getServer().getPlayerList().remove(crawler);
        return keepTicking(helper, join(helper.getLevel(), crawler.getGameProfile()));
    }

    public static ServerPlayer comeBackWhereTheyLeft(GameTestHelper helper, ServerPlayer crawler) {
        MinecraftServer server = crawler.level().getServer();
        ServerLevel level = Objects.requireNonNullElseGet(server.getLevel(crawler.level().dimension()), server::overworld);
        return keepTicking(helper, enter(level, crawler.getGameProfile()));
    }

    public static ServerPlayer respawn(ServerPlayer dead) {
        PlayerList players = dead.level().getServer().getPlayerList();
        startConfigSync(dead.connection.getConnection());
        dead.connection.handleClientCommand(
                new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        return players.getPlayer(dead.getUUID());
    }

    private static void startConfigSync(Connection connection) {
        try {
            Field tracked = ConfigSync.class.getDeclaredField("configsToSync");
            tracked.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Connection, Map<String, byte[]>> configs = (Map<Connection, Map<String, byte[]>>) tracked.get(null);
            configs.put(connection, new LinkedHashMap<>());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("NeoForge keeps its configs to sync elsewhere", e);
        }
    }

    private static ServerPlayer keepTicking(GameTestHelper helper, ServerPlayer crawler) {
        PlayerList players = crawler.level().getServer().getPlayerList();
        helper.onEachTick(() -> {
            if (!players.getPlayers().contains(crawler)) {
                return;
            }
            arrive(crawler);
            crawler.connection.tick();
        });
        return crawler;
    }

    static ServerPlayer join(ServerLevel level) {
        UUID id = UUID.randomUUID();
        return join(level, new GameProfile(id, "mock-" + id.toString().substring(0, 8)));
    }

    private static ServerPlayer join(ServerLevel level, GameProfile profile) {
        ServerPlayer crawler = enter(level, profile);
        crawler.setGameMode(GameType.SURVIVAL);
        return crawler;
    }

    private static ServerPlayer enter(ServerLevel level, GameProfile profile) {
        MinecraftServer server = level.getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer crawler = new MockCrawler(server, level, cookie);
        server.getPlayerList().loadPlayerData(new NameAndId(profile)).ifPresent(saved -> crawler.load(
                TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved)));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, crawler, cookie);
        arrive(crawler);
        return crawler;
    }

    public static void arrive(ServerPlayer crawler) {
        crawler.hasChangedDimension();
        crawler.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
    }

    public static <T extends CustomPacketPayload> List<T> received(ServerPlayer crawler, Class<T> type) {
        return packets(crawler, ClientboundCustomPayloadPacket.class).stream().map(ClientboundCustomPayloadPacket::payload)
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    public static <T extends Packet<?>> List<T> packets(ServerPlayer crawler, Class<T> type) {
        EmbeddedChannel channel = (EmbeddedChannel) crawler.connection.getConnection().channel();
        channel.runPendingTasks();
        return channel.outboundMessages().stream().filter(type::isInstance).map(type::cast).toList();
    }

    public static int bars(ServerPlayer crawler, Predicate<UUID> which) {
        int[] bars = {0};
        packets(crawler, ClientboundBossEventPacket.class).forEach(packet -> packet.dispatch(new ClientboundBossEventPacket.Handler() {
            @Override
            public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay,
                    boolean darkenScreen, boolean playMusic, boolean createWorldFog) {
                bars[0] += which.test(id) ? 1 : 0;
            }

            @Override
            public void remove(UUID id) {
                bars[0] -= which.test(id) ? 1 : 0;
            }
        }));
        return bars[0];
    }

    static void leave(ServerPlayer crawler) {
        crawler.level().getServer().getPlayerList().remove(crawler);
    }

    static void leaveAll(MinecraftServer server) {
        List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
    }

    private static final class MockCrawler extends ServerPlayer {
        private MockCrawler(MinecraftServer server, ServerLevel level, CommonListenerCookie cookie) {
            super(server, level, cookie.gameProfile(), cookie.clientInformation());
        }
    }

    static long timesMoved(ServerPlayer crawler, Predicate<Vec3> motion) {
        return packets(crawler, ClientboundSetEntityMotionPacket.class).stream()
                .filter(sent -> sent.id() == crawler.getId() && motion.test(sent.movement()))
                .count();
    }
}
