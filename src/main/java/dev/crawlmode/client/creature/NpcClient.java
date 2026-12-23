package dev.crawlmode.client.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.npc.NpcTypes;
import java.util.stream.Stream;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class NpcClient {
    private NpcClient() {}

    @SubscribeEvent
    static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        Stream.concat(NpcTypes.all().keySet().stream(), Stream.of(NpcTypes.PET_RULES.id())).forEach(id ->
                event.registerLayerDefinition(CreatureClient.layer(id), CreatureShape.read(id)::layer));
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        NpcTypes.all().forEach((id, type) -> {
            CreatureShape shape = CreatureShape.read(id);
            event.registerEntityRenderer(type.get(), context -> new CreatureRenderer<>(context, id, shape,
                    new CreatureModel(context.bakeLayer(CreatureClient.layer(id)), shape), type.get().getWidth()));
        });
        CreatureShape pet = CreatureShape.read(NpcTypes.PET_RULES.id());
        event.registerEntityRenderer(NpcTypes.PET.get(), context -> new PetRenderer(context, NpcTypes.PET_RULES.id(), pet));
    }
}
