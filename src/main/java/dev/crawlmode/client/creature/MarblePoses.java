package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class MarblePoses {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    MarblePoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
    }

    void pose(CreatureRenderState state) {
        spotless(state);
        privateView(state);
    }

    private void spotless(CreatureRenderState state) {
        float bending = state.windup(AbilityKind.SPOTLESS);
        head.xRot += bending * 0.45F;
        head.yRot += bending * Mth.sin(state.ageInTicks * 0.3F) * 0.4F;
        rightArm.xRot -= bending * 1.1F;
        leftArm.xRot -= bending * 0.5F;
        body.xRot += bending * 0.18F;
        if (state.striking(AbilityKind.SPOTLESS)) {
            float scrubbing = Mth.sin(state.ageInTicks * 0.9F);
            body.yRot += scrubbing * 0.35F;
            body.xRot += 0.25F;
            rightArm.xRot -= 1.3F;
            rightArm.yRot += scrubbing * 0.6F;
            leftArm.xRot -= 0.9F;
        }
    }

    private void privateView(CreatureRenderState state) {
        float showing = state.windup(AbilityKind.PRIVATE_VIEW);
        rightArm.xRot -= showing * 1.9F;
        rightArm.yRot += showing * Mth.sin(state.ageInTicks * 0.45F) * 0.5F;
        leftArm.zRot -= showing * 1.0F;
        head.xRot -= showing * 0.25F;
        if (state.striking(AbilityKind.PRIVATE_VIEW)) {
            rightArm.xRot -= 2.4F;
            leftArm.xRot -= 2.4F;
            head.xRot -= 0.35F;
        }
    }
}
