package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.audience.SponsorCrates;
import dev.crawlmode.client.FloorMapSettings.Corner;
import dev.crawlmode.client.creature.CreatureShape;
import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.audience.Trend;
import dev.crawlmode.network.AudiencePayload;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class AudienceClient {
    static final int ICON = 9;
    private static final int MARGIN = 4;
    private static final int PADDING = 3;
    private static final int HEIGHT = 13;
    private static final int BACKGROUND = 0xA0101018;
    private static final int TEXT = 0xFFFFFFFF;
    private static final double CATCH_UP = 0.2;

    private static AudienceView view;
    private static double counted;

    private AudienceClient() {}

    static Optional<AudienceView> view() {
        return Optional.ofNullable(view);
    }

    static Identifier icon(Trend trend) {
        return sprite(trend.name().toLowerCase(Locale.ROOT));
    }

    static Identifier eye() {
        return sprite("eye");
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "audience/" + name);
    }

    @SubscribeEvent
    static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        SponsorCrateRenderer.shapes().forEach((layer, id) -> event.registerLayerDefinition(layer, CreatureShape.read(id)::layer));
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SponsorCrates.TYPE.get(), SponsorCrateRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(AudiencePayload.TYPE, (payload, context) -> context.enqueueWork(() -> receive(payload)));
    }

    private static void receive(AudiencePayload payload) {
        if (view == null) {
            counted = payload.view().map(AudienceView::viewers).orElse(0L);
        }
        view = payload.view().orElse(null);
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        view = null;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        view().ifPresent(shown -> {
            double left = shown.viewers() - counted;
            counted = Math.abs(left) < 1 ? shown.viewers() : counted + left * CATCH_UP;
        });
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "audience"),
                AudienceClient::drawHud);
    }

    static int leftEdgeAtTheBottom(Font font, int guiWidth, int guiHeight) {
        boolean atTheBottom = view != null && FloorMapClient.mapIn(Corner.TOP_LEFT, guiWidth, guiHeight).isPresent();
        return atTheBottom ? guiWidth - MARGIN - width(font) : guiWidth;
    }

    private static int width(Font font) {
        return 4 * PADDING + 2 * ICON + font.width(count());
    }

    private static String count() {
        return AudienceView.count(Math.round(counted));
    }

    private static void drawHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (view == null || minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        int width = width(minecraft.font);
        boolean mapInTheWay = FloorMapClient.mapIn(Corner.TOP_LEFT, graphics.guiWidth(), graphics.guiHeight()).isPresent();
        int left = mapInTheWay ? graphics.guiWidth() - MARGIN - width : MARGIN;
        int top = mapInTheWay ? graphics.guiHeight() - MARGIN - HEIGHT : MARGIN;
        graphics.fill(left, top, left + width, top + HEIGHT, BACKGROUND);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, eye(), left + PADDING, top + 2, ICON, ICON);
        graphics.text(minecraft.font, count(), left + 2 * PADDING + ICON, top + PADDING, TEXT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon(view.trend()), left + width - PADDING - ICON, top + 2,
                ICON, ICON);
    }
}
