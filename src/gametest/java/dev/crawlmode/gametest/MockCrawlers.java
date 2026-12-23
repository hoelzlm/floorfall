package dev.crawlmode.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class MockCrawlers {
    private MockCrawlers() {}

    public static ServerPlayer join(GameTestHelper helper) {
        ServerPlayer crawler = join(helper.getLevel());
        crawler.snapTo(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)), -90.0F, 0.0F);
        crawler.setYHeadRot(-90.0F);
        helper.onEachTick(() -> {
            arrive(crawler);
            crawler.connection.tick();
        });
        return crawler;
    }

    static ServerPlayer join(ServerLevel level) {
        MinecraftServer server = level.getServer();
        UUID id = UUID.randomUUID();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(id, "mock-" + id.toString().substring(0, 8)), false);
        ServerPlayer crawler = new MockCrawler(server, level, cookie);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, crawler, cookie);
        arrive(crawler);
        crawler.setGameMode(GameType.SURVIVAL);
        return crawler;
    }

    static void arrive(ServerPlayer crawler) {
        crawler.hasChangedDimension();
        crawler.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
    }

    public static <T extends CustomPacketPayload> List<T> received(ServerPlayer crawler, Class<T> type) {
        EmbeddedChannel channel = (EmbeddedChannel) crawler.connection.getConnection().channel();
        channel.runPendingTasks();
        return channel.outboundMessages().stream()
                .flatMap(message -> message instanceof ClientboundCustomPayloadPacket packet ? Stream.of(packet.payload()) : Stream.empty())
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    static void leaveAll(MinecraftServer server) {
        List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
    }

    private static final class MockCrawler extends ServerPlayer {
        private MockCrawler(MinecraftServer server, ServerLevel level, CommonListenerCookie cookie) {
            super(server, level, cookie.gameProfile(), cookie.clientInformation());
        }
    }
}
