package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.feat.Credits;
import dev.crawlmode.network.CreditsPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class CreditsClient {
    private static final int FIREWORKS_FIRST = 110;

    private static Credits waiting;
    private static int ticksLeft;

    private CreditsClient() {}

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(CreditsPayload.TYPE, (payload, context) -> context.enqueueWork(() -> {
            HostBannerClient.hush();
            waiting = payload.credits();
            ticksLeft = FIREWORKS_FIRST;
        }));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        waiting = null;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (waiting != null && minecraft.player != null && minecraft.gui.screen() == null && --ticksLeft <= 0) {
            minecraft.gui.setScreen(new CreditsScreen(waiting));
            waiting = null;
        }
    }
}
