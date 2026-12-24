package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class GardenPoses {
    private static final float SPIT_FROM = 0.85F;

    private record Trap(ModelPart head, ModelPart jaw, float beat) {}

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart lid;
    private final ModelPart belly;
    private final ModelPart abdomen;
    private final List<Trap> sideTraps;
    private final List<ModelPart> legs;
    private final boolean carnivorous;

    GardenPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        neck = parts.apply("neck");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        lid = parts.apply("lid");
        belly = parts.apply("belly");
        abdomen = parts.apply("abdomen");
        sideTraps = List.of(new Trap(parts.apply("right_head"), parts.apply("right_head_jaw"), 0),
                new Trap(parts.apply("left_head"), parts.apply("left_head_jaw"), 2));
        legs = Stream.of("right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg").map(parts).toList();
        carnivorous = !sideTraps.getFirst().jaw().isEmpty();
    }

    void pose(CreatureRenderState state) {
        sway(state);
        clamp(state);
        swallow(state);
        tend(state);
        shelter(state);
        latch(state);
        shear(state);
        grow(state);
        breathe(state);
        cover(state);
    }

    private static float strikes(CreatureRenderState state, AbilityKind kind) {
        return state.striking(kind) ? 1 - state.actProgress : 0;
    }

    private void sway(CreatureRenderState state) {
        lid.xRot += Mth.sin(state.ageInTicks * 0.1F) * 0.06F;
        for (Trap trap : sideTraps) {
            float beat = state.ageInTicks * 0.12F + trap.beat();
            trap.head().yRot += Mth.sin(beat) * 0.25F;
            trap.head().xRot += Mth.cos(beat * 0.8F) * 0.12F;
            trap.jaw().xRot += Math.max(0, Mth.sin(beat * 1.7F)) * 0.3F;
        }
    }

    private void clamp(CreatureRenderState state) {
        float gape = state.windup(AbilityKind.HOTHOUSE_CLAMP);
        neck.xRot -= gape * 0.5F;
        head.xRot -= gape * 0.35F;
        jaw.xRot += gape * 0.75F;
        body.z += gape * 2;
        if (state.striking(AbilityKind.HOTHOUSE_CLAMP)) {
            float tug = Mth.sin(state.ageInTicks * 1.4F) * 0.08F;
            neck.xRot += 0.75F;
            head.xRot += 0.2F + tug;
            head.zRot += tug * 2;
            jaw.xRot -= 0.38F;
            body.z -= 2;
        }
        float nipping = Mth.sin(Mth.sqrt(state.swing) * Mth.PI);
        jaw.xRot += state.swing < 0.4F ? nipping * 0.4F : -nipping * 0.35F;
    }

    private void swallow(CreatureRenderState state) {
        float opening = state.windup(AbilityKind.HOTHOUSE_SWALLOW);
        lid.xRot -= opening * 0.9F;
        body.xRot += opening * 0.28F;
        rightArm.xRot -= opening * 1.3F;
        leftArm.xRot -= opening * 1.3F;
        if (state.striking(AbilityKind.HOTHOUSE_SWALLOW)) {
            lid.xRot += 0.6F + Math.max(0, Mth.sin(state.ageInTicks * 0.9F)) * -0.25F;
            body.zRot += Mth.sin(state.ageInTicks * 0.6F) * 0.08F;
            float gulp = 1 + Math.max(0, Mth.sin(state.ageInTicks * 0.45F)) * 0.07F;
            body.xScale = gulp;
            body.zScale = gulp;
            rightArm.zRot += 0.35F;
            leftArm.zRot -= 0.35F;
        }
    }

    private void tend(CreatureRenderState state) {
        float tilt = state.windup(AbilityKind.HOTHOUSE_NECTAR);
        rightArm.xRot -= tilt * 1.1F;
        rightArm.zRot -= tilt * 0.35F;
        body.xRot += tilt * 0.15F;
        float aiming = Math.max(state.windup(AbilityKind.HOTHOUSE_SCENT), strikes(state, AbilityKind.HOTHOUSE_SCENT));
        rightArm.xRot -= aiming * 0.95F;
        body.yRot += aiming * 0.3F;
        head.xRot += aiming * 0.12F;
        float spinning = Math.max(state.windup(AbilityKind.HOTHOUSE_THREAD), state.striking(AbilityKind.HOTHOUSE_THREAD) ? 1 : 0);
        rightArm.xRot -= spinning * 0.5F;
        leftArm.xRot -= spinning * (0.5F + Mth.sin(state.ageInTicks * 0.7F) * 0.25F);
        leftArm.yRot += spinning * Mth.cos(state.ageInTicks * 0.7F) * 0.3F;
        head.zRot += spinning * Mth.sin(state.ageInTicks * 0.2F) * 0.12F;
    }

    private void shelter(CreatureRenderState state) {
        float ducking = Math.max(state.windup(AbilityKind.HOTHOUSE_SHELTER), state.striking(AbilityKind.HOTHOUSE_SHELTER) ? 1 : 0);
        body.y += ducking * 5;
        body.xRot += ducking * 0.25F;
        head.xRot += ducking * 0.95F;
        head.z -= ducking * 6;
        rightArm.xRot -= ducking * 0.9F;
        leftArm.xRot -= ducking * 0.9F;
        rightArm.yRot -= ducking * 0.4F;
        leftArm.yRot += ducking * 0.4F;
    }

    private void latch(CreatureRenderState state) {
        float crouch = state.windup(AbilityKind.HOTHOUSE_LATCH);
        body.y += crouch * 2;
        body.xRot -= crouch * 0.25F;
        if (state.striking(AbilityKind.HOTHOUSE_LATCH)) {
            body.xRot -= 0.9F;
            head.xRot += 0.5F + Math.max(0, Mth.sin(state.ageInTicks * 0.7F)) * 0.35F;
        }
    }

    private void shear(CreatureRenderState state) {
        float spread = state.windup(AbilityKind.HOTHOUSE_SHEAR);
        rightArm.yRot += spread * 1.25F;
        leftArm.yRot -= spread * 1.25F;
        rightArm.xRot -= spread * 0.45F;
        leftArm.xRot -= spread * 0.45F;
        body.xRot -= spread * 0.12F;
        abdomen.xRot += spread * 0.3F;
        float snip = state.striking(AbilityKind.HOTHOUSE_SHEAR) ? 1 : 0;
        rightArm.yRot -= snip * 0.4F;
        leftArm.yRot += snip * 0.4F;
        rightArm.xRot -= snip * 0.4F;
        leftArm.xRot -= snip * 0.4F;
        body.xRot += snip * 0.25F;
    }

    private void grow(CreatureRenderState state) {
        float straining = state.windup(AbilityKind.HOTHOUSE_RUNNERS);
        float rooted = state.striking(AbilityKind.HOTHOUSE_RUNNERS) ? 1 : 0;
        float shake = Mth.sin(state.ageInTicks * 1.8F) * 0.04F;
        body.y += straining * 4 + rooted * 5;
        body.zRot += (straining + rooted) * shake;
        neck.xRot += straining * 0.2F - rooted * 0.25F;
        head.xRot -= straining * 0.3F + rooted * 0.4F;
        jaw.xRot += (straining + rooted) * 0.45F;
        for (ModelPart leg : legs) {
            leg.zRot += (straining + rooted) * (carnivorous ? 0.35F : 0) * Math.signum(leg.x);
        }
        for (Trap trap : sideTraps) {
            trap.head().xRot -= (straining + rooted) * 0.5F;
            trap.jaw().xRot += (straining + rooted) * 0.5F;
        }
    }

    private void breathe(CreatureRenderState state) {
        float out = state.windup(AbilityKind.HOTHOUSE_INHALE);
        float in = state.striking(AbilityKind.HOTHOUSE_INHALE) ? state.actProgress : 0;
        float blown = in > SPIT_FROM ? (in - SPIT_FROM) / (1 - SPIT_FROM) : 0;
        float swell = 1 + 0.015F * Mth.sin(state.ageInTicks * 0.12F) - out * 0.12F + in * 0.32F - blown * 0.35F;
        belly.xScale = swell;
        belly.zScale = swell;
        belly.yScale = 1 + in * 0.08F;
        head.xRot -= out * 0.1F + in * 0.35F - blown * 0.7F;
        rightArm.zRot += (out * 0.4F + in * 0.7F) - blown * 0.5F;
        leftArm.zRot -= (out * 0.4F + in * 0.7F) - blown * 0.5F;
    }

    private void cover(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.HOTHOUSE_BELL_JAR);
        float slammed = strikes(state, AbilityKind.HOTHOUSE_BELL_JAR);
        leftArm.xRot -= raised * 1.9F - slammed * 0.4F;
        rightArm.zRot += raised * 0.35F;
        head.xRot -= raised * 0.15F;
        body.xRot += slammed * 0.35F - raised * 0.12F;
    }
}
