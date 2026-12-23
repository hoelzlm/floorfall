package dev.crawlmode.client.creature;

import dev.crawlmode.npc.CrawlPet;
import dev.crawlmode.npc.NpcTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class PetRenderer extends CreatureRenderer<CrawlPet> {
    PetRenderer(EntityRendererProvider.Context context, String id, CreatureShape shape) {
        super(context, id, shape, new PetModel(context.bakeLayer(CreatureClient.layer(id)), shape), (float) NpcTypes.PET_RULES.width());
    }

    @Override
    public CreatureRenderState createRenderState() {
        return new PetRenderState();
    }

    @Override
    public void extractRenderState(CrawlPet pet, CreatureRenderState state, float partialTicks) {
        super.extractRenderState(pet, state, partialTicks);
        ((PetRenderState) state).resting = pet.isResting();
    }

    static final class PetRenderState extends CreatureRenderState {
        boolean resting;
    }
}
