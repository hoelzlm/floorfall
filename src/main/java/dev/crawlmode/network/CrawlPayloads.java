package dev.crawlmode.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class CrawlPayloads {
    private static final String PROTOCOL_VERSION = "1";

    private CrawlPayloads() {}

    public static PayloadRegistrar registrar(RegisterPayloadHandlersEvent event) {
        return event.registrar(PROTOCOL_VERSION);
    }
}
