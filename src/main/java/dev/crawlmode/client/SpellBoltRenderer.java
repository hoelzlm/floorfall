package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.magic.SpellBolt;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

final class SpellBoltRenderer extends EntityRenderer<SpellBolt, EntityRenderState> {
    private static final Identifier TEXTURE = SpellZoneRenderer.texture("bolt");
    private static final double HALF = 0.42;
    private static final float SPIN = 24;

    SpellBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.translate(0, state.boundingBoxHeight / 2, 0);
        poses.rotate(camera.orientation);
        poses.rotate(Axis.ZP.rotationDegrees(state.ageInTicks * SPIN));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(TEXTURE),
                (pose, buffer) -> new Mesh(pose, buffer).upright(-1, HALF, -HALF, HALF, 0, 0, 1, 1));
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
