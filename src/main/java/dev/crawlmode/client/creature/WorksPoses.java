package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class WorksPoses {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart orbit;
    private final ModelPart jaw;

    WorksPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        orbit = parts.apply("orbit");
        jaw = parts.apply("jaw");
    }

    void pose(CreatureRenderState state) {
        press(state);
        polarity(state);
    }

    private void press(CreatureRenderState state) {
        float cranking = state.windup(AbilityKind.PRESS);
        leftArm.xRot -= cranking * 1.2F;
        rightArm.xRot -= cranking * (1.8F + Mth.sin(state.ageInTicks * 0.5F) * 0.5F);
        head.xRot += cranking * 0.25F;
        jaw.xRot -= cranking * 0.2F;
        if (state.striking(AbilityKind.PRESS)) {
            float stamping = Math.abs(Mth.sin(state.ageInTicks * 0.35F));
            leftArm.xRot -= 0.6F + stamping;
            rightArm.xRot -= 0.6F + stamping;
            body.xRot += 0.2F - stamping * 0.15F;
        }
    }

    private void polarity(CreatureRenderState state) {
        float charging = state.windup(AbilityKind.POLARITY);
        rightArm.zRot += charging * 1.5F;
        leftArm.zRot -= charging * 1.5F;
        head.xRot -= charging * 0.2F;
        jaw.xRot -= charging * 0.45F;
        orbit.yRot += charging * state.ageInTicks * 0.5F;
        if (state.striking(AbilityKind.POLARITY)) {
            rightArm.xRot -= 2.2F;
            leftArm.xRot -= 2.2F;
            jaw.xRot += 0.15F;
        }
    }
}
