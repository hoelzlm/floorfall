package dev.crawlmode.client;

import com.google.common.reflect.TypeToken;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.magic.Hexes;
import dev.crawlmode.magic.Magic;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
final class MagicClient {
    private static final ContextKey<Boolean> IS_A_CHICKEN =
            new ContextKey<>(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "is_a_chicken"));

    private MagicClient() {}

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Magic.ZONE.get(), SpellZoneRenderer::new);
        event.registerEntityRenderer(Magic.BOLT.get(), context -> new SpellBoltRenderer<>(context, "bolt", 0.42, 24));
        event.registerEntityRenderer(Magic.STRAY_THOUGHT.get(), context -> new SpellBoltRenderer<>(context, "thought", 0.45, 9));
        event.registerEntityRenderer(Magic.COLLEAGUE.get(), CardboardColleagueRenderer::new);
        event.registerEntityRenderer(Magic.MOTH.get(), LanternMothRenderer::new);
        event.registerEntityRenderer(Magic.HOUND.get(), BorrowedHoundRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
                (entity, state) -> state.setRenderData(IS_A_CHICKEN, Hexes.looksLikeAChicken(entity)));
    }

    @SubscribeEvent
    static void onRenderLiving(RenderLivingEvent.Pre<?, ?, ?> event) {
        event.setCanceled(event.isCanceled() || event.getRenderState().getRenderDataOrDefault(IS_A_CHICKEN, false));
    }

    @SubscribeEvent
    static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Magic.RUNE.get(), TintedParticle::runes);
        event.registerSpriteSet(Magic.MOTE.get(), TintedParticle::motes);
    }
}
