package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.magic.LanternMoth;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

final class LanternMothRenderer extends EntityRenderer<LanternMoth, EntityRenderState> {
    private static final Identifier TEXTURE = SpellZoneRenderer.texture("moth");
    private static final double WING = 0.34;
    private static final double LENGTH = 0.3;

    LanternMothRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        double flap = 0.25 + 0.75 * Math.sin(state.ageInTicks * 1.1);
        double out = WING * Math.cos(flap);
        double up = WING * Math.sin(flap);
        poses.pushPose();
        poses.translate(0, 0.2, 0);
        poses.rotate(camera.orientation);
        poses.rotate(Axis.XP.rotationDegrees(55));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(TEXTURE), (pose, buffer) -> {
            Mesh mesh = new Mesh(pose, buffer);
            wing(mesh, -out, up, 0);
            wing(mesh, out, up, 1);
        });
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    private static void wing(Mesh mesh, double out, double up, float tipU) {
        mesh.textured(-1, new Mesh.Corner(new Vec3(0, 0, LENGTH), 0.5F, 1), new Mesh.Corner(new Vec3(0, 0, -LENGTH), 0.5F, 0),
                new Mesh.Corner(new Vec3(out, up, -LENGTH), tipU, 0), new Mesh.Corner(new Vec3(out, up, LENGTH), tipU, 1));
    }
}
