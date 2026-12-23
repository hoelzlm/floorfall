package dev.crawlmode.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class SponsorCrateModel extends EntityModel<SponsorCrateRenderer.State> {
    private static final float SWAY = 0.07F;
    private static final float SWAY_SPEED = 0.12F;

    private final ModelPart canopy;
    private final ModelPart crate;

    SponsorCrateModel(ModelPart root) {
        super(root);
        canopy = root.getChild("canopy");
        crate = root.getChild("crate");
    }

    @Override
    public void setupAnim(SponsorCrateRenderer.State state) {
        super.setupAnim(state);
        canopy.visible = state.falling;
        if (state.falling) {
            float sway = SWAY * Mth.sin(state.ageInTicks * SWAY_SPEED);
            canopy.zRot = sway;
            crate.zRot = sway;
        }
    }
}
