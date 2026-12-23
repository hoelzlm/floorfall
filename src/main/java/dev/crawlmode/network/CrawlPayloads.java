package dev.crawlmode.network;

import dev.crawlmode.CrawlMode;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class CrawlPayloads {
    private CrawlPayloads() {}

    public static PayloadRegistrar registrar(RegisterPayloadHandlersEvent event) {
        return event.registrar(CrawlMode.PROTOCOL_VERSION);
    }
}
