package dev.crawlmode.client.creature;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class PetModel extends CreatureModel {
    private static final float WIDE_OPEN = 1.1F;
    private static final float LEG_LENGTH = 3;

    private final ModelPart body;
    private final ModelPart lid;
    private final ModelPart eyes;
    private final List<ModelPart> legs;

    PetModel(ModelPart root, CreatureShape shape) {
        super(root, shape);
        body = root.getChild("body");
        lid = body.getChild("lid");
        eyes = body.getChild("eyes");
        legs = Stream.of("right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg").map(root::getChild).toList();
    }

    @Override
    public void setupAnim(CreatureRenderState state) {
        super.setupAnim(state);
        boolean resting = state instanceof PetRenderer.PetRenderState pet && pet.resting;
        eyes.visible = !resting;
        legs.forEach(leg -> leg.visible = !resting);
        if (resting) {
            lid.xRot = -0.04F - 0.04F * Mth.sin(state.ageInTicks * 0.08F);
            body.y += LEG_LENGTH;
            return;
        }
        lid.xRot -= Mth.sin(Mth.sqrt(state.swing) * Mth.PI) * WIDE_OPEN;
        lid.xRot += Math.max(0, Mth.sin(state.ageInTicks * 0.11F)) * 0.12F
                + Math.abs(Mth.sin(state.walkAnimationPos * 0.6662F)) * 0.25F * Math.min(1, state.walkAnimationSpeed);
        body.yRot += Mth.clamp(state.yRot, -30, 30) * Mth.DEG_TO_RAD * 0.5F;
    }
}
