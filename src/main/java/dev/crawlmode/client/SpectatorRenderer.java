package dev.crawlmode.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.finale.Reaction;
import dev.crawlmode.finale.Spectator;
import dev.crawlmode.finale.Spectators;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class SpectatorRenderer extends EntityRenderer<Spectator, SpectatorRenderer.State> {
    private static final float MODEL_HEIGHT = 1.501F;
    private static final int TURNED = 180;

    static final class State extends EntityRenderState {
        private int look;
        private float yaw;
        private Reaction mood;
        private float beat;
    }

    private static final class Model extends EntityModel<State> {
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart rightArm;
        private final ModelPart leftArm;

        private Model(ModelPart root) {
            super(root);
            body = root.getChild("body");
            head = body.getChild("head");
            rightArm = body.getChild("right_arm");
            leftArm = body.getChild("left_arm");
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            float beat = state.beat;
            head.yRot += Mth.sin(beat * 0.05F) * 0.35F;
            body.zRot += Mth.sin(beat * 0.08F) * 0.03F;
            if (state.mood == null) {
                return;
            }
            float quick = Mth.sin(beat * 0.9F);
            switch (state.mood) {
                case APPLAUSE -> clap(quick);
                case OVATION -> {
                    body.y -= Math.abs(Mth.sin(beat * 0.35F)) * 7;
                    rightArm.xRot = -2.9F + quick * 0.25F;
                    leftArm.xRot = -2.9F - quick * 0.25F;
                }
                case GASP -> {
                    body.xRot += 0.35F;
                    head.xRot -= 0.35F;
                    rightArm.xRot = -2.1F;
                    leftArm.xRot = -2.1F;
                    rightArm.yRot = -0.5F;
                    leftArm.yRot = 0.5F;
                }
                case LAUGHTER -> {
                    body.xRot -= 0.15F + Math.abs(quick) * 0.12F;
                    head.xRot -= 0.35F;
                    rightArm.xRot = -0.9F;
                    rightArm.yRot = -0.7F;
                }
                case BOO -> {
                    rightArm.xRot = -1.7F + quick * 0.5F;
                    head.zRot += quick * 0.12F;
                }
            }
        }

        private void clap(float quick) {
            rightArm.xRot = -1.35F;
            leftArm.xRot = -1.35F;
            rightArm.yRot = -0.45F - quick * 0.25F;
            leftArm.yRot = 0.45F + quick * 0.25F;
        }
    }

    private final List<Model> models;

    SpectatorRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = Spectators.LOOKS.stream().map(look -> new Model(context.bakeLayer(layer(look)))).toList();
    }

    static ModelLayerLocation layer(String look) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, look), "main");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Spectator spectator, State state, float partialTicks) {
        super.extractRenderState(spectator, state, partialTicks);
        state.look = Math.floorMod(spectator.look(), models.size());
        state.yaw = spectator.getYRot();
        state.mood = spectator.mood().orElse(null);
        state.beat = state.ageInTicks + spectator.getId() * 7;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, TURNED - state.yaw);
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -MODEL_HEIGHT, 0);
        Identifier texture = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/" + Spectators.LOOKS.get(state.look) + ".png");
        collector.submitModel(models.get(state.look), state, poseStack, texture, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
