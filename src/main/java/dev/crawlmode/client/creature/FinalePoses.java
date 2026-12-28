package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class FinalePoses {
    private static final float QUARTER = Mth.HALF_PI;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart lamp;
    private final ModelPart flames;
    private final ModelPart cape;

    FinalePoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        lamp = parts.apply("lamp");
        flames = parts.apply("flames");
        cape = parts.apply("cape");
    }

    void pose(CreatureRenderState state) {
        flicker(state);
        duel(state);
        dance(state);
        conjure(state);
        blaze(state);
        read(state);
        mend(state);
        rule(state);
        light(state);
        perform(state);
        pan(state);
        swing(state);
    }

    private static float held(CreatureRenderState state, AbilityKind kind) {
        return state.striking(kind) ? 1 : 0;
    }

    private void flicker(CreatureRenderState state) {
        flames.yScale = 1 + 0.14F * Mth.sin(state.ageInTicks * 0.7F);
        flames.xScale = 1 + 0.08F * Mth.sin(state.ageInTicks * 0.9F + 1);
        flames.zScale = flames.xScale;
        cape.xRot += 0.06F * Mth.sin(state.ageInTicks * 0.1F) + Math.min(1, state.walkAnimationSpeed) * 0.5F;
    }

    private void duel(CreatureRenderState state) {
        float drawn = state.windup(AbilityKind.FINALE_RIPOSTE);
        float guarding = held(state, AbilityKind.FINALE_RIPOSTE);
        rightArm.xRot = Mth.lerp(drawn, rightArm.xRot, -QUARTER + 0.25F);
        rightArm.z += drawn * 3;
        leftArm.xRot += drawn * 0.7F;
        leftArm.zRot -= drawn * 0.9F;
        body.yRot += drawn * 0.5F;
        rightArm.xRot = Mth.lerp(guarding, rightArm.xRot, -2.5F);
        rightArm.zRot -= guarding * 0.45F;
        leftArm.xRot += guarding * 0.5F;
        leftArm.zRot -= guarding * 0.5F;
        body.zRot += guarding * 0.04F * Mth.sin(state.ageInTicks * 0.3F);
    }

    private void dance(CreatureRenderState state) {
        float dancing = held(state, AbilityKind.FINALE_WALTZ);
        body.yRot += dancing * state.ageInTicks * 0.175F;
        body.zRot += dancing * 0.1F * Mth.sin(state.ageInTicks * 0.175F);
        body.y -= dancing * Math.abs(Mth.sin(state.ageInTicks * 0.26F)) * 1.5F;
        body.y += state.windup(AbilityKind.FINALE_WALTZ) * 2;
        body.xRot += state.windup(AbilityKind.FINALE_WALTZ) * 0.3F;
    }

    private void conjure(CreatureRenderState state) {
        float raising = state.windup(AbilityKind.FINALE_SECOND_MASK);
        leftArm.xRot -= raising * 2.6F;
        head.xRot -= raising * 0.2F;
        float lighting = state.windup(AbilityKind.FINALE_HOT_POTATO);
        rightArm.xRot = Mth.lerp(lighting, rightArm.xRot, -QUARTER);
        leftArm.xRot = Mth.lerp(lighting, leftArm.xRot, -QUARTER);
        flames.y -= lighting * 2;
    }

    private void blaze(CreatureRenderState state) {
        float bracing = state.windup(AbilityKind.FINALE_BLAZE_TRAIL);
        float dashing = held(state, AbilityKind.FINALE_BLAZE_TRAIL);
        body.xRot += dashing * 0.6F - bracing * 0.25F;
        flames.yScale += bracing * 0.5F;
        flames.xRot -= dashing * 0.7F;
        rightArm.xRot += (bracing + dashing) * 0.9F;
        leftArm.xRot += (bracing + dashing) * 0.9F;
    }

    private void light(CreatureRenderState state) {
        float shining = Math.max(state.windup(AbilityKind.FINALE_BURNING_GLASS), held(state, AbilityKind.FINALE_BURNING_GLASS));
        lamp.xRot += shining * 0.35F + state.xRot * Mth.DEG_TO_RAD;
        lamp.zRot += shining * 0.04F * Mth.sin(state.ageInTicks * 1.7F);
        head.xRot += shining * 0.2F;
    }

    private void read(CreatureRenderState state) {
        float reading = held(state, AbilityKind.FINALE_STUDIED);
        float beckoning = state.windup(AbilityKind.FINALE_STUDIED);
        leftArm.xRot = Mth.lerp(Math.max(reading * 0.7F, beckoning), leftArm.xRot, -1.5F);
        leftArm.yRot += beckoning * 0.4F;
        head.zRot += reading * 0.18F;
    }

    private void mend(CreatureRenderState state) {
        float hauling = Math.max(state.windup(AbilityKind.FINALE_TOWEL), held(state, AbilityKind.FINALE_TOWEL));
        rightArm.xRot -= hauling * (1.3F + 0.3F * Mth.sin(state.ageInTicks * 0.5F));
        leftArm.xRot -= hauling * (1.3F - 0.3F * Mth.sin(state.ageInTicks * 0.5F));
        body.xRot -= hauling * 0.15F;
    }

    private void rule(CreatureRenderState state) {
        float conducting = Math.max(state.windup(AbilityKind.FINALE_CHAIRS), held(state, AbilityKind.FINALE_CHAIRS));
        rightArm.xRot = Mth.lerp(conducting, rightArm.xRot, -2 + 0.5F * Mth.sin(state.ageInTicks * 0.24F));
        rightArm.zRot += conducting * 0.4F * Mth.cos(state.ageInTicks * 0.24F);
        leftArm.zRot -= conducting * 0.6F;
        float roaring = state.windup(AbilityKind.FINALE_POWDER_TRAIL);
        head.xRot -= roaring * 0.5F;
        body.y -= roaring * 2 * Math.abs(Mth.sin(state.ageInTicks * 0.3F));
    }

    private void perform(CreatureRenderState state) {
        float playing = Math.max(state.windup(AbilityKind.FINALE_GREATEST_HITS), held(state, AbilityKind.FINALE_GREATEST_HITS));
        float beat = Math.abs(Mth.sin(state.ageInTicks * Mth.PI / 32));
        rightArm.xRot = Mth.lerp(playing, rightArm.xRot, -3 + beat * 0.8F);
        leftArm.xRot = Mth.lerp(playing, leftArm.xRot, -3 + (1 - beat) * 0.8F);
        rightArm.zRot += playing * 0.5F;
        leftArm.zRot -= playing * 0.5F;
        head.xRot -= playing * 0.25F;
    }

    private void pan(CreatureRenderState state) {
        float scoring = state.windup(AbilityKind.FINALE_PANNED);
        float flinging = held(state, AbilityKind.FINALE_PANNED);
        rightArm.xRot -= scoring * 2.4F;
        rightArm.zRot += scoring * 0.3F * Mth.sin(state.ageInTicks * 0.9F);
        leftArm.zRot -= scoring * 0.5F;
        head.xRot += scoring * 0.3F;
        rightArm.xRot -= flinging * 0.9F;
        rightArm.zRot += flinging * 0.9F;
        leftArm.zRot -= flinging * 1.1F;
        head.xRot -= flinging * 0.2F;
    }

    private void swing(CreatureRenderState state) {
        float hauling = state.windup(AbilityKind.FINALE_COUNTERWEIGHTS);
        rightArm.xRot -= hauling * 2.7F;
        leftArm.xRot -= hauling * 2.7F;
        body.xRot -= hauling * 0.15F;
        if (state.striking(AbilityKind.FINALE_COUNTERWEIGHTS)) {
            float pull = Mth.sin(state.ageInTicks * 0.3F);
            rightArm.xRot -= 1.4F + pull * 1.1F;
            leftArm.xRot -= 1.4F - pull * 1.1F;
            body.zRot += pull * 0.08F;
        }
    }
}
