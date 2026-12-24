package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.train.Trains;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class NightLineClient {
    private NightLineClient() {}

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Trains.NIGHT_TRAIN.get(), NightTrainRenderer::new);
    }
}
