package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.AbilityMissile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public final class MissileRenderer extends EntityRenderer<AbilityMissile, MissileRenderer.State> {
    private static final int BRIGHT = 15;
    private static final float SIZE = 0.75F;
    private static final float SPIN = 14;

    public static final class State extends EntityRenderState {
        private String look = "";
    }

    public MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AbilityMissile missile, State state, float partialTicks) {
        super.extractRenderState(missile, state, partialTicks);
        state.look = missile.look();
    }

    @Override
    protected int getBlockLightLevel(AbilityMissile missile, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.look.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0, state.boundingBoxHeight / 2, 0);
            poseStack.scale(SIZE, SIZE, SIZE);
            poseStack.rotate(camera.orientation);
            poseStack.rotateDegrees(Axis.ZP, state.ageInTicks * SPIN);
            Identifier texture = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/missile/" + state.look + ".png");
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> {
                corner(buffer, pose, state.lightCoords, 0, 0);
                corner(buffer, pose, state.lightCoords, 1, 0);
                corner(buffer, pose, state.lightCoords, 1, 1);
                corner(buffer, pose, state.lightCoords, 0, 1);
            });
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, int light, int x, int y) {
        buffer.addVertex(pose, x - 0.5F, y - 0.5F, 0).setColor(-1).setUv(x, 1 - y).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0, 1, 0);
    }
}
