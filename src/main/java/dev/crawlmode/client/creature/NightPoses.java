package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class NightPoses {
    private static final float ONE_BEAT = 20;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart lid;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart drum;
    private final ModelPart cymbals;

    NightPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        lid = parts.apply("lid");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        drum = parts.apply("drum");
        cymbals = parts.apply("cymbals");
    }

    void pose(CreatureRenderState state) {
        claim(state);
        beats(state);
        lid.xRot += Math.max(0, Mth.sin(state.ageInTicks * 0.07F) - 0.8F) * -0.6F;
    }

    private void claim(CreatureRenderState state) {
        float calling = Math.max(state.windup(AbilityKind.BAGGAGE_CLAIM), state.striking(AbilityKind.BAGGAGE_CLAIM) ? 1 : 0);
        lid.xRot -= calling * 1.1F;
        rightArm.xRot -= calling * 1.7F;
        rightArm.zRot += calling * 0.5F;
        leftArm.xRot -= calling * 0.6F;
        head.yRot += calling * Mth.sin(state.ageInTicks * 0.3F) * 0.35F;
        if (state.striking(AbilityKind.BAGGAGE_CLAIM)) {
            lid.xRot += 1.1F;
            body.xRot += 0.25F;
        }
    }

    private void beats(CreatureRenderState state) {
        boolean playing = state.striking(AbilityKind.FOUR_BEATS);
        float counting = state.windup(AbilityKind.FOUR_BEATS);
        float tempo = state.ageInTicks * Mth.PI * 2 / ONE_BEAT;
        float hit = Math.max(0, Mth.sin(tempo));
        float strength = Math.max(counting, playing ? 1 : 0);
        rightArm.xRot -= strength * (1.2F + hit * 1.3F);
        leftArm.xRot -= strength * (1.2F + (1 - hit) * 1.3F);
        body.y += strength * hit * 2.5F;
        head.xRot += strength * hit * 0.25F;
        drum.zScale = 1 + strength * hit * 0.12F;
        drum.yScale = drum.zScale;
        cymbals.xScale = 1 + strength * hit * 0.25F;
    }
}
