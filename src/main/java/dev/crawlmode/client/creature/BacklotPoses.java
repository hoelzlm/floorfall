package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class BacklotPoses {
    private static final float QUARTER = Mth.HALF_PI;
    private static final float DOOR_OPEN = 1.9F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightDoor;
    private final ModelPart leftDoor;
    private final ModelPart lid;
    private final ModelPart keys;
    private final ModelPart clapper;
    private final ModelPart rightReel;
    private final ModelPart leftReel;
    private final ModelPart crane;

    BacklotPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightLeg = parts.apply("right_leg");
        leftLeg = parts.apply("left_leg");
        rightDoor = parts.apply("right_door");
        leftDoor = parts.apply("left_door");
        lid = parts.apply("piano_lid");
        keys = parts.apply("keys");
        clapper = parts.apply("clapper");
        rightReel = parts.apply("right_reel");
        leftReel = parts.apply("left_reel");
        crane = parts.apply("crane");
    }

    void pose(CreatureRenderState state) {
        float running = 0.05F + 0.4F * act(state, AbilityKind.BACKLOT_FLASH);
        rightReel.xRot += state.ageInTicks * running;
        leftReel.xRot += state.ageInTicks * running;
        crane.zRot += Mth.sin(state.ageInTicks * 0.05F) * 0.06F;
        playDead(state);
        swing(state);
        conduct(state);
        standStill(state);
        play(state);
        openUp(state);
        light(state);
        clap(state);
        topple(state);
        copy(state);
        call(state);
    }

    private static float act(CreatureRenderState state, AbilityKind kind) {
        return Math.max(state.windup(kind), state.striking(kind) ? 1 : 0);
    }

    private void playDead(CreatureRenderState state) {
        float wave = Math.max(0, Mth.sin(state.ageInTicks * 0.16F)) * state.lying;
        leftArm.xRot -= wave * 1.4F;
        leftArm.zRot -= state.lying * 0.5F;
        rightArm.zRot += state.lying * 0.9F;
        rightLeg.zRot += state.lying * 0.35F;
        leftLeg.xRot -= state.lying * 0.3F;
        head.zRot += state.lying * 0.3F;
    }

    private void swing(CreatureRenderState state) {
        float up = act(state, AbilityKind.BACKLOT_SWING);
        rightArm.xRot = Mth.lerp(up, rightArm.xRot, -2.9F);
        leftArm.xRot = Mth.lerp(up, leftArm.xRot, -2.9F);
        if (state.striking(AbilityKind.BACKLOT_SWING)) {
            float over = Mth.sin(state.actProgress * Mth.TWO_PI) * 0.7F;
            body.xRot += over;
            rightLeg.xRot -= 0.7F;
            leftLeg.xRot -= 0.5F;
        }
    }

    private void conduct(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.BACKLOT_SQUIBS);
        float pushed = state.striking(AbilityKind.BACKLOT_SQUIBS) ? 1 : 0;
        rightArm.xRot -= raised * 1.7F + pushed * 0.5F;
        leftArm.xRot -= raised * 1.7F + pushed * 0.5F;
        body.xRot += pushed * 0.45F;
        float applause = state.windup(AbilityKind.BACKLOT_ENCORE);
        float beat = Mth.sin(state.ageInTicks * 1.2F) * 0.35F;
        rightArm.xRot -= applause * 1.5F;
        leftArm.xRot -= applause * 1.5F;
        rightArm.yRot -= applause * (0.35F + beat);
        leftArm.yRot += applause * (0.35F + beat);
    }

    private void standStill(CreatureRenderState state) {
        float still = act(state, AbilityKind.BACKLOT_POSE);
        body.zRot *= 1 - still;
        rightArm.xRot *= 1 - still;
        leftArm.xRot *= 1 - still;
        if (state.striking(AbilityKind.BACKLOT_POSE)) {
            float itch = state.actProgress * state.actProgress;
            body.zRot += Mth.sin(state.ageInTicks * 2.8F) * 0.12F * itch;
            head.y -= itch * 1.5F;
        }
    }

    private void play(CreatureRenderState state) {
        float playing = act(state, AbilityKind.BACKLOT_SCALES);
        lid.xRot -= playing * (0.7F + 0.25F * Mth.sin(state.ageInTicks * 1.4F));
        keys.y += playing * Mth.sin(state.ageInTicks * 2.2F) * 0.5F;
        body.zRot += playing * Mth.sin(state.ageInTicks * 0.9F) * 0.06F;
        body.y -= playing * Math.abs(Mth.sin(state.ageInTicks * 0.9F));
    }

    private void openUp(CreatureRenderState state) {
        float open = act(state, AbilityKind.BACKLOT_FITTING);
        float ajar = 0.08F + 0.05F * Mth.sin(state.ageInTicks * 0.1F);
        rightDoor.yRot += ajar + open * DOOR_OPEN;
        leftDoor.yRot -= ajar + open * DOOR_OPEN;
        float thrown = state.windup(AbilityKind.VOLLEY);
        rightDoor.yRot += thrown * 0.8F;
        leftDoor.yRot -= thrown * 0.8F;
    }

    private void light(CreatureRenderState state) {
        float aim = act(state, AbilityKind.BACKLOT_LIMELIGHT);
        rightArm.xRot = Mth.lerp(aim, rightArm.xRot, -1.35F);
        leftArm.xRot = Mth.lerp(aim, leftArm.xRot, -1.35F);
        float focus = state.windup(AbilityKind.BACKLOT_FLASH);
        head.xRot += focus * 0.1F;
        body.y -= focus * 1.5F;
        body.zRot += focus * Mth.sin(state.ageInTicks * 2.4F) * 0.04F;
    }

    private void clap(CreatureRenderState state) {
        float open = state.windup(AbilityKind.BACKLOT_CONTINUITY);
        clapper.zRot -= open * 0.8F;
        rightArm.xRot -= open * 0.6F;
        leftArm.xRot -= act(state, AbilityKind.BACKLOT_CONTINUITY) * 0.5F;
        head.xRot += state.striking(AbilityKind.BACKLOT_CONTINUITY) ? 0.25F : 0;
    }

    private void topple(CreatureRenderState state) {
        float heave = state.windup(AbilityKind.BACKLOT_FACADE);
        rightArm.xRot -= heave * 2.6F;
        leftArm.xRot -= heave * 2.6F;
        rightArm.zRot += heave * 0.5F;
        leftArm.zRot -= heave * 0.5F;
        body.xRot -= heave * 0.15F;
        if (state.striking(AbilityKind.BACKLOT_FACADE)) {
            rightArm.xRot -= 0.7F;
            leftArm.xRot -= 0.7F;
            rightArm.zRot += 1;
            leftArm.zRot -= 1;
            body.xRot -= 0.12F;
        }
    }

    private void copy(CreatureRenderState state) {
        float copying = act(state, AbilityKind.BACKLOT_STAND_IN);
        float turn = Mth.sin(state.ageInTicks * 0.35F);
        rightArm.xRot -= copying * (1.3F + turn * 0.7F);
        leftArm.xRot -= copying * (1.3F - turn * 0.7F);
        body.zRot += copying * turn * 0.12F;
        jaw.xRot += copying * 0.5F;
    }

    private void call(CreatureRenderState state) {
        float calling = act(state, AbilityKind.BACKLOT_SHOT_LIST);
        rightArm.xRot = Mth.lerp(calling, rightArm.xRot, -QUARTER);
        leftArm.xRot = Mth.lerp(calling, leftArm.xRot, -1.1F);
        leftArm.yRot += calling * Mth.sin(state.actProgress * 3 * Mth.PI) * 0.9F;
        jaw.xRot += calling * (0.2F + 0.15F * Mth.sin(state.ageInTicks * 0.9F));
    }
}
