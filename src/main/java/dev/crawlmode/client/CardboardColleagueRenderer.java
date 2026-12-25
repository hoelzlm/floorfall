package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.magic.CardboardColleague;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

final class CardboardColleagueRenderer extends EntityRenderer<CardboardColleague, CardboardColleagueRenderer.State> {
    private static final Identifier TEXTURE = SpellZoneRenderer.texture("colleague");
    private static final double HALF_WIDTH = 0.5;
    private static final double HEIGHT = 1.95;
    private static final double THICK = 0.03;
    private static final float HURT = 0xD0;

    static final class State extends EntityRenderState {
        private float yaw;
        private float hurt;
    }

    CardboardColleagueRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.35F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CardboardColleague colleague, State state, float partialTick) {
        super.extractRenderState(colleague, state, partialTick);
        state.yaw = colleague.getYRot(partialTick);
        state.hurt = Math.max(0, colleague.hurtTime - partialTick) / Math.max(1, colleague.hurtDuration);
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = (int) (0xFF - state.hurt * HURT);
        int colour = 0xFF000000 | 0xFF << 16 | light << 8 | light;
        poses.pushPose();
        poses.rotate(Axis.YP.rotationDegrees(-state.yaw));
        poses.rotate(Axis.XP.rotationDegrees((float) (-12 * state.hurt * Math.cos(state.ageInTicks))));
        collector.submitCustomGeometry(poses, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
            Mesh mesh = new Mesh(pose, buffer);
            board(mesh, colour, state.lightCoords, THICK, 0);
            board(mesh, colour, state.lightCoords, -THICK, 0.5F);
        });
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    private static void board(Mesh mesh, int colour, int light, double z, float u) {
        double side = z > 0 ? HALF_WIDTH : -HALF_WIDTH;
        mesh.lit(colour, light, new Mesh.Corner(new Vec3(-side, 0, z), u, 1), new Mesh.Corner(new Vec3(side, 0, z), u + 0.5F, 1),
                new Mesh.Corner(new Vec3(side, HEIGHT, z), u + 0.5F, 0), new Mesh.Corner(new Vec3(-side, HEIGHT, z), u, 0));
    }
}
