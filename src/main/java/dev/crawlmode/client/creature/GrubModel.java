package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class GrubModel extends CreatureModel {
    static final String COCOON = "cocoon";
    static final String BUNG = "bung";
    private static final float WAVE = 1.3F;
    private static final float TURNS_PER_TICK = 0.42F;

    private final List<ModelPart> segments;
    private final ModelPart cocoon;
    private final ModelPart body;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;

    public GrubModel(ModelPart root, CreatureShape shape) {
        super(root, shape);
        segments = Stream.of("segment_1", "segment_2", "segment_3", "segment_4").map(parts).toList();
        cocoon = parts.apply(COCOON);
        body = parts.apply("body");
        rightLeg = parts.apply("right_leg");
        leftLeg = parts.apply("left_leg");
        tail = parts.apply("tail");
    }

    @Override
    public void setupAnim(CreatureRenderState state) {
        super.setupAnim(state);
        crawl(state);
        spin(state);
        roll(state);
    }

    private void crawl(CreatureRenderState state) {
        float effort = Math.min(1, state.walkAnimationSpeed * 1.5F);
        float pulse = state.ageInTicks * 0.08F;
        for (int i = 0; i < segments.size(); i++) {
            ModelPart segment = segments.get(i);
            float wave = Mth.sin(state.walkAnimationPos * WAVE - i * 1.4F);
            segment.xRot += wave * 0.16F * effort;
            segment.yRot += Mth.cos(state.walkAnimationPos * WAVE * 0.5F - i) * 0.12F * effort;
            segment.y -= Math.max(0, wave) * 0.9F * effort;
            segment.yScale = 1 + 0.025F * Mth.sin(pulse - i);
            segment.xScale = 1 - 0.02F * Mth.sin(pulse - i);
        }
        float swell = Mth.sin(state.ageInTicks * 0.1F) * 0.025F;
        body.xScale = 1 + swell;
        body.zScale = 1 + swell;
        body.yScale = 1 - swell;
    }

    private void spin(CreatureRenderState state) {
        float spun = state.windup(AbilityKind.HATCH);
        cocoon.visible = spun > 0;
        if (spun <= 0) {
            return;
        }
        float struggle = spun * spun * spun;
        float size = Math.min(1, spun * 2);
        cocoon.xScale = size;
        cocoon.zScale = size;
        cocoon.yScale = Math.min(1, spun * 1.4F) * (1 + struggle * 0.12F * Mth.sin(state.ageInTicks * 1.7F));
        cocoon.zRot = struggle * 0.16F * Mth.sin(state.ageInTicks * 1.1F);
        cocoon.xRot = struggle * 0.12F * Mth.cos(state.ageInTicks * 1.4F);
        for (ModelPart segment : segments) {
            segment.visible = size < 1;
        }
    }

    private void roll(CreatureRenderState state) {
        float bracing = state.windup(AbilityKind.CHARGE);
        boolean rolling = state.striking(AbilityKind.CHARGE);
        body.xRot -= bracing * 0.35F;
        body.y -= bracing * Math.abs(Mth.sin(state.ageInTicks * 0.8F)) * 3;
        rightLeg.visible = !rolling;
        leftLeg.visible = !rolling;
        tail.visible = !rolling;
        if (rolling) {
            body.xRot = state.ageInTicks * TURNS_PER_TICK;
            body.y += 3;
        }
    }
}
