package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.TrinketSlot;
import dev.crawlmode.network.TakeOffTrinketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class TrinketAdapter {
    private TrinketAdapter() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToServer(TakeOffTrinketPayload.TYPE, TakeOffTrinketPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer crawler && crawler.isAlive() && !crawler.isSpectator()) {
                        TrinketSlot.takeOff(crawler);
                    }
                })));
    }
}
