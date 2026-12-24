package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class RailPoses {
    private static final int FEELERS = 13;
    private static final float ACROSS = 1.5F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart nose;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart lamp;
    private final ModelPart paddle;
    private final ModelPart door;
    private final ModelPart rattle;
    private final List<ModelPart> feelers;

    RailPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        nose = parts.apply("nose");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightEar = parts.apply("right_ear");
        leftEar = parts.apply("left_ear");
        lamp = parts.apply("lamp");
        paddle = parts.apply("paddle");
        door = parts.apply("carriage_door");
        rattle = parts.apply("rattle");
        feelers = IntStream.range(0, FEELERS).mapToObj(n -> parts.apply("feeler_tip_" + n)).toList();
    }

    void pose(CreatureRenderState state) {
        sniff(state);
        staff(state);
        dig(state);
        gang(state);
        bosses(state);
    }

    private static float acting(CreatureRenderState state, AbilityKind kind) {
        return Math.max(state.windup(kind), state.striking(kind) ? 1 : 0);
    }

    private static float spent(CreatureRenderState state, AbilityKind kind) {
        return state.striking(kind) ? 1 - state.actProgress : 0;
    }

    private void sniff(CreatureRenderState state) {
        for (int i = 0; i < feelers.size(); i++) {
            feelers.get(i).xRot += Mth.sin(state.ageInTicks * 0.55F + i * 1.7F) * 0.22F;
        }
        nose.zRot += Mth.sin(state.ageInTicks * 0.09F) * 0.15F;
        rattle.zRot += Mth.sin(state.ageInTicks * 0.05F) * 0.05F;
    }

    private void staff(CreatureRenderState state) {
        float shake = Mth.sin(state.ageInTicks * 1.8F);
        float fining = state.windup(AbilityKind.RAIL_PENALTY);
        float collecting = state.striking(AbilityKind.RAIL_PENALTY) ? 1 : 0;
        leftArm.xRot -= fining * 0.7F + collecting * 0.5F;
        rightArm.xRot -= fining * (0.8F + shake * 0.15F);
        head.xRot += collecting * 0.25F;
        rightArm.zRot += collecting * shake * 0.25F;
        float halting = acting(state, AbilityKind.RAIL_HALT);
        rightArm.xRot = Mth.lerp(halting, rightArm.xRot, -2.95F);
        rightArm.zRot += halting * Mth.sin(state.ageInTicks * 0.35F) * 0.35F;
        lamp.xRot += halting * 2.25F;
        leftArm.xRot -= halting * 0.9F;
        float calling = acting(state, AbilityKind.RAIL_REGROUP);
        head.xRot -= calling * (0.45F + shake * 0.04F);
        jaw.xScale = 1 + calling * (0.12F + shake * 0.06F);
        jaw.yScale = jaw.xScale;
        rightArm.xRot -= calling * 1.6F;
        leftArm.xRot -= calling * 1.6F;
        rightArm.zRot += calling * 0.6F;
        leftArm.zRot -= calling * 0.6F;
    }

    private void dig(CreatureRenderState state) {
        float scrape = Mth.sin(state.ageInTicks * 1.3F);
        float digging = Math.max(state.windup(AbilityKind.RAIL_BURROW, AbilityKind.RAIL_BREACH, AbilityKind.RAIL_SINKHOLE),
                state.depth > 0 ? 1 : 0);
        rightArm.xRot += digging * scrape * 0.7F;
        leftArm.xRot -= digging * scrape * 0.7F;
        body.xRot += digging * 0.3F;
        head.xRot += digging * 0.35F;
        body.y += digging * (1.5F + scrape * 0.5F);
        float listening = state.windup(AbilityKind.SHOOT, AbilityKind.RALLY, AbilityKind.HEAL);
        rightEar.zRot -= listening * 0.3F;
        leftEar.zRot += listening * 0.3F;
        rattle.zRot += listening * scrape * 0.3F;
    }

    private void gang(CreatureRenderState state) {
        float laying = state.windup(AbilityKind.RAIL_TRAP);
        rightArm.xRot -= laying * 2.6F;
        body.yRot += laying * 0.3F;
        float thrown = spent(state, AbilityKind.RAIL_TRAP);
        rightArm.xRot += thrown * 0.8F;
        float guarding = acting(state, AbilityKind.RAIL_GUARD);
        door.xRot += guarding * 0.02F;
        door.yRot -= guarding * 0.1F;
        door.z += guarding * 2;
        body.xRot += guarding * 0.12F;
        leftArm.xRot -= guarding * 0.2F;
        head.y -= guarding * -1;
        float wiring = acting(state, AbilityKind.RAIL_WIRE);
        rightArm.xRot -= wiring * (0.7F + Mth.sin(state.ageInTicks * 2.6F) * 0.08F);
        leftArm.xRot -= wiring * 0.9F;
        rightArm.zRot += wiring * 0.5F;
        leftArm.zRot -= wiring * 0.5F;
    }

    private void bosses(CreatureRenderState state) {
        float whistling = acting(state, AbilityKind.RAIL_EXPRESS);
        rightArm.xRot = Mth.lerp(whistling, rightArm.xRot, -2.7F + Mth.sin(state.ageInTicks * 0.45F) * 0.3F);
        paddle.xRot -= whistling * 1.1F;
        leftArm.xRot -= whistling * 0.8F;
        head.xRot -= whistling * 0.15F;
        float spreading = acting(state, AbilityKind.RAIL_TURNTABLE);
        rightArm.xRot = Mth.lerp(spreading, rightArm.xRot, 0);
        leftArm.xRot = Mth.lerp(spreading, leftArm.xRot, 0);
        rightArm.zRot = Mth.lerp(spreading, rightArm.zRot, ACROSS);
        leftArm.zRot = Mth.lerp(spreading, leftArm.zRot, -ACROSS);
        body.y += spreading * 3;
    }
}
