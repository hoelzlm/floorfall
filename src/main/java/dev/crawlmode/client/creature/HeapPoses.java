package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class HeapPoses {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    HeapPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
    }

    void pose(CreatureRenderState state) {
        turnover(state);
        deadEnd(state);
    }

    private void turnover(CreatureRenderState state) {
        float raising = state.windup(AbilityKind.TURNOVER);
        rightArm.xRot -= raising * 1.9F;
        leftArm.xRot -= raising * 1.5F;
        body.xRot -= raising * 0.2F;
        head.xRot += raising * 0.15F;
        if (state.striking(AbilityKind.TURNOVER)) {
            float dig = Mth.sin(state.ageInTicks * 0.35F);
            rightArm.xRot -= 0.7F + dig * 0.8F;
            leftArm.xRot -= 0.5F + dig * 0.7F;
            body.xRot += 0.12F + dig * 0.14F;
            body.yRot += Mth.sin(state.ageInTicks * 0.17F) * 0.45F;
        }
    }

    private void deadEnd(CreatureRenderState state) {
        float spreading = state.windup(AbilityKind.DEAD_END);
        float tremble = Mth.sin(state.ageInTicks * 1.6F) * 0.06F;
        rightArm.zRot += spreading * (1.3F + tremble);
        leftArm.zRot -= spreading * (1.3F - tremble);
        rightArm.xRot -= spreading * 0.5F;
        leftArm.xRot -= spreading * 0.5F;
        head.xRot -= spreading * 0.25F;
        if (state.striking(AbilityKind.DEAD_END)) {
            float shut = 1 - state.actProgress;
            rightArm.xRot -= 1.4F;
            leftArm.xRot -= 1.4F;
            rightArm.yRot -= 0.7F * shut;
            leftArm.yRot += 0.7F * shut;
            body.xRot += 0.25F * shut;
        }
    }
}
