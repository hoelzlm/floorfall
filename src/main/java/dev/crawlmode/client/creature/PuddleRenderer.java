package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.AbilityPuddle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public final class PuddleRenderer extends EntityRenderer<AbilityPuddle, PuddleRenderer.State> {
    private static final float SPREADS_IN = 6;
    private static final float DRIES_IN = 20;
    private static final float ABOVE_GROUND = 0.03F;

    public static final class State extends EntityRenderState {
        private String look = "";
        private float size;
    }

    public PuddleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AbilityPuddle puddle, State state, float partialTicks) {
        super.extractRenderState(puddle, state, partialTicks);
        state.look = puddle.look();
        float age = puddle.tickCount + partialTicks;
        state.size = puddle.radius() * Math.clamp(Math.min(age / SPREADS_IN, (puddle.lasts() - age) / DRIES_IN), 0, 1);
    }

    @Override
    protected AABB getBoundingBoxForCulling(AbilityPuddle puddle, float partialTicks) {
        return puddle.getBoundingBox().inflate(puddle.radius(), 0, puddle.radius());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.look.isEmpty() && state.size > 0) {
            Identifier texture = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/puddle/" + state.look + ".png");
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> {
                corner(buffer, pose, state, 0, 0);
                corner(buffer, pose, state, 0, 1);
                corner(buffer, pose, state, 1, 1);
                corner(buffer, pose, state, 1, 0);
            });
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, State state, int x, int z) {
        buffer.addVertex(pose, (x * 2 - 1) * state.size, ABOVE_GROUND, (z * 2 - 1) * state.size).setColor(-1).setUv(x, z)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(0, 1, 0);
    }
}
