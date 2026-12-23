package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.network.HostLinePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class HostChat {
    private static final String PREFIX = "[The Host] ";

    private HostChat() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(HostLinePayload.TYPE, HostLinePayload.CODEC));
    }

    static void announce(ServerPlayer player, String line) {
        announce(player, new HostLine("host", line));
    }

    static void announce(ServerPlayer player, HostLine line) {
        PacketDistributor.sendToPlayer(player, new HostLinePayload(line.text(), line.aside()));
        player.sendSystemMessage(say(line.text()));
    }

    static Component say(String text) {
        return Component.literal(PREFIX + text);
    }
}
