package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.ColdProp;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public final class ColdPropRenderer extends EntityRenderer<ColdProp, ColdPropRenderer.State> {
    private static final Identifier CRATE = texture("cold_crate");
    private static final Identifier SNOW = texture("cold_snowball");
    private static final Identifier CLEAVER = texture("cold_cleaver");
    private static final Identifier STATUE = texture("cold_statue");
    private static final float LUMP = 0.78F;
    private static final int LUMPS = 3;
    private static final float BLADE = 0.75F;
    private static final float SPIN = 38;
    private static final float THIN = 0.03F;
    private static final float[][] STATUE_BLOCKS = {{0, 0, 0, 0.55F, 0.35F}, {0, 0.35F, 0, 0.22F, 0.55F}, {0, 0.9F, 0, 0.32F, 0.75F},
            {0, 1.65F, 0, 0.23F, 0.46F}, {-0.46F, 1.25F, 0, 0.13F, 0.42F}, {0.46F, 1.55F, 0, 0.13F, 0.75F}};

    public static final class State extends EntityRenderState {
        private ColdProp.Form form = ColdProp.Form.CRATE;
        private float size;
        private float turn;
        private float rolled;
    }

    public ColdPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ColdProp prop, State state, float partialTicks) {
        super.extractRenderState(prop, state, partialTicks);
        state.form = prop.form();
        state.size = prop.size();
        state.turn = prop.turn();
        state.rolled = prop.rolled(partialTicks);
    }

    @Override
    protected AABB getBoundingBoxForCulling(ColdProp prop, float partialTicks) {
        return prop.getBoundingBox().inflate(prop.size() * 2);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.turn);
        switch (state.form) {
            case CRATE -> draw(poseStack, collector, state, CRATE, new Cuboid(state.size, state.size * 2, 1));
            case SNOWBALL -> roll(state, poseStack, collector);
            case CLEAVER -> {
                poseStack.rotateDegrees(Axis.YP, state.ageInTicks * SPIN);
                draw(poseStack, collector, state, CLEAVER, new Cuboid(BLADE, THIN, 1));
            }
            case STATUE -> statue(state, poseStack, collector);
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static void roll(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        float half = state.size * LUMP;
        poseStack.translate(0, state.size, 0);
        poseStack.rotateDegrees(Axis.XP, (float) Math.toDegrees(state.rolled / Math.max(0.1F, state.size)));
        for (int lump = 0; lump < LUMPS; lump++) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.ZP, 45 * lump);
            poseStack.rotateDegrees(Axis.XP, 45 * (lump % 2));
            poseStack.translate(0, -half, 0);
            draw(poseStack, collector, state, SNOW, new Cuboid(half, half * 2, 1));
            poseStack.popPose();
        }
    }

    private static void statue(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.scale(state.size, state.size, state.size);
        for (float[] block : STATUE_BLOCKS) {
            poseStack.pushPose();
            poseStack.translate(block[0], block[1], block[2]);
            draw(poseStack, collector, state, STATUE, new Cuboid(block[3], block[4], 1));
            poseStack.popPose();
        }
    }

    private static void draw(PoseStack poseStack, SubmitNodeCollector collector, State state, Identifier texture, Cuboid box) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> box.draw(pose, buffer, state.lightCoords));
    }
}
