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
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public class CreatureRenderer extends MobRenderer<CrawlCreature, CreatureRenderState, CreatureModel> {
    private static final float SHADOW_SHARE = 0.55F;
    private static final float SWELLING = 0.25F;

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
    public void extractRenderState(CrawlCreature creature, CreatureRenderState state, float partialTicks) {
        super.extractRenderState(creature, state, partialTicks);
        state.swing = creature.getSwingAnimation(partialTicks);
        state.act = creature.act().orElse(null);
        state.windingUp = creature.isWindingUp();
        state.airborne = creature.isNoGravity();
        state.actProgress = creature.actProgress(partialTicks);
        state.boss = creature.isBoss();
        if (state.boss) {
            state.collapse = state.deathTime;
            state.deathTime = 0;
        }
        state.look = creature.bossLook();
        state.moodTicks = creature.moodTicks(partialTicks);
        state.opacity = creature.opacity(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(CreatureRenderState state) {
        return texture;
    }

    @Override
    protected @Nullable RenderType getRenderType(CreatureRenderState state, boolean isBodyVisible, boolean forceTransparent,
            boolean appearGlowing) {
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
            if (!state.look.decoy()) {
                super.submit(poseStack, collector, light, state, yRot, xRot);
            }
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }
}
