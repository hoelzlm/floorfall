package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class VillagePoses {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    VillagePoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
    }

    void pose(CreatureRenderState state) {
        reaping(state);
        highWater(state);
    }

    private void reaping(CreatureRenderState state) {
        float raising = state.windup(AbilityKind.REAPING);
        rightArm.xRot -= raising * 2.1F;
        leftArm.xRot -= raising * 1.6F;
        body.yRot += raising * 0.6F;
        body.xRot -= raising * 0.15F;
        head.yRot -= raising * 0.4F;
        if (state.striking(AbilityKind.REAPING)) {
            float sweep = Mth.sin(state.ageInTicks * 0.45F);
            body.yRot += sweep * 0.7F;
            body.xRot += 0.2F;
            rightArm.xRot -= 1.1F;
            leftArm.xRot -= 0.9F;
            rightArm.yRot += sweep * 0.5F;
        }
    }

    private void highWater(CreatureRenderState state) {
        float filling = state.windup(AbilityKind.HIGH_WATER);
        float tremble = Mth.sin(state.ageInTicks * 1.8F) * 0.05F;
        rightArm.xRot -= filling * (1.7F + tremble);
        leftArm.xRot -= filling * (1.7F - tremble);
        rightArm.zRot += filling * 0.6F;
        leftArm.zRot -= filling * 0.6F;
        head.xRot -= filling * 0.3F;
        body.y -= filling * 3;
        if (state.striking(AbilityKind.HIGH_WATER)) {
            float slosh = Mth.sin(state.ageInTicks * 0.6F);
            rightArm.xRot -= 0.5F + slosh * 0.4F;
            leftArm.xRot -= 0.5F - slosh * 0.4F;
            rightArm.zRot += 0.9F;
            leftArm.zRot -= 0.9F;
            body.zRot += slosh * 0.08F;
        }
    }
}
