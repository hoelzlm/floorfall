package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class ColdPoses {
    private static final int TRUNK = 4;
    private static final float SHUT = 0.66F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart cleaver;
    private final ModelPart lid;
    private final ModelPart tongue;
    private final ModelPart glare;
    private final ModelPart lowerTeeth;
    private final ModelPart label;
    private final ModelPart snowball;
    private final ModelPart whip;
    private final ModelPart lash;
    private final ModelPart driver;
    private final List<ModelPart> legs;
    private final List<ModelPart> trunk;

    ColdPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        head = parts.apply("head");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        cleaver = parts.apply("cleaver");
        lid = parts.apply("cold_lid");
        tongue = parts.apply("tongue");
        glare = parts.apply("glare");
        lowerTeeth = parts.apply("lower_teeth");
        label = parts.apply("label");
        snowball = parts.apply("snowball");
        whip = parts.apply("whip");
        lash = parts.apply("lash");
        driver = parts.apply("driver");
        legs = List.of(parts.apply("right_front_leg"), parts.apply("left_front_leg"), parts.apply("right_hind_leg"), parts.apply("left_hind_leg"));
        trunk = IntStream.rangeClosed(1, TRUNK).mapToObj(n -> parts.apply("trunk_" + n)).toList();
    }

    void pose(CreatureRenderState state) {
        idle(state);
        butchers(state);
        parcels(state);
        team(state);
        bosses(state);
    }

    private static float acting(CreatureRenderState state, AbilityKind kind) {
        return Math.max(state.windup(kind), state.striking(kind) ? 1 : 0);
    }

    private void idle(CreatureRenderState state) {
        for (int i = 0; i < TRUNK; i++) {
            trunk.get(i).xRot += Mth.sin(state.ageInTicks * 0.07F + i * 0.8F) * 0.08F;
            trunk.get(i).zRot += Mth.sin(state.ageInTicks * 0.05F + i * 0.6F) * 0.06F;
        }
        lash.xRot += Mth.sin(state.ageInTicks * 0.2F) * 0.15F;
        driver.zRot += Mth.sin(state.ageInTicks * 0.1F) * 0.05F;
        tongue.yRot += Mth.sin(state.ageInTicks * 0.3F) * 0.2F;
        lid.xRot += (1 - state.closed) * Mth.sin(state.ageInTicks * 0.22F) * 0.08F;
    }

    private void butchers(CreatureRenderState state) {
        float throwing = state.windup(AbilityKind.COLD_BOOMERANG);
        rightArm.xRot -= throwing * 2.2F;
        body.yRot += throwing * 0.4F;
        boolean empty = state.striking(AbilityKind.COLD_BOOMERANG);
        cleaver.visible = !empty;
        rightArm.xRot -= empty ? 1.1F : 0;
        float carving = acting(state, AbilityKind.COLD_CARVE);
        float slash = state.striking(AbilityKind.COLD_CARVE) ? Mth.sin(state.ageInTicks * 0.65F) : 0;
        rightArm.xRot -= carving * 1.1F - slash * 0.5F;
        leftArm.xRot -= carving * 1.1F + slash * 0.5F;
        rightArm.zRot += carving * 0.8F;
        leftArm.zRot -= carving * 0.8F;
        float salting = state.windup(AbilityKind.COLD_PRESERVE);
        rightArm.xRot -= salting * 1.3F;
        leftArm.xRot -= salting * (1 + Mth.sin(state.ageInTicks * 0.8F) * 0.4F);
    }

    private void parcels(CreatureRenderState state) {
        lid.xRot += state.closed * SHUT;
        boolean open = state.closed < 0.5F;
        glare.visible = open;
        lowerTeeth.visible = open;
        tongue.visible = open;
        legs.forEach(leg -> leg.visible = open);
        float twitch = state.closed * Math.max(0, Mth.sin(state.ageInTicks * 0.06F) - 0.96F) * 5;
        lid.xRot -= twitch;
        body.y += state.closed * 4;
        float snapping = state.windup(AbilityKind.POUNCE);
        lid.xRot -= snapping * 0.5F;
        float fragile = acting(state, AbilityKind.COLD_FRAGILE);
        float shiver = Mth.sin(state.ageInTicks * 2.8F);
        body.zRot += fragile * shiver * 0.06F;
        label.xScale = 1 + fragile * 0.35F;
        label.yScale = label.xScale;
        label.z -= fragile;
        rightArm.xRot -= fragile * 0.6F;
        leftArm.xRot -= fragile * 0.6F;
        float posting = state.windup(AbilityKind.COLD_DELIVERY);
        rightArm.xRot -= posting * 0.9F;
        leftArm.xRot += posting * 1.2F;
        leftArm.xRot -= state.striking(AbilityKind.COLD_DELIVERY) ? 1.6F : 0;
    }

    private void team(CreatureRenderState state) {
        float heaving = state.windup(AbilityKind.COLD_SNOWBALL);
        snowball.visible = heaving > 0;
        snowball.xScale = 0.4F + heaving * 0.8F;
        snowball.yScale = snowball.xScale;
        snowball.zScale = snowball.xScale;
        rightArm.xRot -= heaving * 0.7F;
        leftArm.xRot -= heaving * 0.7F;
        float driving = state.windup(AbilityKind.COLD_MUSH);
        rightArm.xRot -= driving * 2.4F;
        lash.xRot -= driving * 1.2F;
        float cracked = state.striking(AbilityKind.COLD_MUSH) ? 1 : 0;
        rightArm.xRot -= cracked * 0.9F;
        whip.xRot += cracked * 0.5F;
    }

    private void bosses(CreatureRenderState state) {
        float chopping = acting(state, AbilityKind.COLD_CHOPPING_BOARD);
        float beat = state.striking(AbilityKind.COLD_CHOPPING_BOARD) ? Math.abs(Mth.sin(state.ageInTicks * Mth.PI / 26)) : 1;
        rightArm.xRot -= chopping * beat * 2.3F;
        body.xRot -= chopping * beat * 0.12F;
        float stamping = acting(state, AbilityKind.COLD_MISDELIVERY);
        rightArm.xRot -= stamping * (2.3F + Mth.sin(state.ageInTicks * 0.45F) * 0.25F);
        leftArm.xRot -= stamping * 2.1F;
        lid.xRot -= stamping * (0.25F + Mth.sin(state.ageInTicks * 0.9F) * 0.1F);
        float trumpeting = acting(state, AbilityKind.COLD_AVALANCHE);
        head.xRot -= trumpeting * 0.45F;
        for (ModelPart segment : trunk) {
            segment.xRot -= trumpeting * 0.6F;
        }
        float rearing = state.windup(AbilityKind.COLD_AVALANCHE);
        legs.get(0).xRot -= rearing * 0.9F;
        legs.get(1).xRot -= rearing * 0.9F;
    }
}
