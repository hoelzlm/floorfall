package dev.crawlmode.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.wolf.Wolf;

final class BorrowedHoundRenderer extends WolfRenderer {
    private static final Identifier TEXTURE = SpellZoneRenderer.texture("hound");

    BorrowedHoundRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public Identifier getTextureLocation(WolfRenderState state) {
        return TEXTURE;
    }

    @Override
    public void extractRenderState(Wolf hound, WolfRenderState state, float partialTick) {
        super.extractRenderState(hound, state, partialTick);
        state.collarColor = null;
    }

    @Override
    protected RenderType getRenderType(WolfRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return isBodyVisible ? RenderTypes.entityTranslucentEmissive(TEXTURE)
                : super.getRenderType(state, false, forceTransparent, appearGlowing);
    }
}
