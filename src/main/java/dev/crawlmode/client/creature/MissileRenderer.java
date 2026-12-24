package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.AbilityMissile;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class MissileRenderer extends EntityRenderer<AbilityMissile, MissileRenderer.State> {
    private static final int BRIGHT = 15;
    private static final float SIZE = 0.75F;
    private static final float SPIN = 14;
    private static final float ROPE_HOLD = 0.75F;
    private static final float ROPE_WIDTH = 0.04F;
    private static final Identifier ROPE = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/missile/rope.png");

    private static final Identifier THREAD = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/missile/hothouse_thread.png");
    private static final String SPORE = "hothouse_spore";
    private static final Set<String> HEAVY = Set.of("boulder", "cold_cargo");
    private static final float HEAVY_SIZE = 2.2F;

    public static final class State extends EntityRenderState {
        private String look = "";
        private Vec3 rope = Vec3.ZERO;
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
        state.rope = missile.isRoped() && missile.getOwner() instanceof LivingEntity owner
                ? owner.getPosition(partialTicks).add(0, owner.getBbHeight() * ROPE_HOLD, 0).subtract(missile.getPosition(partialTicks))
                : Vec3.ZERO;
    }

    @Override
    protected int getBlockLightLevel(AbilityMissile missile, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.rope.lengthSqr() > 0) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.look.equals(SPORE) ? THREAD : ROPE), (pose, buffer) -> {
                strand(buffer, pose, state, ROPE_WIDTH, 0);
                strand(buffer, pose, state, 0, ROPE_WIDTH);
            });
        }
        if (!state.look.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0, state.boundingBoxHeight / 2, 0);
            float size = HEAVY.contains(state.look) ? HEAVY_SIZE : SIZE;
            poseStack.scale(size, size, size);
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

    private static void strand(VertexConsumer buffer, PoseStack.Pose pose, State state, float aside, float up) {
        Vec3 across = state.rope.cross(new Vec3(0, 1, 0)).normalize().scale(aside).add(0, up, 0);
        float turns = (float) state.rope.length() * 2;
        Vec3 near = new Vec3(0, state.boundingBoxHeight / 2, 0);
        ropeEnd(buffer, pose, state, near.subtract(across), 0, 0);
        ropeEnd(buffer, pose, state, near.add(across), 1, 0);
        ropeEnd(buffer, pose, state, state.rope.add(across), 1, turns);
        ropeEnd(buffer, pose, state, state.rope.subtract(across), 0, turns);
    }

    private static void ropeEnd(VertexConsumer buffer, PoseStack.Pose pose, State state, Vec3 at, float u, float v) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(0, 1, 0);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, int light, int x, int y) {
        buffer.addVertex(pose, x - 0.5F, y - 0.5F, 0).setColor(-1).setUv(x, 1 - y).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(0, 1, 0);
    }
}
