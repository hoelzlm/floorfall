package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class ArcadePoses {
    private static final float QUARTER = Mth.HALF_PI;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightThumb;
    private final ModelPart leftThumb;
    private final ModelPart carousel;
    private final ModelPart lantern;

    ArcadePoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightThumb = parts.apply("right_thumb");
        leftThumb = parts.apply("left_thumb");
        carousel = parts.apply("carousel");
        lantern = parts.apply("lantern");
    }

    void pose(CreatureRenderState state) {
        carousel.yRot += state.ageInTicks * 0.03F;
        aim(state);
        haul(state);
        close(state);
        grip(state);
        sing(state);
        swingTheChain(state);
        spin(state);
        raiseTheSea(state);
    }

    private void aim(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.BUBBLE, AbilityKind.BOUNCE);
        rightArm.xRot = Mth.lerp(raised, rightArm.xRot, -QUARTER);
        head.xRot -= raised * 0.15F;
    }

    private void haul(CreatureRenderState state) {
        float reach = Math.max(state.windup(AbilityKind.DRAG), held(state, AbilityKind.DRAG));
        float pull = held(state, AbilityKind.DRAG) * Mth.sin(state.ageInTicks * 0.6F) * 0.35F;
        rightArm.xRot -= reach * 0.9F + pull;
        leftArm.xRot -= reach * 0.9F - pull;
        body.xRot -= reach * 0.14F;
    }

    private void close(CreatureRenderState state) {
        float shut = Math.max(state.windup(AbilityKind.GUARD), held(state, AbilityKind.GUARD));
        body.y += shut * 2;
        head.y += shut * 2;
        rightArm.yRot -= shut * 0.75F;
        leftArm.yRot += shut * 0.75F;
        rightArm.xRot -= shut * 0.35F;
        leftArm.xRot -= shut * 0.35F;
    }

    private void grip(CreatureRenderState state) {
        float opening = state.windup(AbilityKind.CLAMP);
        float holding = held(state, AbilityKind.CLAMP);
        rightArm.yRot += opening * 0.55F - holding * 0.3F;
        leftArm.yRot -= opening * 0.55F - holding * 0.3F;
        float chew = opening * 0.6F + holding * (0.1F + 0.12F * Mth.sin(state.ageInTicks * 0.9F));
        rightThumb.xRot += chew;
        leftThumb.xRot += chew;
        body.zRot += holding * Mth.sin(state.ageInTicks * 0.5F) * 0.05F;
    }

    private void sing(CreatureRenderState state) {
        float luring = Math.max(state.windup(AbilityKind.LURE), held(state, AbilityKind.LURE));
        float swelling = Math.max(state.windup(AbilityKind.CRESCENDO), held(state, AbilityKind.CRESCENDO));
        float charging = state.windup(AbilityKind.CONDUCT);
        jaw.xRot += luring * (0.35F + 0.12F * Mth.sin(state.ageInTicks * 0.5F)) + swelling * 0.8F;
        body.zRot += luring * Mth.sin(state.ageInTicks * 0.18F) * 0.16F;
        rightArm.zRot += luring * 0.7F + swelling * 1.3F;
        leftArm.zRot -= luring * 0.7F + swelling * 1.3F;
        head.xRot -= swelling * 0.45F;
        body.xRot -= swelling * 0.2F;
        body.y -= swelling * 3;
        float glow = 1 + luring * (0.35F + 0.25F * Mth.sin(state.ageInTicks * 0.4F));
        lantern.xScale = glow;
        lantern.yScale = glow;
        lantern.zScale = glow;
        body.zRot += charging * Mth.sin(state.ageInTicks * 3.3F) * 0.08F;
        body.xRot -= charging * 0.25F;
    }

    private void swingTheChain(CreatureRenderState state) {
        float winding = state.windup(AbilityKind.SWEEP);
        float swinging = held(state, AbilityKind.SWEEP);
        float out = Math.max(winding, swinging);
        rightArm.xRot = Mth.lerp(out, rightArm.xRot, -1.15F);
        body.yRot -= winding * 0.6F;
        body.xRot += swinging * 0.15F;
        leftArm.zRot -= out * 0.8F;
    }

    private void spin(CreatureRenderState state) {
        float winding = state.windup(AbilityKind.CAROM);
        float sliding = held(state, AbilityKind.CAROM);
        carousel.yRot += (winding * winding + sliding) * state.ageInTicks * 0.6F;
        body.y += Math.max(winding, sliding) * 3;
        rightArm.yRot -= Math.max(winding, sliding) * 0.8F;
        leftArm.yRot += Math.max(winding, sliding) * 0.8F;
        body.zRot += sliding * Mth.sin(state.ageInTicks * 1.1F) * 0.1F;
    }

    private void raiseTheSea(CreatureRenderState state) {
        float rising = state.windup(AbilityKind.BREAKER);
        float thrown = held(state, AbilityKind.BREAKER);
        rightArm.xRot -= rising * 2.1F - thrown * 0.3F;
        leftArm.xRot -= rising * 2.1F - thrown * 0.3F;
        body.y -= rising * 5;
        head.xRot -= rising * 0.35F;
        body.xRot += thrown * 0.3F;
        jaw.xRot += Math.max(rising, thrown) * 0.6F;
    }

    private static float held(CreatureRenderState state, AbilityKind kind) {
        return state.striking(kind) ? 1 : 0;
    }
}
