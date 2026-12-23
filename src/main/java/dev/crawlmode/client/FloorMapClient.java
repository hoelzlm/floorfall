package dev.crawlmode.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.client.FloorMapSettings.Corner;
import dev.crawlmode.network.MapDoorsPayload;
import dev.crawlmode.network.MapDotsPayload;
import dev.crawlmode.network.MapTerrainPayload;
import dev.crawlmode.network.PaintMapAreaPayload;
import dev.crawlmode.network.RevealMapPayload;
import dev.crawlmode.network.ShowFloorMapPayload;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class FloorMapClient {
    private static final double[] MINIMAP_ZOOMS = {2, 3, 4, 1};
    private static final double[] FULL_SCREEN_ZOOMS = {2, 3, 0.5, 1};
    private static final FloorMapView VIEW = new FloorMapView();
    private static final FloorMapRenderer RENDERER = new FloorMapRenderer(VIEW);
    static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "crawl"));
    private static final KeyMapping FULL_SCREEN_KEY =
            new KeyMapping("key.crawlmode.floor_map", InputConstants.KEY_M, CATEGORY);
    private static final KeyMapping ZOOM_KEY =
            new KeyMapping("key.crawlmode.floor_map_zoom", InputConstants.KEY_Z, CATEGORY);

    private static int minimapZoom;
    private static int fullScreenZoom;

    private FloorMapClient() {}

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(FULL_SCREEN_KEY);
        event.register(ZOOM_KEY);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        while (ZOOM_KEY.consumeClick()) {
            if (!mapVisible(Minecraft.getInstance())) {
                continue;
            }
            if (FULL_SCREEN_KEY.isDown()) {
                fullScreenZoom = (fullScreenZoom + 1) % FULL_SCREEN_ZOOMS.length;
            } else {
                minimapZoom = (minimapZoom + 1) % MINIMAP_ZOOMS.length;
            }
        }
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        forget();
    }

    private static void forget() {
        VIEW.clear();
        RENDERER.clear();
    }

    private static void prepareFor(int floor) {
        if (VIEW.floor() != floor) {
            forget();
        }
    }

    public static void receive(RevealMapPayload payload) {
        prepareFor(payload.floor());
        VIEW.reveal(payload.floor(), payload.spans());
    }

    public static void receive(MapTerrainPayload payload) {
        prepareFor(payload.floor());
        VIEW.addTiles(payload.floor(), payload.tiles());
    }

    public static void receive(PaintMapAreaPayload payload) {
        prepareFor(payload.floor());
        VIEW.paint(payload.floor(), payload.area());
    }

    public static void receive(MapDoorsPayload payload) {
        VIEW.showDoors(payload.floor(), payload.doors());
    }

    public static void receive(ShowFloorMapPayload payload) {
        forget();
        if (payload.visible()) {
            VIEW.reveal(payload.floor(), payload.spans());
        }
    }

    public static void receive(MapDotsPayload payload) {
        VIEW.showDots(payload.floor(), payload.dots());
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_map"),
                FloorMapClient::drawMinimap);
        event.registerAboveAll(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_map_full_screen"),
                FloorMapClient::drawFullScreen);
    }

    private static void drawMinimap(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (mapVisible(minecraft) && !FULL_SCREEN_KEY.isDown()) {
            RENDERER.drawMinimap(graphics, minecraft, placement(graphics.guiWidth(), graphics.guiHeight()),
                    MINIMAP_ZOOMS[minimapZoom], deltaTracker.getGameTimeDeltaPartialTick(false));
        }
    }

    private static void drawFullScreen(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (mapVisible(minecraft) && FULL_SCREEN_KEY.isDown()) {
            RENDERER.drawFullScreen(graphics, minecraft, FULL_SCREEN_ZOOMS[fullScreenZoom],
                    ZOOM_KEY.getTranslatedKeyMessage(), deltaTracker.getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void beforeEffectIcons(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.EFFECTS)) {
            event.getGuiGraphics().pose().pushMatrix();
            event.getGuiGraphics().pose().translate(0, spaceAboveEffectIcons(event.getGuiGraphics()));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void afterEffectIcons(RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.EFFECTS)) {
            event.getGuiGraphics().pose().popMatrix();
        }
    }

    private static int spaceAboveEffectIcons(GuiGraphicsExtractor graphics) {
        return mapIn(Corner.TOP_RIGHT, graphics.guiWidth(), graphics.guiHeight()).map(FloorMapPlacement::bottom).orElse(0);
    }

    private static FloorMapPlacement placement(int guiWidth, int guiHeight) {
        return FloorMapPlacement.of(guiWidth, guiHeight, FloorMapSettings.SIZE.getAsInt(), FloorMapSettings.CORNER.get());
    }

    static Optional<FloorMapPlacement> mapIn(Corner corner, int guiWidth, int guiHeight) {
        return FloorMapSettings.CORNER.get() == corner && mapVisible(Minecraft.getInstance())
                ? Optional.of(placement(guiWidth, guiHeight)) : Optional.empty();
    }

    record TopSpace(int left, int right) {}

    static TopSpace freeTopSpace(int guiWidth, int guiHeight) {
        return new TopSpace(mapIn(Corner.TOP_LEFT, guiWidth, guiHeight).map(FloorMapPlacement::right).orElse(0),
                mapIn(Corner.TOP_RIGHT, guiWidth, guiHeight).map(FloorMapPlacement::left).orElse(guiWidth));
    }

    private static boolean mapVisible(Minecraft minecraft) {
        return minecraft.level != null && minecraft.player != null && !minecraft.player.isSpectator()
                && minecraft.gui.screen() == null && !VIEW.isEmpty();
    }
}
