package dev.crawlmode.client.creature;

import dev.crawlmode.creature.SendOff;
import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class BossPoses {
    private static final float ROARS_AFTER = 8;
    private static final float DOOR_SWING = 2.1F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart greatJaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightDoor;
    private final ModelPart leftDoor;
    private final ModelPart heart;
    private final ModelPart rightGear;
    private final ModelPart leftGear;
    private final ModelPart key;
    private final ModelPart abdomen;
    private final ModelPart halo;
    private final ModelPart bell;
    private final ModelPart egg;
    private final ModelPart riderHead;
    private final List<ModelPart> frontLegs;

    BossPoses(Function<String, ModelPart> parts) {
        body = parts.apply("body");
        neck = parts.apply("neck");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        greatJaw = parts.apply("great_jaw");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightDoor = parts.apply("right_door");
        leftDoor = parts.apply("left_door");
        heart = parts.apply("heart");
        rightGear = parts.apply("right_gear");
        leftGear = parts.apply("left_gear");
        key = parts.apply("key");
        abdomen = parts.apply("abdomen");
        halo = parts.apply("halo");
        bell = parts.apply("bell");
        egg = parts.apply("egg");
        riderHead = parts.apply("rider_head");
        frontLegs = Stream.of("right_front_leg", "left_front_leg").map(parts).toList();
    }

    void pose(CreatureRenderState state) {
        ornaments(state);
        hatching(state);
        if (!state.boss) {
            return;
        }
        switch (state.look.mood()) {
            case ENTERING, CHANGING -> roar(state);
            case STAGGERED -> reel(state);
            case CALM, FIGHTING -> {}
        }
        topple(state);
        overload(state);
        rampage(state);
        call(state);
        impale(state);
        shellGame(state);
        rockfall(state);
        lastLight(state);
        if (state.collapse > 0) {
            fall(state);
        }
    }

    private void ornaments(CreatureRenderState state) {
        rightGear.xRot += state.ageInTicks * 0.05F;
        leftGear.xRot -= state.ageInTicks * 0.05F;
        halo.zRot += state.ageInTicks * 0.02F;
        bell.zRot += Mth.sin(state.walkAnimationPos * 0.6F) * 0.4F * Math.min(1, state.walkAnimationSpeed)
                + Mth.sin(state.ageInTicks * 0.07F) * 0.06F;
    }

    private void hatching(CreatureRenderState state) {
        float struggle = state.windup(AbilityKind.HATCH);
        egg.zRot += struggle * Mth.sin(state.ageInTicks * 1.3F) * 0.2F;
        egg.xRot += struggle * Mth.cos(state.ageInTicks * 1.1F) * 0.14F;
        float swell = 1 + 0.02F * Mth.sin(state.ageInTicks * 0.2F) + struggle * 0.12F;
        egg.xScale = swell;
        egg.zScale = swell;
    }

    private void roar(CreatureRenderState state) {
        float up = Mth.clamp(state.moodTicks / ROARS_AFTER, 0, 1);
        float shake = Mth.sin(state.ageInTicks * 2.4F) * 0.05F * up;
        body.xRot -= up * 0.12F;
        body.zRot += shake * 0.5F;
        neck.xRot -= up * 0.2F;
        head.xRot -= up * 0.4F - shake;
        jaw.xRot += up * 0.55F;
        greatJaw.xRot += up * 0.5F;
        rightArm.xRot -= up * 0.9F;
        leftArm.xRot -= up * 0.9F;
        rightArm.zRot += up * 0.7F + shake;
        leftArm.zRot -= up * 0.7F - shake;
    }

    private void reel(CreatureRenderState state) {
        float down = Mth.clamp(state.moodTicks / ROARS_AFTER, 0, 1);
        float sway = Mth.sin(state.ageInTicks * 0.22F) * 0.12F;
        body.xRot += down * 0.3F;
        body.zRot += down * sway;
        body.y += down * 3;
        head.xRot += down * 0.45F;
        head.zRot += down * sway * 2;
        rightArm.xRot += down * 0.35F;
        leftArm.xRot += down * 0.35F;
        openDoors(down);
    }

    private void openDoors(float share) {
        rightDoor.yRot += share * DOOR_SWING;
        leftDoor.yRot -= share * DOOR_SWING;
    }

    private void topple(CreatureRenderState state) {
        float raised = state.windup(AbilityKind.TOPPLE);
        rightArm.xRot -= raised * 2.4F;
        body.xRot -= raised * 0.22F;
        body.yRot -= raised * 0.15F;
        leftArm.xRot -= raised * 0.8F;
        if (state.striking(AbilityKind.TOPPLE)) {
            rightArm.xRot -= Mth.lerp(state.actProgress, 2.2F, 0.9F);
            body.xRot += 0.35F;
        }
    }

    private void overload(CreatureRenderState state) {
        float charge = state.windup(AbilityKind.OVERLOAD);
        float burst = state.striking(AbilityKind.OVERLOAD) ? 1 : 0;
        openDoors(Math.max(Math.min(1, charge * 2.5F), burst));
        float shudder = charge * charge * Mth.sin(state.ageInTicks * 2.9F);
        body.zRot += shudder * 0.05F;
        body.xRot -= charge * 0.14F;
        rightArm.zRot += charge * 0.9F + shudder * 0.1F;
        leftArm.zRot -= charge * 0.9F - shudder * 0.1F;
        key.yRot += charge * state.ageInTicks;
        float beat = 1 + charge * (0.25F + 0.2F * Mth.sin(state.ageInTicks * 1.4F));
        heart.xScale = beat;
        heart.yScale = beat;
    }

    private void rampage(CreatureRenderState state) {
        float bracing = state.windup(AbilityKind.RAMPAGE);
        float running = state.striking(AbilityKind.RAMPAGE) ? 1 : 0;
        body.xRot += bracing * 0.35F + running * 0.65F;
        neck.xRot += bracing * 0.35F + running * 0.45F;
        head.xRot += bracing * 0.1F - running * 0.2F;
        rightArm.xRot += bracing * 1.0F + running * 1.2F;
        leftArm.xRot += bracing * 1.0F + running * 1.2F;
        body.zRot += bracing * Mth.sin(state.ageInTicks * 0.9F) * 0.06F;
    }

    private void call(CreatureRenderState state) {
        float laying = state.windup(AbilityKind.CLUTCH);
        float pump = laying * Mth.sin(state.ageInTicks * 0.9F);
        abdomen.xScale = 1 + pump * 0.07F;
        abdomen.yScale = 1 + pump * 0.07F;
        abdomen.xRot -= laying * 0.12F;
        head.xRot += laying * 0.25F;
        float howling = state.windup(AbilityKind.HOWL);
        neck.xRot -= howling * 0.55F;
        head.xRot -= howling * 0.35F;
        greatJaw.xRot += howling * 0.6F;
        rightArm.xRot -= howling * 1.0F;
        rightArm.zRot -= howling * 0.5F;
        riderHead.xRot -= howling * 0.35F;
    }

    private void impale(CreatureRenderState state) {
        float aiming = state.windup(AbilityKind.IMPALE);
        float falling = state.striking(AbilityKind.IMPALE) ? 1 : 0;
        body.xRot -= aiming * 0.35F + falling * 0.25F;
        abdomen.xRot -= aiming * 0.5F + falling * 0.55F;
        head.xRot += aiming * 0.6F + falling * 0.5F;
        rightArm.zRot += aiming * 0.8F;
        leftArm.zRot -= aiming * 0.8F;
    }

    private void shellGame(CreatureRenderState state) {
        float folding = state.windup(AbilityKind.DECOYS);
        rightArm.yRot -= folding * 0.8F;
        leftArm.yRot += folding * 0.8F;
        head.xRot += folding * 0.3F;
        body.xRot += folding * 0.15F;
        if (state.striking(AbilityKind.DECOYS) || state.look.decoy()) {
            rightArm.xRot -= 1.5F + Mth.sin(state.ageInTicks * 0.3F) * 0.1F;
        }
    }

    private void rockfall(CreatureRenderState state) {
        float rearing = state.windup(AbilityKind.ROCKFALL);
        float stamp = state.striking(AbilityKind.ROCKFALL) ? 1 - state.actProgress : 0;
        body.xRot -= rearing * 0.32F - stamp * 0.12F;
        body.y -= rearing * 5;
        head.xRot -= rearing * 0.2F;
        jaw.xRot += rearing * 0.5F;
        bell.zRot += rearing * Mth.sin(state.ageInTicks * 0.9F) * 0.7F;
        for (int i = 0; i < frontLegs.size(); i++) {
            ModelPart leg = frontLegs.get(i);
            leg.y -= rearing * 9;
            leg.xRot -= rearing * (0.7F + Mth.sin(state.ageInTicks * 0.6F + i * 2) * 0.35F);
        }
    }

    private void lastLight(CreatureRenderState state) {
        float rising = state.windup(AbilityKind.LAST_LIGHT);
        rightArm.zRot += rising * 1.4F;
        leftArm.zRot -= rising * 1.4F;
        rightArm.xRot -= rising * 0.5F;
        leftArm.xRot -= rising * 0.5F;
        head.xRot -= rising * 0.35F;
        body.y -= rising * 7;
        halo.zRot += rising * state.ageInTicks * 0.06F;
    }

    private void fall(CreatureRenderState state) {
        float gone = Mth.clamp(state.collapse / SendOff.TICKS, 0, 1);
        body.xRot += gone * 0.45F;
        body.y += gone * 7;
        body.zRot += Mth.sin(state.ageInTicks * 2.2F) * 0.05F;
        head.xRot += gone * 0.6F;
        rightArm.xRot += gone * 0.5F;
        leftArm.xRot += gone * 0.5F;
        openDoors(gone);
    }
}
