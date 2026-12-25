package dev.crawlmode.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

public class CreatureRenderer<T extends Mob> extends MobRenderer<T, CreatureRenderState, CreatureModel> {
    private static final float LIES_FLAT_AT = 20;
    private static final float SHADOW_SHARE = 0.55F;
    private static final float SWELLING = 0.25F;
    private static final float SINKS = 1.25F;
    private static final float FLAT_AFTER = 20;
    private static final float ICE_AROUND = 0.15F;
    private static final Identifier CLEAR_ICE = texture("cold_ice_clear");
    private static final Identifier THICK_ICE = texture("cold_ice_thick");

    private final Identifier texture;

    public CreatureRenderer(EntityRendererProvider.Context context, String id, CreatureShape shape, CreatureModel model, float width) {
        super(context, model, width * SHADOW_SHARE);
        texture = texture(id);
        if (shape.glow()) {
            addLayer(new Glow(this, RenderTypes.eyes(texture(id + "_glow"))));
        }
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public CreatureRenderState createRenderState() {
        return new CreatureRenderState();
    }

    @Override
    public void extractRenderState(T mob, CreatureRenderState state, float partialTicks) {
        super.extractRenderState(mob, state, partialTicks);
        state.swing = mob.getSwingAnimation(partialTicks);
        if (mob instanceof CrawlCreature creature) {
            state.act = creature.act().orElse(null);
            state.windingUp = creature.isWindingUp();
            state.airborne = creature.isNoGravity();
            state.actProgress = creature.actProgress(partialTicks);
            state.opacity = creature.opacity(partialTicks);
            state.lying = creature.lying(partialTicks);
            state.deathTime = Math.max(state.deathTime, state.lying * LIES_FLAT_AT);
            state.depth = creature.depth(partialTicks);
            state.closed = creature.closed(partialTicks);
            state.deathTime = Math.max(state.deathTime, creature.lying(partialTicks) * FLAT_AFTER);
            state.inIce = creature.isInIce();
            state.inThickIce = creature.isInThickIce();
            state.boss = creature.isBoss();
            state.look = creature.bossLook();
            state.moodTicks = creature.moodTicks(partialTicks);
        }
        if (state.boss) {
            state.collapse = state.deathTime;
            state.hasRedOverlay = mob.hurtTime > 0;
            state.deathTime = 0;
        }
    }

    @Override
    public void submit(CreatureRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.inIce) {
            float half = state.boundingBoxWidth / 2 + ICE_AROUND;
            Cuboid block = new Cuboid(half, state.boundingBoxHeight + ICE_AROUND, Math.max(1, Math.round(half * 2)));
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(state.inThickIce ? THICK_ICE : CLEAR_ICE),
                    (pose, buffer) -> block.draw(pose, buffer, state.lightCoords));
        }
    }

    @Override
    public Identifier getTextureLocation(CreatureRenderState state) {
        return texture;
    }

    @Override
    protected @Nullable RenderType getRenderType(CreatureRenderState state, boolean isBodyVisible, boolean forceTransparent,
            boolean appearGlowing) {
        if (state.depth >= 1) {
            return null;
        }
        return isBodyVisible && state.opacity < 1 ? RenderTypes.entityTranslucentCull(texture)
                : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    @Override
    protected int getModelTint(CreatureRenderState state) {
        return ARGB.white(state.opacity);
    }

    @Override
    protected void scale(CreatureRenderState state, PoseStack poseStack) {
        float size = 1 + SWELLING * state.windup(AbilityKind.DETONATE);
        poseStack.scale(size, size, size);
        poseStack.translate(0, state.depth * SINKS * state.boundingBoxHeight, 0);
    }

    @Override
    protected float getWhiteOverlayProgress(CreatureRenderState state) {
        float heat = state.windup(AbilityKind.DETONATE);
        return (int) (heat * 12) % 2 == 0 ? 0 : 0.6F;
    }

    private static final class Glow extends EyesLayer<CreatureRenderState, CreatureModel> {
        private final RenderType type;

        private Glow(RenderLayerParent<CreatureRenderState, CreatureModel> parent, RenderType type) {
            super(parent);
            this.type = type;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, CreatureRenderState state, float yRot, float xRot) {
            if (!state.look.decoy() && state.depth < 1) {
                super.submit(poseStack, collector, light, state, yRot, xRot);
            }
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }
}
