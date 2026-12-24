package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.network.PassagePayload;
import dev.crawlmode.stairwell.StairwellGate;
import dev.crawlmode.stairwell.StairwellGates;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID, value = Dist.CLIENT)
public final class PassageClient {
    private static final int GATE_REACH = 8;
    private static final PassageFade FADE = new PassageFade();

    private PassageClient() {}

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StairwellGates.TYPE.get(), StairwellGateRenderer::new);
    }

    @SubscribeEvent
    static void onClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(PassagePayload.TYPE, (payload, context) -> context.enqueueWork(() -> FADE.begin(payload.colour(), payload.ticksUntilThere())));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        FADE.clear();
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen) {
            FADE.waitForTheWorld();
        } else {
            FADE.tick();
        }
    }

    @SubscribeEvent
    static void onScreenDrawn(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof LevelLoadingScreen && FADE.isUnderWay()) {
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, Mesh.tint(FADE.colour(), 1));
        }
    }

    @SubscribeEvent
    static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HudLayers.above(event, VanillaGuiLayers.CAMERA_OVERLAYS, "passage", PassageClient::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        double strength = FADE.strength(partialTick);
        int colour = FADE.colour();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (StairwellGate gate : player.level().getEntities(StairwellGates.TYPE.get(), player.getBoundingBox().inflate(GATE_REACH), StairwellGate::isOpen)) {
                double light = gate.lightOn(player.getPosition(partialTick));
                if (light > strength) {
                    strength = light;
                    colour = gate.glow();
                }
            }
        }
        if (strength > 0) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Mesh.tint(colour, strength));
        }
    }
}
