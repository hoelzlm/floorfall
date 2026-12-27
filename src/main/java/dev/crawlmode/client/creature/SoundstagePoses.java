package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class SoundstagePoses {
    private static final float IDLE_SPIN = 0.25F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart otherHead;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart fan;

    SoundstagePoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        otherHead = parts.apply("other_head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        fan = parts.apply("fan");
    }

    void pose(CreatureRenderState state) {
        float blowing = state.windup(AbilityKind.JET, AbilityKind.DRAG) > 0 || state.striking(AbilityKind.JET)
                || state.striking(AbilityKind.DRAG) ? 1 : 0;
        fan.zRot += state.ageInTicks * (IDLE_SPIN + blowing);
        otherHead.yRot += Mth.sin(state.ageInTicks * 0.07F) * 0.3F;
        otherHead.xRot += Mth.sin(state.ageInTicks * 0.11F) * 0.1F;
        recast(state);
        lightning(state);
    }

    private void recast(CreatureRenderState state) {
        float gathering = state.windup(AbilityKind.BACKLOT_RECAST);
        rightArm.xRot -= gathering * 1.5F;
        leftArm.xRot -= gathering * 1.5F;
        rightArm.yRot -= gathering * 0.7F;
        leftArm.yRot += gathering * 0.7F;
        body.yRot += gathering * Mth.sin(state.ageInTicks * 0.8F) * 0.2F;
        if (state.striking(AbilityKind.BACKLOT_RECAST)) {
            rightArm.zRot += 1.7F;
            leftArm.zRot -= 1.7F;
            head.xRot -= 0.3F;
        }
    }

    private void lightning(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.BACKLOT_ARC_WEB);
        float loosed = state.striking(AbilityKind.BACKLOT_ARC_WEB) ? 1 : 0;
        rightArm.zRot += raised * 1.9F + loosed * 0.8F;
        leftArm.zRot -= raised * 1.9F + loosed * 0.8F;
        rightArm.xRot -= loosed * 1.6F;
        leftArm.xRot -= loosed * 1.6F;
        body.y -= raised * 3;
        body.zRot += loosed * Mth.sin(state.ageInTicks * 2.6F) * 0.05F;
        head.xRot -= raised * 0.25F;
    }
}
