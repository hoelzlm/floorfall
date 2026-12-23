package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class WingedModel extends CreatureModel {
    static final String WING = "right_wing";
    private static final float BEAT = 2.4F;
    private static final float WEAK_BEAT = 0.8F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart abdomen;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightRearWing;
    private final ModelPart leftRearWing;

    public WingedModel(ModelPart root, CreatureShape shape) {
        super(root, shape);
        body = parts.apply("body");
        head = parts.apply("head");
        abdomen = parts.apply("abdomen");
        rightWing = parts.apply(WING);
        leftWing = parts.apply("left_wing");
        rightRearWing = parts.apply("right_rear_wing");
        leftRearWing = parts.apply("left_rear_wing");
    }

    @Override
    protected void walk(CreatureRenderState state) {
        if (!state.airborne) {
            super.walk(state);
        }
    }

    @Override
    public void setupAnim(CreatureRenderState state) {
        super.setupAnim(state);
        flap(state);
        float bob = Mth.sin(state.ageInTicks * 0.18F);
        if (state.airborne) {
            body.y += bob * 0.9F;
            body.xRot += Math.min(1, state.walkAnimationSpeed) * 0.25F;
            abdomen.xRot += bob * 0.07F;
        } else {
            body.zRot += 0.35F + Mth.sin(state.ageInTicks * 0.9F) * 0.06F;
            body.y += 2;
        }
        float aiming = state.windup(AbilityKind.VOLLEY, AbilityKind.DIVE);
        float diving = state.striking(AbilityKind.DIVE) ? 1 : 0;
        body.xRot -= aiming * 0.55F + diving * 0.35F;
        head.xRot += aiming * 0.4F + diving * 0.3F;
        abdomen.xRot -= aiming * 0.7F + diving * 1.1F;
        body.z += aiming * 2;
    }

    private void flap(CreatureRenderState state) {
        float beat = state.ageInTicks * (state.airborne ? BEAT : WEAK_BEAT);
        float reach = state.airborne ? 0.65F : 0.18F;
        float droop = state.airborne ? -0.15F : 0.45F;
        float front = Mth.sin(beat) * reach + droop;
        float rear = Mth.sin(beat + 0.9F) * reach + droop;
        rightWing.zRot -= front;
        leftWing.zRot += front;
        rightRearWing.zRot -= rear;
        leftRearWing.zRot += rear;
    }
}
