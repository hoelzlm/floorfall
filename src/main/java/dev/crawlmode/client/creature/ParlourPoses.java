package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class ParlourPoses {
    private static final String[] ARMS = {"right_front", "right_mid", "right_hind", "left_front", "left_mid", "left_hind"};

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart crane;
    private final ModelPart hook;
    private final ModelPart rightProng;
    private final ModelPart leftProng;
    private final ModelPart backProng;
    private final ModelPart[] tentacles = new ModelPart[ARMS.length];

    ParlourPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        crane = parts.apply("crane");
        hook = parts.apply("hook");
        rightProng = parts.apply("right_prong");
        leftProng = parts.apply("left_prong");
        backProng = parts.apply("back_prong");
        for (int arm = 0; arm < ARMS.length; arm++) {
            tentacles[arm] = parts.apply(ARMS[arm] + "_tip");
        }
    }

    void pose(CreatureRenderState state) {
        curl(state);
        crosshair(state);
        eightArms(state);
    }

    private void curl(CreatureRenderState state) {
        for (int arm = 0; arm < tentacles.length; arm++) {
            tentacles[arm].xRot += Mth.sin(state.ageInTicks * 0.12F + arm * 1.3F) * 0.15F;
        }
        hook.zRot += Mth.sin(state.ageInTicks * 0.08F) * 0.08F;
    }

    private void crosshair(CreatureRenderState state) {
        float aiming = state.windup(AbilityKind.CROSSHAIR);
        boolean dropping = state.striking(AbilityKind.CROSSHAIR);
        float open = dropping ? -0.2F : aiming * 0.7F;
        rightProng.zRot += open;
        leftProng.zRot -= open;
        backProng.xRot += open;
        hook.y += dropping ? 8 : -aiming * 3;
        crane.yRot += aiming * Mth.sin(state.ageInTicks * 0.2F) * 0.6F;
        rightArm.xRot -= dropping ? 0.4F : aiming * 1.8F;
        leftArm.xRot -= dropping ? 0.4F : aiming * 1.8F;
        body.y += dropping ? 3 : 0;
    }

    private void eightArms(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.EIGHT_ARMS);
        boolean slamming = state.striking(AbilityKind.EIGHT_ARMS);
        for (int arm = 0; arm < tentacles.length; arm++) {
            tentacles[arm].xRot -= raised * 1.1F;
            if (slamming) {
                tentacles[arm].xRot += 0.3F + Mth.sin(state.ageInTicks * 0.45F + arm * Mth.PI) * 0.6F;
            }
        }
        float striking = slamming ? Mth.sin(state.ageInTicks * 0.45F) : 0;
        rightArm.zRot += raised * 1.8F + (slamming ? 0.9F + striking : 0);
        leftArm.zRot -= raised * 1.8F + (slamming ? 0.9F - striking : 0);
        head.xRot -= raised * 0.3F;
        body.y -= raised * 3;
    }
}
