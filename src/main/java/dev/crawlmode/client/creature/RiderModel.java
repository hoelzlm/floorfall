package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class RiderModel extends CreatureModel {
    static final String RIDER = "rider";
    private static final float GALLOP = 0.9F;

    private final ModelPart body;
    private final ModelPart rider;
    private final ModelPart face;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart coil;
    private final ModelPart lance;
    private final ModelPart banner;
    private final ModelPart scarf;
    private final ModelPart neck;

    public RiderModel(ModelPart root, CreatureShape shape) {
        super(root, shape);
        body = parts.apply("body");
        rider = parts.apply(RIDER);
        face = parts.apply("rider_head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        coil = parts.apply("coil");
        lance = parts.apply("lance");
        banner = parts.apply("banner");
        scarf = parts.apply("scarf");
        neck = parts.apply("neck");
    }

    @Override
    public void setupAnim(CreatureRenderState state) {
        super.setupAnim(state);
        float restRight = rightArm.getInitialPose().xRot();
        rightArm.xRot = restRight;
        leftArm.xRot = leftArm.getInitialPose().xRot();
        body.xRot = body.getInitialPose().xRot();
        ride(state);
        fight(state);
    }

    private void ride(CreatureRenderState state) {
        float effort = Math.min(1, state.walkAnimationSpeed);
        float bound = Mth.sin(state.walkAnimationPos * GALLOP);
        body.xRot += bound * 0.09F * effort;
        rider.y -= Math.max(0, bound) * 1.2F * effort;
        rider.xRot -= bound * 0.08F * effort - 0.12F * effort;
        neck.xRot += bound * 0.12F * effort;
        face.yRot += state.yRot * Mth.DEG_TO_RAD * 0.7F;
        face.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
        float flutter = Mth.sin(state.ageInTicks * 0.35F) * (0.05F + 0.12F * effort);
        banner.xRot -= 0.15F * effort;
        banner.yRot += flutter;
        scarf.xRot -= effort * 0.7F;
        scarf.zRot += flutter * 1.6F;
    }

    private void fight(CreatureRenderState state) {
        float bracing = state.windup(AbilityKind.CHARGE);
        float charging = state.striking(AbilityKind.CHARGE) ? 1 : 0;
        body.xRot -= bracing * 0.3F;
        neck.xRot += bracing * 0.2F + charging * 0.5F;
        rider.xRot += bracing * 0.15F + charging * 0.5F;
        lance.xRot -= bracing * 0.25F + charging * 0.35F;
        rightArm.xRot -= bracing * 0.2F + charging * 0.1F;
        float swinging = state.windup(AbilityKind.LASSO);
        if (swinging > 0) {
            rightArm.xRot -= swinging * 2.2F;
            coil.yRot += state.ageInTicks * 0.9F;
            coil.xRot += swinging * 1.2F;
        }
        coil.visible = !state.striking(AbilityKind.LASSO);
        float cutting = Mth.sin(Mth.sqrt(state.swing) * Mth.PI);
        leftArm.xRot -= cutting * 1.2F;
    }
}
