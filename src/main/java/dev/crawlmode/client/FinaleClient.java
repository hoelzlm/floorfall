package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.creature.CreatureShape;
import dev.crawlmode.client.creature.FinalePropRenderer;
import dev.crawlmode.creature.CreatureTypes;
import dev.crawlmode.finale.Spectators;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class FinaleClient {
    private FinaleClient() {}

    @SubscribeEvent
    static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        Spectators.LOOKS.forEach(look -> event.registerLayerDefinition(SpectatorRenderer.layer(look), CreatureShape.read(look)::layer));
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Spectators.TYPE.get(), SpectatorRenderer::new);
        event.registerEntityRenderer(CreatureTypes.FINALE_PROP.get(), FinalePropRenderer::new);
    }
}
