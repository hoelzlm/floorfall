package dev.crawlmode.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class LootBoxModel extends EntityModel<LootBoxShowRenderer.State> {
    private static final float WIDE_OPEN = -1.95F;
    private static final float GROUND = 24;

    private final ModelPart lid;

    LootBoxModel(ModelPart root) {
        super(root);
        lid = root.getChild("lid");
    }

    float mouthHeight() {
        return (GROUND - lid.getInitialPose().y()) / 16;
    }

    @Override
    public void setupAnim(LootBoxShowRenderer.State state) {
        super.setupAnim(state);
        lid.xRot += state.lid * WIDE_OPEN;
        if (state.sinceBurst > 0) {
            float flight = Math.min(state.sinceBurst, LootBoxShowRenderer.LID_FLIES_FOR);
            float share = flight / LootBoxShowRenderer.LID_FLIES_FOR;
            lid.y += -4 * 16 * share * (1 - share) * 3.2F + share * (GROUND - lid.getInitialPose().y() - 2);
            lid.z += share * 13;
            lid.x += share * 5;
            lid.xRot += share * Mth.TWO_PI * 1.25F;
            lid.yRot += share * 2;
        }
    }
}
