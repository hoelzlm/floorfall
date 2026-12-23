package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.magic.Magic;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class MagicClient {
    private MagicClient() {}

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Magic.ZONE.get(), SpellZoneRenderer::new);
        event.registerEntityRenderer(Magic.BOLT.get(), SpellBoltRenderer::new);
        event.registerEntityRenderer(Magic.MOTH.get(), LanternMothRenderer::new);
        event.registerEntityRenderer(Magic.HOUND.get(), BorrowedHoundRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Magic.RUNE.get(), TintedParticle::runes);
        event.registerSpriteSet(Magic.MOTE.get(), TintedParticle::motes);
    }
}
