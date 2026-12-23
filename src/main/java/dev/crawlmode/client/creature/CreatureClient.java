package dev.crawlmode.client.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.CreatureTypes;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class CreatureClient {
    private CreatureClient() {}

    @SubscribeEvent
    static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        CreatureTypes.all().keySet().forEach(id -> event.registerLayerDefinition(layer(id), CreatureShape.read(id)::layer));
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureTypes.MISSILE.get(), MissileRenderer::new);
        CreatureTypes.all().forEach((id, type) -> {
            CreatureShape shape = CreatureShape.read(id);
            event.registerEntityRenderer(type.get(), context -> new CreatureRenderer(context, id, shape,
                    new CreatureModel(context.bakeLayer(layer(id)), shape), type.get().getWidth()));
        });
    }

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, id), "main");
    }
}
