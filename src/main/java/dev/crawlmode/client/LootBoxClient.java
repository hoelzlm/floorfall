package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.creature.CreatureShape;
import dev.crawlmode.lootbox.LootBoxShows;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class LootBoxClient {
    private LootBoxClient() {}

    @SubscribeEvent
    static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LootBoxShowRenderer.layers().forEach((tier, layer) ->
                event.registerLayerDefinition(layer, CreatureShape.read(LootBoxShowRenderer.shape(tier))::layer));
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LootBoxShows.TYPE.get(), LootBoxShowRenderer::new);
    }
}
