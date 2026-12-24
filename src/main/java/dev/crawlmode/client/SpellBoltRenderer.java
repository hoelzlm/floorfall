package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

final class SpellBoltRenderer<T extends Entity> extends EntityRenderer<T, EntityRenderState> {
    private final Identifier texture;
    private final double half;
    private final float spin;

    SpellBoltRenderer(EntityRendererProvider.Context context, String texture, double half, float spin) {
        super(context);
        this.texture = SpellZoneRenderer.texture(texture);
        this.half = half;
        this.spin = spin;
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
        poses.rotate(Axis.ZP.rotationDegrees(state.ageInTicks * spin));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(texture),
                (pose, buffer) -> new Mesh(pose, buffer).upright(-1, half, -half, half, 0, 0, 1, 1));
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
