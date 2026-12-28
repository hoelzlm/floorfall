package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class FrostPoses {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightValve;
    private final ModelPart leftValve;
    private final ModelPart glacier;
    private final ModelPart priceTag;
    private final ModelPart needleGauge;

    FrostPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightValve = parts.apply("right_valve");
        leftValve = parts.apply("left_valve");
        glacier = parts.apply("glacier");
        priceTag = parts.apply("tag");
        needleGauge = parts.apply("thermometer");
    }

    void pose(CreatureRenderState state) {
        idle(state);
        ordinary(state);
        signatures(state);
    }

    private void idle(CreatureRenderState state) {
        priceTag.zRot += Mth.sin(state.ageInTicks * 0.12F) * 0.14F;
        rightValve.xRot += state.ageInTicks * 0.04F;
        leftValve.xRot -= state.ageInTicks * 0.04F;
        needleGauge.yScale = 1 + Mth.sin(state.ageInTicks * 0.08F) * 0.03F;
    }

    private void ordinary(CreatureRenderState state) {
        float stabbing = state.windup(AbilityKind.ERUPT);
        rightArm.xRot -= stabbing * 2.4F;
        leftArm.xRot -= stabbing * 1.6F;
        float stabbed = state.striking(AbilityKind.ERUPT) ? 1 : 0;
        body.xRot += stabbed * 0.45F;
        rightArm.xRot += stabbed * 0.4F;
        float heaving = state.windup(AbilityKind.TOSS);
        rightArm.xRot += heaving * 0.6F;
        leftArm.xRot += heaving * 0.6F;
        body.xRot += heaving * 0.3F;
        float tossed = state.striking(AbilityKind.TOSS) ? 1 : 0;
        rightArm.xRot -= tossed * 2.4F;
        leftArm.xRot -= tossed * 2.4F;
        body.xRot -= tossed * 0.25F;
        float swinging = state.windup(AbilityKind.LASSO);
        rightArm.xRot -= swinging * 2.4F;
        rightArm.zRot += swinging * Mth.sin(state.ageInTicks * 0.9F) * 0.5F;
    }

    private void signatures(CreatureRenderState state) {
        float carving = Math.max(state.windup(AbilityKind.STATUE_GARDEN), state.striking(AbilityKind.STATUE_GARDEN) ? 1 : 0);
        float tap = Math.abs(Mth.sin(state.ageInTicks * 0.28F));
        rightArm.xRot -= carving * (1.3F + tap * 0.5F);
        leftArm.xRot -= carving * (2.2F - tap * 0.9F);
        head.yRot += carving * Mth.sin(state.ageInTicks * 0.09F) * 0.4F;
        glacier.yScale = 1 + carving * tap * 0.1F;
        float tilting = Math.max(state.windup(AbilityKind.TILT), state.striking(AbilityKind.TILT) ? 1 : 0);
        body.zRot += tilting * Mth.sin(state.ageInTicks * 0.14F) * 0.16F;
        rightArm.zRot += tilting * 1.1F;
        leftArm.zRot -= tilting * 1.1F;
        rightValve.xRot += tilting * state.ageInTicks * 0.7F;
        leftValve.xRot -= tilting * state.ageInTicks * 0.7F;
    }
}
