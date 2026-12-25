package dev.crawlmode.client.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.CreatureTypes;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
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
        event.registerEntityRenderer(CreatureTypes.PUDDLE.get(), PuddleRenderer::new);
        event.registerEntityRenderer(CreatureTypes.COLD_PROP.get(), ColdPropRenderer::new);
        event.registerEntityRenderer(CreatureTypes.GROUND_MARK.get(), GroundMarkRenderer::new);
        CreatureTypes.all().forEach((id, type) -> {
            CreatureShape shape = CreatureShape.read(id);
            event.registerEntityRenderer(type.get(), context -> new CreatureRenderer<>(context, id, shape,
                    model(context.bakeLayer(layer(id)), shape), type.get().getWidth()));
        });
    }

    private static CreatureModel model(ModelPart root, CreatureShape shape) {
        List<String> parts = shape.partNames();
        if (parts.contains(WingedModel.WING)) {
            return new WingedModel(root, shape);
        }
        if (parts.contains(RiderModel.RIDER)) {
            return new RiderModel(root, shape);
        }
        return parts.contains(GrubModel.BUNG) || parts.contains(GrubModel.COCOON) ? new GrubModel(root, shape) : new CreatureModel(root, shape);
    }

    static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, id), "main");
    }
}
