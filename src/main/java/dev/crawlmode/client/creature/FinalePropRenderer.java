package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.FinaleProp;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public final class FinalePropRenderer extends EntityRenderer<FinaleProp, FinalePropRenderer.State> {
    private static final int BRIGHT = 15;
    private static final float SPIN = 40;
    private static final float LYING = 90;
    private static final float THICKNESS = 0.04F;
    private static final int LAYERS = 3;

    public static final class State extends EntityRenderState {
        private String look = "";
        private float size;
        private boolean flat;
    }

    public FinalePropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FinaleProp prop, State state, float partialTicks) {
        super.extractRenderState(prop, state, partialTicks);
        state.look = prop.look();
        state.size = prop.size();
        state.flat = prop.isFlat();
    }

    @Override
    protected int getBlockLightLevel(FinaleProp prop, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.look.isEmpty()) {
            Identifier texture = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/finale/" + state.look + ".png");
            poseStack.pushPose();
            poseStack.translate(0, state.boundingBoxHeight / 2, 0);
            poseStack.scale(state.size, state.size, state.size);
            if (state.flat) {
                poseStack.rotateDegrees(Axis.YP, state.ageInTicks * SPIN);
                poseStack.rotateDegrees(Axis.XP, LYING);
            } else {
                poseStack.rotate(camera.orientation);
            }
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> {
                for (int layer = 0; layer < (state.flat ? LAYERS : 1); layer++) {
                    float depth = layer * THICKNESS;
                    corner(buffer, pose, state, 0, 0, depth);
                    corner(buffer, pose, state, 1, 0, depth);
                    corner(buffer, pose, state, 1, 1, depth);
                    corner(buffer, pose, state, 0, 1, depth);
                }
            });
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, State state, int x, int y, float depth) {
        buffer.addVertex(pose, x - 0.5F, y - 0.5F, depth).setColor(-1).setUv(x, 1 - y).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(state.lightCoords).setNormal(0, 1, 0);
    }
}
