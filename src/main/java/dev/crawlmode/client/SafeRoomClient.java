package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.SafeRoomOfferPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class SafeRoomClient {
    private SafeRoomClient() {}

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(SafeRoomOfferPayload.TYPE, (payload, context) -> context.enqueueWork(() -> show(payload)));
    }

    private static void show(SafeRoomOfferPayload offer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() == null) {
            minecraft.gui.setScreen(new SafeRoomScreen(offer.door(), offer.hosts(), minecraft.player.getUUID()));
        }
    }
}
