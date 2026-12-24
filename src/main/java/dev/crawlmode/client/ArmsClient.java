package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.arms.Arms;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class ArmsClient {
    private static final float BOOMERANG_SCALE = 1.6F;
    private static final float YOYO_SCALE = 1.5F;
    private static final float PEARL_SCALE = 1.3F;
    private static final float SWAP_SCALE = 1.4F;

    private ArmsClient() {}

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Arms.THROWN_EXPLOSIVE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Arms.BANANA_PEEL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Arms.HOOK.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Arms.COIN.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Arms.YOYO.get(), context -> new ThrownItemRenderer<>(context, YOYO_SCALE, false));
        event.registerEntityRenderer(Arms.RICOCHET.get(), context -> new ThrownItemRenderer<>(context, PEARL_SCALE, false));
        event.registerEntityRenderer(Arms.SWAP.get(), context -> new ThrownItemRenderer<>(context, SWAP_SCALE, false));
        event.registerEntityRenderer(Arms.BOOMERANG.get(), context -> new ThrownItemRenderer<>(context, BOOMERANG_SCALE, false));
    }
}
