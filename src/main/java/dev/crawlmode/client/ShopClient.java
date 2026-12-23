package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.CloseShopPayload;
import dev.crawlmode.network.ShopPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class ShopClient {
    private ShopClient() {}

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(ShopPayload.TYPE, (payload, context) -> context.enqueueWork(() -> show(payload)));
        event.register(CloseShopPayload.TYPE, (payload, context) -> context.enqueueWork(ShopClient::close));
    }

    private static void show(ShopPayload shop) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof ShopScreen open) {
            open.update(shop);
        } else if (minecraft.gui.screen() == null) {
            minecraft.gui.setScreen(new ShopScreen(shop));
        }
    }

    private static void close() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof ShopScreen) {
            minecraft.gui.setScreen(null);
        }
    }
}
