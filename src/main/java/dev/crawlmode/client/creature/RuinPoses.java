package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class RuinPoses {
    private static final float WHIRL_SPEED = 0.75F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final List<ModelPart> frontLegs;
    private final List<ModelPart> hindLegs;
    private final List<ModelPart> wisps;
    private final boolean floats;

    RuinPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        neck = parts.apply("neck");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        tail = parts.apply("tail");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        frontLegs = Stream.of("right_front_leg", "left_front_leg").map(parts).toList();
        hindLegs = Stream.of("right_hind_leg", "left_hind_leg").map(parts).toList();
        wisps = Stream.of("wisp", "wisp_middle", "wisp_tip").map(parts).toList();
        floats = !wisps.getFirst().isEmpty();
    }

    void pose(CreatureRenderState state) {
        if (floats) {
            hover(state);
        }
        fade(state);
        pounce(state);
        toss(state);
        cast(state);
        whirl(state);
        tail.xRot += Math.min(1, state.walkAnimationSpeed) * 0.25F;
    }

    private void hover(CreatureRenderState state) {
        float speed = Math.min(1, state.walkAnimationSpeed);
        body.y += Mth.sin(state.ageInTicks * 0.08F) * 1.1F - 1;
        body.xRot += speed * 0.25F;
        for (int i = 0; i < wisps.size(); i++) {
            wisps.get(i).xRot += Mth.sin(state.ageInTicks * 0.11F - i) * 0.1F + speed * 0.22F;
            wisps.get(i).zRot += Mth.sin(state.ageInTicks * 0.07F - i * 0.8F) * 0.09F;
        }
    }

    private void fade(CreatureRenderState state) {
        float shrouding = Math.max(state.windup(AbilityKind.FADE), state.striking(AbilityKind.FADE) ? 1 : 0);
        rightArm.xRot -= shrouding * 0.9F;
        leftArm.xRot -= shrouding * 0.9F;
        rightArm.yRot -= shrouding * 0.7F;
        leftArm.yRot += shrouding * 0.7F;
        head.xRot += shrouding * 0.35F;
        body.xRot += shrouding * 0.2F;
    }

    private void pounce(CreatureRenderState state) {
        float crouch = state.windup(AbilityKind.POUNCE);
        float leap = state.striking(AbilityKind.POUNCE) ? 1 - state.actProgress : 0;
        body.y += crouch * 3;
        body.z += crouch * 2;
        body.xRot += crouch * 0.12F - leap * 0.35F;
        neck.xRot -= crouch * 0.15F;
        jaw.xRot += (crouch + leap) * 0.5F;
        tail.zRot += crouch * Mth.sin(state.ageInTicks * 0.8F) * 0.5F;
        frontLegs.forEach(leg -> leg.xRot -= crouch * 0.55F + leap * 1.2F);
        hindLegs.forEach(leg -> leg.xRot += crouch * 0.5F + leap * 1.1F);
    }

    private void toss(CreatureRenderState state) {
        float lowered = state.windup(AbilityKind.TOSS);
        float thrown = state.striking(AbilityKind.TOSS) ? 1 - state.actProgress : 0;
        head.xRot += lowered * 0.6F - thrown * 0.9F;
        head.y += lowered * 2 - thrown * 2;
        body.xRot += lowered * 0.08F - thrown * 0.14F;
        frontLegs.forEach(leg -> leg.xRot -= thrown * 0.5F);
    }

    private void cast(CreatureRenderState state) {
        float tremble = Mth.sin(state.ageInTicks * 2.6F) * 0.06F;
        float aiming = state.windup(AbilityKind.SCATTER);
        float kick = state.striking(AbilityKind.SCATTER) ? 1 - state.actProgress : 0;
        rightArm.xRot -= aiming * 0.55F + kick * 1.3F;
        leftArm.xRot -= aiming * 0.75F + kick * 1.2F;
        body.xRot -= kick * 0.3F;
        float reaching = state.windup(AbilityKind.GRASP);
        rightArm.xRot -= reaching * (0.6F + tremble);
        rightArm.zRot += reaching * Mth.sin(state.ageInTicks * 0.7F) * 0.3F;
        body.yRot += reaching * 0.35F;
        float calling = Math.max(state.windup(AbilityKind.ERUPT, AbilityKind.RIPPLE), state.striking(AbilityKind.ERUPT) ? 1 : 0);
        rightArm.xRot -= calling * (1.5F + tremble);
        leftArm.xRot -= calling * (1.5F - tremble);
        rightArm.zRot += calling * 0.4F;
        leftArm.zRot -= calling * 0.4F;
        head.xRot -= calling * 0.25F;
        body.y -= state.windup(AbilityKind.RIPPLE) * (floats ? 5 : 1);
        float spent = state.striking(AbilityKind.RIPPLE) ? 1 - state.actProgress : 0;
        rightArm.zRot += spent * 0.9F;
        leftArm.zRot -= spent * 0.9F;
        body.y += spent;
    }

    private void whirl(CreatureRenderState state) {
        float winding = state.windup(AbilityKind.WHIRL);
        body.yRot += winding * 0.9F;
        rightArm.zRot += winding * 1.2F;
        if (state.striking(AbilityKind.WHIRL)) {
            body.yRot = state.ageInTicks * -WHIRL_SPEED;
            rightArm.xRot = 0;
            leftArm.xRot = 0;
            rightArm.zRot = 1.45F;
            leftArm.zRot = -1.1F;
        }
    }
}
