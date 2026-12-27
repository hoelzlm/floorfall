package dev.crawlmode.client.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class CreatureModel extends EntityModel<CreatureRenderState> {
    private static final float STRIDE = 0.6662F;
    private static final float FAST_STRIDE = 1.6F;
    private static final float LEG_REACH = 1.0F;
    private static final float SHORT_LEG_REACH = 0.45F;
    private static final float ARM_REACH = 0.7F;

    private record Leg(ModelPart part, int phase) {}

    protected final Function<String, ModelPart> parts;
    private final List<Leg> legs;
    private final boolean scuttles;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart key;
    private final ModelPart wheel;
    private final ModelPart orbit;
    private final boolean hasArms;
    private final RuinPoses ruinPoses;
    private final ArcadePoses arcadePoses;
    private final BossPoses bossPoses;
    private final GardenPoses gardenPoses;
    private final RailPoses railPoses;
    private final FinalePoses finalePoses;
    private final BacklotPoses backlotPoses;
    private final ColdPoses coldPoses;
    private final MarblePoses marblePoses;
    private final WorksPoses worksPoses;
    private final VillagePoses villagePoses;
    private final NightPoses nightPoses;
    private final HeapPoses heapPoses;
    private final ParlourPoses parlourPoses;
    private final FrostPoses frostPoses;
    private final SoundstagePoses soundstagePoses;

    public CreatureModel(ModelPart root, CreatureShape shape) {
        super(root);
        parts = partsOrNothing(root.createPartLookup());
        scuttles = shape.partNames().stream().anyMatch(name -> name.endsWith("_mid_leg"));
        legs = shape.partNames().stream().filter(name -> name.endsWith("_leg"))
                .map(name -> new Leg(parts.apply(name), phase(name, scuttles))).toList();
        hasArms = shape.partNames().contains("right_arm") && !scuttles;
        body = parts.apply("body");
        neck = parts.apply("neck");
        head = parts.apply("head");
        jaw = parts.apply("jaw");
        rightArm = parts.apply("right_arm");
        leftArm = parts.apply("left_arm");
        rightEar = parts.apply("right_ear");
        leftEar = parts.apply("left_ear");
        tail = parts.apply("tail");
        key = parts.apply("key");
        wheel = parts.apply("wheel");
        orbit = parts.apply("orbit");
        ruinPoses = new RuinPoses(parts);
        arcadePoses = new ArcadePoses(parts);
        bossPoses = new BossPoses(parts);
        gardenPoses = new GardenPoses(parts);
        railPoses = new RailPoses(parts);
        finalePoses = new FinalePoses(parts);
        backlotPoses = new BacklotPoses(parts);
        coldPoses = new ColdPoses(parts);
        marblePoses = new MarblePoses(parts);
        worksPoses = new WorksPoses(parts);
        villagePoses = new VillagePoses(parts);
        nightPoses = new NightPoses(parts);
        heapPoses = new HeapPoses(parts);
        parlourPoses = new ParlourPoses(parts);
        frostPoses = new FrostPoses(parts);
        soundstagePoses = new SoundstagePoses(parts);
    }

    private static Function<String, ModelPart> partsOrNothing(Function<String, ModelPart> lookup) {
        return name -> {
            ModelPart part = lookup.apply(name);
            return part == null ? new ModelPart(List.of(), Map.of()) : part;
        };
    }

    private static int phase(String leg, boolean scuttles) {
        int side = leg.startsWith("right") ? 1 : -1;
        boolean opposite = scuttles ? leg.endsWith("_mid_leg") : leg.endsWith("_front_leg");
        return opposite ? -side : side;
    }

    @Override
    public void setupAnim(CreatureRenderState state) {
        super.setupAnim(state);
        look(state);
        walk(state);
        idle(state);
        strike(state);
        act(state);
        ruinPoses.pose(state);
        gardenPoses.pose(state);
        arcadePoses.pose(state);
        bossPoses.pose(state);
        railPoses.pose(state);
        finalePoses.pose(state);
        backlotPoses.pose(state);
        coldPoses.pose(state);
        marblePoses.pose(state);
        worksPoses.pose(state);
        villagePoses.pose(state);
        nightPoses.pose(state);
        heapPoses.pose(state);
        parlourPoses.pose(state);
        frostPoses.pose(state);
        soundstagePoses.pose(state);
    }

    protected void look(CreatureRenderState state) {
        float yaw = state.yRot * Mth.DEG_TO_RAD;
        float pitch = state.xRot * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.4F;
        head.yRot += yaw * 0.6F;
        head.xRot += pitch;
    }

    protected void walk(CreatureRenderState state) {
        float pace = state.walkAnimationPos * (scuttles ? FAST_STRIDE : STRIDE);
        float effort = Math.min(1, state.walkAnimationSpeed);
        float reach = scuttles ? SHORT_LEG_REACH : LEG_REACH;
        for (Leg leg : legs) {
            leg.part().xRot += Mth.cos(pace) * reach * effort * leg.phase();
            if (scuttles) {
                leg.part().zRot += Math.max(0, Mth.sin(pace) * leg.phase()) * 0.3F * effort * Math.signum(leg.part().x);
            }
        }
        if (hasArms) {
            rightArm.xRot -= Mth.cos(pace) * ARM_REACH * effort;
            leftArm.xRot += Mth.cos(pace) * ARM_REACH * effort;
        }
        body.y -= Math.abs(Mth.sin(pace)) * 0.7F * effort;
        body.zRot += Mth.cos(pace) * 0.06F * effort;
        wheel.xRot += state.walkAnimationPos * 0.9F;
        tail.zRot += Mth.cos(pace) * 0.4F * effort;
    }

    protected void idle(CreatureRenderState state) {
        float breath = Mth.sin(state.ageInTicks * 0.09F);
        rightArm.zRot += 0.03F + breath * 0.03F;
        leftArm.zRot -= 0.03F + breath * 0.03F;
        head.y += breath * 0.15F;
        float twitch = Math.max(0, Mth.sin(state.ageInTicks * 0.13F) - 0.85F) * 3;
        rightEar.zRot += twitch * Mth.sin(state.ageInTicks * 1.5F);
        leftEar.zRot -= twitch * Mth.sin(state.ageInTicks * 1.5F);
        key.yRot += state.ageInTicks * 0.12F;
        orbit.yRot += state.ageInTicks * 0.15F;
        tail.yRot += breath * 0.2F;
    }

    protected void strike(CreatureRenderState state) {
        if (state.swing <= 0) {
            return;
        }
        float reach = Mth.sin(Mth.sqrt(state.swing) * Mth.PI);
        if (hasArms) {
            float chop = state.swing < 0.4F ? -2.4F * state.swing / 0.4F : Mth.lerp((state.swing - 0.4F) / 0.6F, -2.4F, 0.2F);
            rightArm.xRot += chop;
            rightArm.yRot -= reach * 0.3F;
            body.yRot += reach * 0.35F;
            body.xRot += reach * 0.15F;
        } else {
            body.z -= reach * 3;
            neck.xRot += reach * 0.7F;
            head.xRot += reach * 0.4F;
            rightArm.yRot -= reach * 0.6F;
            leftArm.yRot += reach * 0.6F;
        }
    }

    protected void act(CreatureRenderState state) {
        float tremble = Mth.sin(state.ageInTicks * 2.6F) * 0.05F;
        float throwing = state.windup(AbilityKind.LOB, AbilityKind.PUDDLE);
        rightArm.xRot -= throwing * 2.7F;
        body.yRot += throwing * 0.35F;
        float aiming = Math.max(state.windup(AbilityKind.SHOOT, AbilityKind.JET, AbilityKind.SWARM), state.striking(AbilityKind.JET) ? 1 : 0);
        if (hasArms) {
            rightArm.xRot = Mth.lerp(aiming, rightArm.xRot, -1.5F + tremble);
        } else {
            neck.xRot -= aiming * 0.6F;
            head.xRot -= aiming * 0.35F;
        }
        jaw.xRot += aiming * 0.5F;
        float bracing = state.windup(AbilityKind.CHARGE);
        float charging = state.striking(AbilityKind.CHARGE) ? 1 : 0;
        body.xRot += bracing * -0.2F + charging * 0.55F;
        head.xRot += bracing * 0.5F + charging * 0.2F;
        rightArm.xRot += bracing * 0.8F + charging * 0.9F;
        leftArm.xRot += bracing * 0.8F + charging * 0.9F;
        if (!legs.isEmpty()) {
            legs.get(0).part().xRot += bracing * Mth.sin(state.ageInTicks * 0.9F) * 0.6F;
        }
        float heaving = state.windup(AbilityKind.SLAM);
        rightArm.xRot -= heaving * 2.8F;
        leftArm.xRot -= heaving * 2.8F;
        body.xRot -= heaving * 0.2F;
        float casting = state.windup(AbilityKind.HEAL, AbilityKind.RALLY, AbilityKind.BROOD);
        rightArm.xRot -= casting * (1.6F + tremble * 3);
        leftArm.xRot -= casting * (2.2F - tremble * 3);
        head.xRot -= casting * 0.3F;
        float crouching = state.windup(AbilityKind.LEAP);
        float leaping = state.striking(AbilityKind.LEAP) ? 1 : 0;
        body.y += crouching * 3;
        body.xRot += crouching * 0.25F - leaping * 0.3F;
        rightArm.xRot -= crouching * 0.9F - leaping * 0.8F;
        leftArm.xRot -= crouching * 0.9F - leaping * 0.8F;
        float overheating = state.windup(AbilityKind.DETONATE);
        body.zRot += overheating * Mth.sin(state.ageInTicks * 3.1F) * 0.12F;
        key.yRot += overheating * state.ageInTicks * 1.2F;
    }
}
