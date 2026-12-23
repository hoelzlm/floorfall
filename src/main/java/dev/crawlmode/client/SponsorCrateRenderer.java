package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.audience.SponsorCrate;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

final class SponsorCrateRenderer extends EntityRenderer<SponsorCrate, SponsorCrateRenderer.State> {
    private static final String BASE = "sponsor_crate";
    private static final String TRIM = "sponsor_crate_trim";
    private static final int BRIGHT = 15;
    private static final int OPAQUE = 0xFF000000;
    private static final int BEAM_HEIGHT = 24;
    private static final float BEAM_RADIUS = 0.1F;
    private static final float BEAM_GLOW = 0.16F;
    private static final float MODEL_HEIGHT = 1.501F;

    static final class State extends EntityRenderState {
        boolean falling;
        private int colour;
    }

    private final SponsorCrateModel base;
    private final SponsorCrateModel trim;

    SponsorCrateRenderer(EntityRendererProvider.Context context) {
        super(context);
        base = new SponsorCrateModel(context.bakeLayer(layer(BASE)));
        trim = new SponsorCrateModel(context.bakeLayer(layer(TRIM)));
        shadowRadius = 0.6F;
    }

    static Map<ModelLayerLocation, String> shapes() {
        return Map.of(layer(BASE), BASE, layer(TRIM), TRIM);
    }

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, id), "main");
    }

    private static Identifier texture(String id) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/" + id + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SponsorCrate crate, State state, float partialTicks) {
        super.extractRenderState(crate, state, partialTicks);
        state.falling = !crate.hasLanded();
        state.colour = OPAQUE | crate.colour();
    }

    @Override
    protected int getBlockLightLevel(SponsorCrate crate, BlockPos pos) {
        return BRIGHT;
    }

    @Override
    protected boolean affectedByCulling(SponsorCrate crate) {
        return false;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -MODEL_HEIGHT, 0);
        collector.submitModel(base, state, poseStack, texture(BASE), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        collector.submitModel(trim, state, poseStack, RenderTypes.entityCutout(texture(TRIM)), state.lightCoords,
                OverlayTexture.NO_OVERLAY, state.colour, null, state.outlineColor);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(-0.5, 0, -0.5);
        BeaconRenderer.submitBeaconBeam(poseStack, collector, BeaconRenderer.BEAM_LOCATION, 1, state.ageInTicks, 1, BEAM_HEIGHT,
                state.colour, BEAM_RADIUS, BEAM_GLOW);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
